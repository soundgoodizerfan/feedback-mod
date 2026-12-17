// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.ArmedSkeletons;
import io.github.soundgoodizerfan.feedback.weapon.Cartridge;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.weapon.Magazine;
import io.github.soundgoodizerfan.feedback.weapon.MagazineSize;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/** {@code /feedback give ...}: items that carry data no recipe browser can give. And {@code /feedback summon}, a mob armed the same way. */
public final class GiveCommands {

    private GiveCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("give")
                .then(PartCommand.node())
                .then(Commands.literal("build").executes(GiveCommands::build)
                        .then(Commands.literal("parts").executes(GiveCommands::parts)))
                .then(Commands.literal("blueprint").executes(GiveCommands::blueprint))
                .then(Commands.literal("rite")
                        .then(FCommands.targets(Commands.literal("all"), (c, ps) -> rites(c, ps, null)))
                        .then(FCommands.targets(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Attunements.get().effects().keySet().stream().map(ResourceLocation::getPath), b)),
                                (c, ps) -> rites(c, ps, StringArgumentType.getString(c, "name")))))
                .then(Commands.literal("round")
                        .then(Commands.argument("bore", IntegerArgumentType.integer(GunSpec.MIN_BORE_MM, GunSpec.MAX_BORE_MM))
                                .executes(c -> round(c, false))
                                .then(Commands.argument("shot", BoolArgumentType.bool())
                                        .executes(c -> round(c, BoolArgumentType.getBool(c, "shot"))))))
                .then(Commands.literal("magazine")
                        .then(Commands.argument("size", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(MagazineSize.values()).map(MagazineSize::getSerializedName), b))
                                .then(Commands.argument("bore", IntegerArgumentType.integer(GunSpec.MIN_BORE_MM, GunSpec.MAX_BORE_MM))
                                        .executes(GiveCommands::magazine))));
    }

    static LiteralArgumentBuilder<CommandSourceStack> summon() {
        return Commands.literal("summon").then(Commands.literal("gunskeleton").executes(c -> gunSkeleton(c, null))
                .then(Commands.argument("gun", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(GunBlueprintPool.get().earlyIds(), b))
                        .executes(c -> gunSkeleton(c, ResourceLocationArgument.getId(c, "gun")))));
    }

    /** A skeleton at the source, always armed from the early pool (the named entry, else a random one); no chance roll. */
    private static int gunSkeleton(CommandContext<CommandSourceStack> c, ResourceLocation named) throws CommandSyntaxException {
        var level = c.getSource().getLevel();
        var pool = GunBlueprintPool.get();
        var skeleton = EntityType.SKELETON.create(level);
        if (skeleton == null || !ArmedSkeletons.equip(skeleton, named == null ? pool.drawEarly(level.random) : pool.early(named)))
            throw FCommands.error("no_gun_skeleton");
        skeleton.moveTo(c.getSource().getPosition());
        level.addFreshEntity(skeleton);
        return FCommands.say(c, "gun_skeleton");
    }

    /** A perfect rite of the effect whose id path is {@code named}, or of every effect. */
    private static int rites(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players, String named) throws CommandSyntaxException {
        var picked = Attunements.get().effects().keySet().stream().filter(id -> named == null || id.getPath().equals(named)).toList();
        if (picked.isEmpty())
            throw FCommands.error("no_such", named);
        for (ServerPlayer p : players)
            for (var id : picked)
                GunAmmo.give(p, Rites.of(id, 1f));
        FCommands.say(c, "rite", picked.size(), players.size());
        return players.size();
    }

    private static ItemStack heldBlueprint(ServerPlayer player) throws CommandSyntaxException {
        ItemStack held = player.getMainHandItem();
        if (!held.is(FModular.BLUEPRINT.get()) || ModularStacks.build(held) == null)
            throw FCommands.error("no_blueprint");
        return held;
    }

    /** The item built exactly to the held blueprint, whatever it is: a gun, a pickaxe, a crossbow. */
    private static int build(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        GunAmmo.give(player, toolFor(heldBlueprint(player)));
        return FCommands.say(c, "build");
    }

    /** Every part the held blueprint lists, in its planned materials. */
    private static int parts(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        List<ItemStack> out = toolPartsFor(ModularStacks.build(heldBlueprint(player)));
        out.forEach(s -> GunAmmo.give(player, s));
        FCommands.say(c, "parts", out.size());
        return out.size();
    }

    /** A blueprint of the held modular item: its design and figures, under its name. */
    private static int blueprint(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ItemStack held = player.getMainHandItem();
        GearBuild design = ModularStacks.build(held);
        if (design == null || held.is(FModular.BLUEPRINT.get()))
            throw FCommands.error("no_modular");
        ItemStack out = new ItemStack(FModular.BLUEPRINT.get());
        out.set(FModular.BUILD.get(), design);
        ToolDesigns.predict(design, GearData.get(), MaterialTable.get().materials()).ifPresent(f -> out.set(FModular.FIGURES.get(), f));
        out.copyFrom(held, DataComponents.CUSTOM_NAME);
        GunAmmo.give(player, out);
        return FCommands.say(c, "blueprint");
    }

    /** A modular item built exactly to {@code blueprint}'s design, figures baked, under its name. */
    public static ItemStack toolFor(ItemStack blueprint) throws CommandSyntaxException {
        GearBuild design = ModularStacks.build(blueprint);
        // The item the Engineering Table makes from this design's parts: the blueprint and the table cannot disagree.
        ItemStack out = design == null ? ItemStack.EMPTY
                : ToolDesigns.build(design, GearData.get(), MaterialTable.get().materials()).orElse(ItemStack.EMPTY);
        if (out.isEmpty())
            throw FCommands.error("no_blueprint");
        if (blueprint.has(DataComponents.CUSTOM_NAME))
            out.set(DataComponents.CUSTOM_NAME, blueprint.get(DataComponents.CUSTOM_NAME));
        return out;
    }

    /** The parts a modular design assembles from: a shaped part carries what it is made of, raw stock is its cells. */
    public static List<ItemStack> toolPartsFor(GearBuild design) throws CommandSyntaxException {
        GearData data = GearData.get();
        var materials = MaterialTable.get().materials();
        List<ItemStack> out = new ArrayList<>();
        if (data.types().get(design.type()) == null)
            throw FCommands.error("no_blueprint");
        for (GearBuild.Fill p : design.fills()) {
            ResourceLocation main = GearBake.main(p, data);
            Material m = main == null ? null : materials.get(main);
            if (m == null)
                throw FCommands.error("no_blueprint");
            if (data.parts().containsKey(p.part()) && BuiltInRegistries.ITEM.containsKey(p.part())) {
                ItemStack part = new ItemStack(BuiltInRegistries.ITEM.get(p.part()));
                part.set(FModular.FILL.get(), p);
                out.add(part);
            } else {
                ItemStack stock = m.stack(main, p.form()).orElseThrow(() -> FCommands.error("no_material"));
                for (int k = 0; k < p.count(); k++)
                    out.add(stock.copy());
            }
        }
        return out;
    }

    private static int round(CommandContext<CommandSourceStack> c, boolean shot) throws CommandSyntaxException {
        int bore = io.github.soundgoodizerfan.feedback.weapon.Calibres.nearest(IntegerArgumentType.getInteger(c, "bore"));
        ItemStack rounds = GunAmmo.loose(shot ? Cartridge.referenceShot(bore) : Cartridge.reference(bore)).copyWithCount(16);
        GunAmmo.give(c.getSource().getPlayerOrException(), rounds.copy());
        return FCommands.say(c, "part", rounds.getCount(), rounds.getHoverName());
    }

    private static int magazine(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        MagazineSize size = Arrays.stream(MagazineSize.values())
                .filter(m -> m.getSerializedName().equals(StringArgumentType.getString(c, "size"))).findFirst()
                .orElseThrow(() -> FCommands.error("no_size"));
        ItemStack mag = new ItemStack(FWeapons.MAGAZINE_ITEM.get());
        mag.set(FWeapons.MAGAZINE_SIZE.get(), size);
        mag.set(FWeapons.MAGAZINE.get(), new Magazine(Collections.nCopies(size.capacity(),
                Cartridge.reference(io.github.soundgoodizerfan.feedback.weapon.Calibres.nearest(IntegerArgumentType.getInteger(c, "bore"))))));
        GunAmmo.give(c.getSource().getPlayerOrException(), mag.copy());
        return FCommands.say(c, "part", 1, mag.getHoverName());
    }
}

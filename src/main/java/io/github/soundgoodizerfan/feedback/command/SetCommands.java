// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.command;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillCommand;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerStore;
import io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning;
import io.github.soundgoodizerfan.feedback.machine.battery.BatteryBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack;
import io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun;
import io.github.soundgoodizerfan.feedback.potion.PotionAttachments;
import io.github.soundgoodizerfan.feedback.potion.PotionFeature;
import io.github.soundgoodizerfan.feedback.potion.PotionKnowledge;
import io.github.soundgoodizerfan.feedback.potion.PotionMap;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.space.SpaceTravel;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

/** {@code /feedback set ...}: puts a state where a test needs it. */
final class SetCommands {

    private SetCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("set")
                .then(Commands.literal("charge").executes(c -> charge(c, 100f))
                        .then(Commands.argument("percent", FloatArgumentType.floatArg(0f, 100f))
                                .executes(c -> charge(c, FloatArgumentType.getFloat(c, "percent")))))
                .then(Commands.literal("dose").then(FCommands.targets(Commands.argument("dose", FloatArgumentType.floatArg(0f))
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("0", String.valueOf(HazardTuning.RAD_SICK_DOSE),
                                String.valueOf(HazardTuning.RAD_ILL_DOSE), String.valueOf(HazardTuning.RAD_LETHAL_DOSE)), b)), SetCommands::dose)))
                .then(SkillCommand.node())
                .then(Commands.literal("potion").then(potion("learn", true)).then(potion("forget", false)))
                .then(Commands.literal("space")
                        .then(Commands.literal("send").executes(c -> move(c, true)))
                        .then(Commands.literal("back").executes(c -> move(c, false)))
                        .then(Commands.literal("scale")
                                .then(Commands.literal("reset").executes(c -> scale(c, 1)))
                                .then(Commands.argument("k", DoubleArgumentType.doubleArg(SpaceTravel.minScale(), SpaceTravel.maxScale()))
                                        .executes(c -> scale(c, DoubleArgumentType.getDouble(c, "k"))))))
                .then(Commands.literal("computers").then(Commands.literal("purge")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        ComputerStore.get(c.getSource().getServer()).all().keySet().stream().map(u -> u.toString().substring(0, 8)), b))
                                .executes(SetCommands::purge))));
    }

    /**
     * Sets the held battery, the cell in a held electric gun, or else the placed battery looked at, to {@code percent} of what it can hold now
     * (capacity times condition, cold and water shares), so nothing is overcharged and no cell wears.
     */
    private static int charge(CommandContext<CommandSourceStack> c, float percent) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ItemStack held = player.getMainHandItem();
        boolean gun = !BatteryStack.is(held);
        ItemStack battery = gun ? ModularElectricGun.cell(held) : held;
        CompoundTag state = BatteryStack.state(battery);
        if (state != null) {
            CompoundTag next = state.copy();
            next.putFloat("Charge", BatteryStack.effectiveCapacity(next) * percent / 100f);
            battery.set(FDataComponents.BATTERY.get(), next);
            if (gun)
                ModularElectricGun.setCell(held, battery);
        } else if (player.pick(player.blockInteractionRange(), 1f, false) instanceof BlockHitResult hit
                && player.level().getBlockEntity(hit.getBlockPos()) instanceof BatteryBlockEntity placed)
            placed.setStateOfCharge(percent / 100f);
        else
            throw FCommands.error("no_battery");
        return FCommands.say(c, "charged", percent);
    }

    private static int dose(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) {
        float dose = FloatArgumentType.getFloat(c, "dose");
        players.forEach(p -> p.setData(FCombat.RADIATION_DOSE, dose));
        FCommands.say(c, "dose", dose, players.size());
        return players.size();
    }

    private static List<ResourceLocation> potionNodes() {
        List<ResourceLocation> out = new ArrayList<>();
        for (var e : PotionMap.get().on("water"))
            if (e.getValue().kind() == PotionFeature.Kind.EFFECT)
                out.add(e.getKey());
        return out;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> potion(String name, boolean learn) {
        return Commands.literal(name)
                .then(FCommands.targets(Commands.literal("all"), (c, ps) -> potions(c, ps, null, learn)))
                .then(FCommands.targets(Commands.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(potionNodes().stream().map(ResourceLocation::getPath), b)),
                        (c, ps) -> potions(c, ps, StringArgumentType.getString(c, "name"), learn)));
    }

    /** {@code named} effect node of the water map, or everything (fog lifted, every node and vortex), learned or forgotten. */
    private static int potions(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players, String named, boolean learn) throws CommandSyntaxException {
        ResourceLocation node = named == null ? null : potionNodes().stream().filter(id -> id.getPath().equals(named)).findFirst()
                .orElseThrow(() -> FCommands.error("no_such", named));
        var type = PotionAttachments.KNOWLEDGE.get();
        for (ServerPlayer p : players) {
            PotionKnowledge now = p.getData(type);
            p.setData(type, named != null ? (learn ? now.made(node) : now.forgot(node))
                    : learn ? PotionKnowledge.everything(PotionMap.get().on("water")) : PotionKnowledge.EMPTY);
        }
        FCommands.say(c, learn ? "learned" : "unlearned", named == null ? "all" : named, players.size());
        return players.size();
    }

    /** Moves the body the player stands on or looks at, with everything joined to it, to the Gap or back. */
    private static int move(CommandContext<CommandSourceStack> c, boolean send) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        var body = SpaceTravel.bodyOf(player);
        if (body == null)
            throw FCommands.error("space.no_body");
        int n = send ? SpaceTravel.send(player.serverLevel(), body) : SpaceTravel.back(player.serverLevel(), body);
        if (n == -1)
            throw FCommands.error(send ? "space.already_there" : "space.not_there");
        if (n == -2)
            throw FCommands.error("space.no_gap");
        FCommands.say(c, "space.moved", n);
        return n;
    }

    private static int scale(CommandContext<CommandSourceStack> c, double k) throws CommandSyntaxException {
        var body = SpaceTravel.bodyOf(c.getSource().getPlayerOrException());
        if (body == null)
            throw FCommands.error("space.no_body");
        SpaceTravel.scale(body, k);
        return FCommands.say(c, "space.scaled", k);
    }

    /** Deletes the one internal disk whose id starts with {@code id}, unless a loaded Computer holds it. */
    private static int purge(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        String id = StringArgumentType.getString(c, "id");
        ComputerStore store = ComputerStore.get(c.getSource().getServer());
        var hits = store.all().keySet().stream().filter(u -> u.toString().startsWith(id)).toList();
        if (hits.size() != 1)
            throw FCommands.error(hits.isEmpty() ? "computers.none" : "computers.several", id);
        if (store.isClaimed(hits.get(0)))
            throw FCommands.error("computers.loaded");
        store.purge(hits.get(0));
        return FCommands.say(c, "computers.purged", hits.get(0).toString());
    }
}

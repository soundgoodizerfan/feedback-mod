// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.blueprint;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

/**
 * Plans as items. Knowing how to make a complex thing is an object: a plan sheet ({@link ModularBlueprintItem}) holding a design, or a
 * {@link BlueprintBookItem} holding sheets like a bundle. A bench that wants a plan reads every sheet in what lies in its plan slot, so
 * a book is only a tidier way to carry sheets; a plan in a book is the same sheet. A plan is never a flag on the player.
 */
public final class ModularBlueprints {

    private ModularBlueprints() {
    }

    /** The plan sheets in {@code stack}: itself if it is a sheet, its sheets if it is a book. */
    public static List<ItemStack> sheets(ItemStack stack) {
        List<ItemStack> out = new ArrayList<>();
        if (stack.isEmpty())
            return out;
        if (stack.getItem() instanceof ModularBlueprintItem) {
            if (ModularStacks.build(stack) != null)
                out.add(stack);
        } else if (stack.getItem() instanceof BlueprintBookItem) {
            BundleContents contents = stack.get(DataComponents.BUNDLE_CONTENTS);
            if (contents != null)
                for (ItemStack s : contents.items())
                    if (s.getItem() instanceof ModularBlueprintItem && ModularStacks.build(s) != null)
                        out.add(s);
        }
        return out;
    }

    /** The designs on the sheets in {@code stack}. */
    public static List<GearBuild> designs(ItemStack stack) {
        return sheets(stack).stream().map(ModularStacks::build).toList();
    }

    /** Whether {@code stack} holds a plan of {@code type}: the reference a table needs to draw a type that must be learned. */
    public static boolean references(ItemStack stack, ResourceLocation type) {
        return designs(stack).stream().anyMatch(d -> d.type().equals(type));
    }

    /** A plan sheet of {@code design}. */
    public static ItemStack sheet(GearBuild design, ModularFigures figures) {
        ItemStack sheet = new ItemStack(io.github.soundgoodizerfan.feedback.registry.FModular.BLUEPRINT.get());
        sheet.set(io.github.soundgoodizerfan.feedback.registry.FModular.BUILD.get(), design);
        if (figures != null)
            sheet.set(io.github.soundgoodizerfan.feedback.registry.FModular.FIGURES.get(), figures);
        return sheet;
    }

    /**
     * A plan sheet of a plain suit module with one random attachment, drawn in common metals: what a chest holds. It is a sheet and nothing
     * else; the parts, and any circuit or cell the upgrade needs, are still to be made. Empty if the tables cannot draw it.
     */
    public static Optional<ItemStack> randomModulePlan(RandomSource random) {
        GearData data = GearData.known();
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        ResourceLocation typeId = Feedback.id("suit_module");
        GearType type = data.types().get(typeId);
        if (type == null)
            return Optional.empty();
        List<String> attachments = type.sockets().keySet().stream().filter(k -> k.startsWith("module_")).toList();
        if (attachments.isEmpty())
            return Optional.empty();
        String picked = attachments.get(random.nextInt(attachments.size()));
        List<PartBenchShaping.Option> options = ToolDesigns.shapes(type.sockets().get(picked), data.types()).stream().filter(o -> !o.variant().name().isEmpty()).toList();
        // a mechanism part (a lens, a spring) has no named shapes: the standard one is the upgrade
        PartBenchShaping.Option upgrade = options.isEmpty() ? ToolDesigns.standard(type.sockets().get(picked), data.types()) : options.get(random.nextInt(options.size()));
        if (upgrade == null)
            return Optional.empty();
        Map<String, List<GearBuild.Fill>> sockets = new java.util.LinkedHashMap<>();
        for (String name : type.sockets().keySet()) {
            GearType.Socket socket = type.sockets().get(name);
            PartBenchShaping.Option shape = name.equals(picked) ? upgrade : ToolDesigns.standard(socket, data.types());
            if (!(name.equals(picked) || name.equals("H") || name.equals("W") || name.equals("housing") || name.equals("wiring")) || shape == null)
                continue;
            ResourceLocation metal = Feedback.id(name.equals("W") || name.equals("wiring") ? "copper" : "wrought_iron");
            Optional<Material.Located> made = ToolDesigns.located(socket, shape, metal, materials);
            if (made.isEmpty())
                return Optional.empty();
            sockets.put(name, List.of(ToolDesigns.part(name, socket, made.get(), shape, 1)));
        }
        GearBuild design = new GearBuild(typeId, sockets);
        return ToolDesigns.predict(design, data.types(), materials).map(f -> sheet(design, f));
    }

    /** Adds a module plan to a chest's loot; the chest tables and the chance are the modifier's conditions. */
    public static class Loot extends LootModifier {

        public static final MapCodec<Loot> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, Loot::new));

        public Loot(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            randomModulePlan(context.getRandom()).ifPresent(loot::add);
            return loot;
        }

        @Override
        public MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier> codec() {
            return CODEC;
        }
    }

    /** A blueprint of a random type's starter design (never a gun, dish, face or suit module); empty if none has one. */
    public static Optional<ItemStack> randomStarter(RandomSource random) {
        GearData data = GearData.known();
        var materials = MaterialTable.get().materials();
        List<ResourceLocation> ids = ToolDesigns.drawable(data.types()).stream()
                .filter(id -> !data.types().get(id).behaviour().equals("ranged") && !id.equals(Feedback.id("suit_module"))).toList();
        if (ids.isEmpty()) return Optional.empty();
        return ToolDesigns.starter(ids.get(random.nextInt(ids.size())), data, materials)
                .map(io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool::blueprint);
    }

    /** Adds a starter blueprint to a village chest's loot; the chest tables and the chance are the modifier's conditions. */
    public static class StarterLoot extends LootModifier {

        public static final MapCodec<StarterLoot> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, StarterLoot::new));

        public StarterLoot(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            randomStarter(context.getRandom()).ifPresent(loot::add);
            return loot;
        }

        @Override
        public MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier> codec() {
            return CODEC;
        }
    }
}

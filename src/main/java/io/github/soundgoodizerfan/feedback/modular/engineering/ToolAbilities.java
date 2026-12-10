// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.engineering;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * What a hand tool can do at the Engineering Table, as NeoForge item abilities so a modded tool can join by answering
 * {@code canPerformAction}. The modular hand tools answer by what they are: the hammer {@code hammer}, the sawblade {@code saw},
 * the file {@code file}, the screwdriver {@code driver}. Hand tools may always wear (design digest), so a use costs a point.
 */
public final class ToolAbilities {

    public static final ItemAbility HAMMER = ItemAbility.get("feedback:hammer");
    public static final ItemAbility SAW = ItemAbility.get("feedback:saw");
    public static final ItemAbility FILE = ItemAbility.get("feedback:file");
    public static final ItemAbility DRIVER = ItemAbility.get("feedback:driver");

    private static final List<ItemAbility> ALL = List.of(HAMMER, SAW, FILE, DRIVER);

    private ToolAbilities() {
    }

    /** The ability a face of head kind {@code kind} gives the tool it is on, or null for a kind that is no bench tool's. */
    @Nullable
    public static ItemAbility forFace(String kind) {
        return switch (kind) {
            case "hammer_head" -> HAMMER;
            case "file_head" -> FILE;
            case "driver_bit" -> DRIVER;
            default -> null;
        };
    }

    /** A live face of a hafted tool: the figures its shape (variant) and axes give. */
    public record Face(io.github.soundgoodizerfan.feedback.modular.schema.GearBake.View view) {

        /** The head fill this face is. */
        public io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill part() {
            return view.fill();
        }

        /** A figure of the face's shape by name: its axis of that name, else its variant's param, else {@code fallback}. */
        public float param(String name, float fallback) {
            return view.param(name, fallback);
        }

        /** The axis {@code name} as a multiple of its default; 1 when the face has no such axis. */
        public float ratio(String name) {
            var axis = view.axes().get(name);
            return axis == null || axis.def() <= 0f ? 1f : view.axis(name) / axis.def();
        }
    }

    /** The live face of head kind {@code kind} ({@code file_head}, {@code driver_bit}) on {@code tool}, or null when it has none. */
    @Nullable
    public static Face face(ItemStack tool, String kind) {
        var build = ModularStacks.build(tool);
        var type = build == null ? null : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types().get(build.type());
        return type == null ? null : face(build, type, kind);
    }

    /** As {@link #face(ItemStack, String)} for a build and its type (the Blueprint Table reads a drawing through this). */
    @Nullable
    public static Face face(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild build,
                            io.github.soundgoodizerfan.feedback.modular.schema.GearType type, String kind) {
        var data = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
        for (var head : io.github.soundgoodizerfan.feedback.modular.schema.GearHead.of(build, data)) {
            if (head.spent() || !head.kind().equals(kind))
                continue;
            var view = io.github.soundgoodizerfan.feedback.modular.schema.GearBake.View.of(build.fill(head.socket()), data);
            if (view != null)
                return new Face(view);
        }
        return null;
    }

    /**
     * Fastener levels a screwdriver adds or costs a craft: the tip shape's figure for each form of fastener it drives (a cross tip centres in a
     * screw and rounds a bolt's head; a hex tip is the other way about), averaged over the fasteners {@code supply} takes, and what its shaft's
     * length adds (a long shaft reaches the seat square). 0 for a stack with no driver bit.
     */
    public static int driverLevels(ItemStack driver, List<ItemStack> fasteners, Fasteners.Supply supply) {
        Face bit = face(driver, "driver_bit");
        if (bit == null)
            return 0;
        float sum = 0f;
        int n = 0;
        for (int i = 0; i < supply.take().length && i < fasteners.size(); i++)
            if (supply.take()[i] > 0) {
                String form = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.locate(fasteners.get(i).getItem()).map(l -> Fasteners.baseForm(l.form())).orElse("");
                sum += supply.take()[i] * bit.param(form, 0f);
                n += supply.take()[i];
            }
        float shaft = (bit.ratio("shank") - 1f) * io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.DRIVER_SHAFT_LEVELS_PER_RATIO;
        return Math.round((n == 0 ? 0f : sum / n) + shaft);
    }

    /**
     * The pawl strength (0..1) of the ratchet fitted to {@code driver}, from its material's strength; 0 when it has no driver bit or no ratchet
     * (a plain screwdriver is regripped every pull). The torque game takes it to hold torque between pulls and to slip under a hard pull.
     */
    public static float ratchet(ItemStack driver) {
        var build = ModularStacks.build(driver);
        var type = build == null ? null : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types().get(build.type());
        return type == null ? 0f : ratchet(build, type, io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials());
    }

    /** As {@link #ratchet(ItemStack)} for a build and its type, over the materials of the side asking. */
    public static float ratchet(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild build,
                                io.github.soundgoodizerfan.feedback.modular.schema.GearType type,
                                java.util.Map<ResourceLocation, io.github.soundgoodizerfan.feedback.process.Material> materials) {
        var part = face(build, type, "driver_bit") == null ? null : build.fill("ratchet");
        var material = part == null ? null : materials.get(part.material());
        if (material == null)
            return 0f;
        return Math.max(0.01f, io.github.soundgoodizerfan.feedback.combat.gear.GearTuning.saturate(
                io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.strength(material),
                io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.RATCHET_STRENGTH_HALF));
    }

    /** The wear points a craft costs {@code driver}, from the base {@code wear}: a long shaft twists and tires. */
    public static int driverWear(ItemStack driver, int wear) {
        Face bit = face(driver, "driver_bit");
        return bit == null ? wear : Math.max(1, Math.round(wear * (float) Math.pow(bit.ratio("shank"),
                io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.DRIVER_SHAFT_WEAR_EXPONENT)));
    }

    /** The ability a modular hand tool has by its type, or null for any other stack. */
    @Nullable
    public static ItemAbility of(ItemStack stack) {
        if (stack.is(FModular.SAWBLADE.get()))
            return SAW;
        return null;
    }

    /** An ability by its name ({@code feedback:hammer}), or null when none is known. */
    @Nullable
    public static ItemAbility byName(String name) {
        for (ItemAbility a : ALL)
            if (a.name().equals(name))
                return a;
        return ItemAbility.get(name);
    }

    /** The item tag that stands in for {@code ability} on an item that cannot answer {@code canPerformAction}: {@code feedback:hammer} is {@code #feedback:tool/hammer}. */
    public static TagKey<Item> tag(ItemAbility ability) {
        ResourceLocation id = ResourceLocation.parse(ability.name());
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "tool/" + id.getPath()));
    }

    /** Whether {@code stack} has {@code ability}, by answering it or by being in its item tag ({@link #tag}). */
    public static boolean can(ItemStack stack, ItemAbility ability) {
        return !stack.isEmpty() && (stack.canPerformAction(ability) || stack.is(tag(ability)));
    }

    /** Whether {@code stack} has any of the abilities a tool slot knows: what the table's tool slots accept. */
    public static boolean isTool(ItemStack stack) {
        for (ItemAbility a : ALL)
            if (can(stack, a))
                return true;
        return false;
    }

    /**
     * The slot of the first tool in {@code tools} with {@code ability}, preferring one that is not broken; -1 when none has it. A broken
     * one that is found alone is returned, so the caller can refuse the craft and say why.
     */
    public static int find(List<ItemStack> tools, ItemAbility ability) {
        int broken = -1;
        for (int i = 0; i < tools.size(); i++) {
            ItemStack t = tools.get(i);
            if (!can(t, ability))
                continue;
            if (!ModularStacks.broken(t))
                return i;
            if (broken < 0)
                broken = i;
        }
        return broken;
    }

    /** Wears {@code tool} by {@code points}, never past its last point (broken, not destroyed). Returns the points taken. */
    public static int wear(ItemStack tool, int points) {
        int taken = ModularStacks.cap(tool, Math.max(0, points));
        tool.setDamageValue(tool.getDamageValue() + taken);
        return taken;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import net.minecraft.resources.ResourceLocation;
import java.util.Map;
import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/**
 * What the hand can tell about a modular item at a glance: modifiers and state, never figures (philosophy 10, spec 6).
 * "Head-heavy", "keen", "brittle", the trait and the shape, all from {@link ModularModifiers}. A figure is on the item only once an
 * instrument has printed it there ({@code modular/bench/Measured}); the drawn figures are on the blueprint's card. The parts and what
 * each word means wait behind Ctrl ({@code client/ModularReadings}). Silent Gear's tooltip shows each stat with the reason behind it;
 * the reasons here are the parts.
 */
public final class ModularTooltip {

    private ModularTooltip() {
    }

    // Public so the Shift glossary (client/ModularReadings) prints the same thresholds it judges by.
    /** Heads heavier than this share of the swing's moment read head-heavy. */
    public static final float HEAD_HEAVY = 0.85f;
    public static final float BALANCED_BELOW = 0.6f;
    /** Slower than this swings heavy, quicker than that light. */
    public static final float HEAVY_SWING = 0.9f;
    public static final float LIGHT_SWING = 1.8f;
    /** Toughness under this share of hardness is brittle; hardness under this is soft. */
    public static final float BRITTLE_SHARE = 0.4f;
    public static final float SOFT_HARDNESS = 1f;

    public static void add(ItemStack stack, List<Component> tooltip) {
        GearBuild design = ModularStacks.build(stack);
        if (design == null) {
            tooltip.add(Component.translatable("tooltip.feedback.modular.undesigned").withStyle(ChatFormatting.GRAY));
            return;
        }
        BlueprintCredit credit = BlueprintCredit.of(stack);
        if (credit != null)
            tooltip.add(credit.line());
        ModularFigures f = ModularStacks.figures(stack);
        if (f == null)
            return;
        MutableComponent mods = ModularModifiers.line(ModularModifiers.of(stack));
        if (mods != null)
            tooltip.add(mods);
        MaterialPerks.of(stack).forEach((perk, level) -> tooltip.add(Component.translatable(
                "tooltip.feedback.modular.perk." + perk.getSerializedName(), level).withStyle(ChatFormatting.GOLD)));
        attuned(design, tooltip);
        io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.tooltip(stack, tooltip);
        if (ModularStacks.broken(stack))
            tooltip.add(Component.translatable("tooltip.feedback.modular.broken").withStyle(ChatFormatting.RED));
        else if (f.step() > 0)
            tooltip.add(Component.translatable("tooltip.feedback.modular.wear." + Math.min(f.step(), 3)).withStyle(ChatFormatting.YELLOW));
    }

    /** The written effects at their acting level, then what leaks between the parts; a fitted suit module's after the piece's own. */
    private static void attuned(GearBuild design, List<Component> tooltip) {
        GearData data = GearData.known();
        GearType type = data.types().get(design.type());
        if (type == null)
            return;
        AttunementField.Field field = AttunementField.of(design);
        List<String> sockets = new java.util.ArrayList<>();
        List<GearBuild.Fill> all = new java.util.ArrayList<>();
        design.sockets().forEach((socket, fills) -> fills.forEach(f -> {
            sockets.add(socket);
            all.add(f);
        }));
        for (int i = 0; i < all.size(); i++) {
            GearBuild.Fill part = all.get(i);
            if (!part.held().isEmpty()) {
                GearBuild held = ModularStacks.build(part.held());
                GearType heldType = held == null ? null : data.types().get(held.type());
                if (heldType != null && heldType.behaviour().equals("held_module"))
                    attuned(held, tooltip);
                continue;
            }
            GearPart gp = data.parts().get(part.part());
            if (gp == null)
                continue;
            String role = type.roleOf(sockets.get(i), gp), cls = Attunements.classOf(gp);
            AttunementField.Resolved resolved = field.part(i);
            resolved.acting().forEach((effect, level) -> {
                Attunements.Behaviour b = effect.on(role, cls, level < 0);
                if (part.attuned().containsKey(effect.key()) && b != null && !b.kind().isEmpty()) {
                    MutableComponent line = Component.translatable("tooltip.feedback.attuned." + b.kind(), Math.abs(level)).withStyle(ChatFormatting.LIGHT_PURPLE);
                    int way = resolved.grain().getOrDefault(effect, 0);
                    if (way != 0)
                        line.append(Component.translatable("tooltip.feedback.attuned.grain." + (way > 0 ? "with" : "against")));
                    tooltip.add(line.append(io.github.soundgoodizerfan.feedback.modular.attunement.Twist.note(resolved.twists().getOrDefault(effect, io.github.soundgoodizerfan.feedback.modular.attunement.Twist.NONE))));
                }
            });
        }
        // One line per source, effect and level, however many parts receive it.
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (AttunementField.Leak leak : field.leaks()) {
            String from = sockets.get(leak.source());
            if (!seen.add(from + "|" + leak.effect().id() + "|" + leak.level()))
                continue;
            tooltip.add(Component.translatable("tooltip.feedback.attuned.leaked", Component.translatable("modular.feedback.role." + from),
                    Component.translatable("attunement.feedback." + leak.effect().id().getPath() + (leak.level() < 0 ? ".mirror" : "")),
                    Math.abs(leak.level())).withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    /** One "contains Leather Binding (1)" line per part but the wearing one, whose material the item's name already gives. */
    public static List<MutableComponent> contents(GearBuild design, GearType type) {
        List<MutableComponent> out = new java.util.ArrayList<>();
        for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet()) {
            if (e.getKey().equals(type.wearing()))
                continue;
            for (GearBuild.Fill p : e.getValue())
                out.add(Component.translatable("tooltip.feedback.modular.contains", parts(List.of(p), design, type), p.count()));
        }
        return out;
    }

    /** "Iron head, Wood handle". */
    public static MutableComponent parts(GearBuild design, GearType type) {
        return parts(design.fills(), design, type);
    }

    /** The named parts (fills of {@code design}) as "Iron head, Wood handle". */
    public static MutableComponent parts(List<GearBuild.Fill> parts, GearBuild design, GearType type) {
        MutableComponent out = Component.empty();
        for (GearBuild.Fill p : parts) {
            String socket = null;
            for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet())
                if (e.getValue().contains(p))
                    socket = e.getKey();
            if (socket == null || !type.sockets().containsKey(socket))
                continue;
            if (!out.getSiblings().isEmpty())
                out.append(", ");
            Component named = p.variant().isEmpty() ? Component.translatable("modular.feedback.role." + socket)
                    : Component.translatable("modular.feedback.variant." + p.variant());
            int flaw = Math.min(io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm.MAX_FLAW, p.flawed());
            if (flaw > 0)
                named = Component.translatable("modular.feedback.flaw." + flaw, named);
            // A whole item it carries (a Kill Counter, a spell core) goes by its own name.
            if (!p.held().isEmpty()) {
                out.append(p.held().getHoverName());
                continue;
            }
            ResourceLocation material = p.material();
            out.append(Component.translatable("tooltip.feedback.modular.part",
                    io.github.soundgoodizerfan.feedback.process.Material.name(material), named));
        }
        return out;
    }
}

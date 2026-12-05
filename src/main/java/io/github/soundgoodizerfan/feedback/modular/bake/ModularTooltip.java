// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign.Part;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;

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
        ModularDesign design = ModularStacks.design(stack);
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
        if (ModularStacks.broken(stack))
            tooltip.add(Component.translatable("tooltip.feedback.modular.broken").withStyle(ChatFormatting.RED));
        else if (f.step() > 0)
            tooltip.add(Component.translatable("tooltip.feedback.modular.wear." + Math.min(f.step(), 3)).withStyle(ChatFormatting.YELLOW));
    }

    /** The written effects at their acting level, then what leaks between the parts; a fitted suit module's after the piece's own. */
    private static void attuned(ModularDesign design, List<Component> tooltip) {
        ModularType type = ModularTypes.known(design.type());
        if (type == null)
            return;
        AttunementField.Field field = AttunementField.of(design);
        for (int i = 0; i < design.parts().size(); i++) {
            Part part = design.parts().get(i);
            if (!part.sub().isEmpty()) {
                ModularDesign held = ModularStacks.design(part.sub());
                ModularType heldType = held == null ? null : ModularTypes.known(held.type());
                if (heldType != null && heldType.family() == ModularType.Family.SUIT_MODULE)
                    attuned(held, tooltip);
                continue;
            }
            ModularType.Role role = type.roles().get(part.role());
            if (role == null)
                continue;
            AttunementField.Resolved resolved = field.part(i);
            resolved.acting().forEach((effect, level) -> {
                Attunements.Behaviour b = effect.on(role.name(), role.cls(), level < 0);
                if (part.measures().attuned().containsKey(effect.key()) && b != null && !b.kind().isEmpty()) {
                    MutableComponent line = Component.translatable("tooltip.feedback.attuned." + b.kind(), Math.abs(level)).withStyle(ChatFormatting.LIGHT_PURPLE);
                    int way = resolved.grain().getOrDefault(effect, 0);
                    if (way != 0)
                        line.append(Component.translatable("tooltip.feedback.attuned.grain." + (way > 0 ? "with" : "against")));
                    tooltip.add(line);
                }
            });
        }
        // One line per source, effect and level, however many parts receive it.
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (AttunementField.Leak leak : field.leaks()) {
            ModularType.Role from = type.roles().get(design.parts().get(leak.source()).role());
            if (from == null || !seen.add(from.name() + "|" + leak.effect().id() + "|" + leak.level()))
                continue;
            tooltip.add(Component.translatable("tooltip.feedback.attuned.leaked", Component.translatable("modular.feedback.role." + from.name()),
                    Component.translatable("attunement.feedback." + leak.effect().id().getPath() + (leak.level() < 0 ? ".mirror" : "")),
                    Math.abs(leak.level())).withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    /** One "contains Leather Binding (1)" line per part but the wearing one, whose material the item's name already gives. */
    public static List<MutableComponent> contents(ModularDesign design, ModularType type) {
        List<MutableComponent> out = new java.util.ArrayList<>();
        for (Part p : design.parts()) {
            if (p.role().equals(type.wearRole()) || type.roles().get(p.role()) == null)
                continue;
            out.add(Component.translatable("tooltip.feedback.modular.contains", parts(List.of(p), type), p.count()));
        }
        return out;
    }

    /** "Iron head, Wood handle". */
    public static MutableComponent parts(ModularDesign design, ModularType type) {
        return parts(design.parts(), type);
    }

    /** The named parts as "Iron head, Wood handle". */
    public static MutableComponent parts(List<Part> parts, ModularType type) {
        MutableComponent out = Component.empty();
        for (Part p : parts) {
            ModularType.Role role = type.roles().get(p.role());
            if (role == null)
                continue;
            if (!out.getSiblings().isEmpty())
                out.append(", ");
            Component named = p.variant().isEmpty() ? Component.translatable("modular.feedback.role." + role.name())
                    : Component.translatable("modular.feedback.variant." + p.variant());
            if (p.flaw() > 0)
                named = Component.translatable("modular.feedback.flaw." + p.flaw(), named);
            out.append(Component.translatable("tooltip.feedback.modular.part",
                    Component.translatable("material." + p.material().getNamespace() + "." + p.material().getPath()), named));
        }
        return out;
    }
}

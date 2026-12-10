// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularCause;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularModifiers;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;

/**
 * The figures an instrument has printed on a modular item ({@link io.github.soundgoodizerfan.feedback.modular.bench.Measured}). Nothing
 * is read off an item just by carrying an instrument: each is held against the item and stamps it. A blueprint's card gives the drawn
 * figures free.
 * <p>
 * At the truth tier (the debug helmet) every baked figure prints, exact, iterated off
 * {@link ModularFigures.Fig} so a figure added to the bake shows with no edit here. Holding Ctrl lists the parts and says what each
 * modifier means, in the figure and threshold that decide it, and which part's material it is down to.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class ModularReadings {

    private ModularReadings() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        ModularFigures f = ModularStacks.figures(stack);
        if (f == null)
            return;
        List<Component> tooltip = event.getToolTip();
        glossary(stack, f, tooltip);
        if (stack != hovered) {
            hovered = stack;
            scroll = 0;
        }
        window(readings(stack, f), tooltip);
    }

    /** {@code line} with the parts it is down to while Ctrl is held: {@code Mass - from Iron head}. */
    private static Component caused(Component line, ItemStack stack, ModularFigures.Fig fig) {
        Component cause = cause(stack, fig);
        return cause == null ? line : Readout.gloss(line, "feedback.gloss.modular.cause", cause);
    }

    /** The parts {@code fig} comes from on this item, or null when it is not down to any. */
    private static Component cause(ItemStack stack, ModularFigures.Fig fig) {
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : GearData.known().types().get(design.type());
        if (type == null)
            return null;
        List<GearBuild.Fill> parts = ModularCause.of(fig, design, type, ClientMaterials.get());
        return parts.isEmpty() ? null : ModularTooltip.parts(parts, design, type);
    }

    /** How many reading lines a tooltip lists at once; more than this scroll with the wheel. */
    static final int VISIBLE = 3;

    /** First listed reading. Set by {@link ReadingScroll}, clamped where it is read. */
    static int scroll;
    private static ItemStack hovered = ItemStack.EMPTY;

    /** Every reading this player's instruments give for the item, one entry per line. */
    public static List<Component> readings(ItemStack stack, ModularFigures f) {
        List<Component> out = new ArrayList<>();
        if (Readout.exact(Quantity.FIGURE)) {
            truthFigures(stack, f, out);
            return out;
        }
        // What an instrument stamped on it, exact, as it was read.
        io.github.soundgoodizerfan.feedback.modular.bench.Measured.of(stack).entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(e -> {
            String key = e.getKey();
            // A surveyed engine or gearbox prints its own sheet (its item's tooltip).
            if (key.equals(io.github.soundgoodizerfan.feedback.modular.bench.Measured.SURVEY))
                return;
            if (key.startsWith(io.github.soundgoodizerfan.feedback.modular.bench.Measured.BLOCK)) {
                out.add(Component.translatable("figure.feedback." + key, Readout.figure(Quantity.FIGURE, e.getValue())).withStyle(ChatFormatting.GRAY));
                return;
            }
            Component name = key.startsWith("axis.") ? Component.translatable("modular.feedback.axis." + key.substring(key.lastIndexOf('.') + 1))
                    : Component.translatableWithFallback("modular.feedback.fig." + key, key);
            Component value = key.equals(io.github.soundgoodizerfan.feedback.modular.bench.Measured.RUNG) ? ladder(e.getValue())
                    : Component.literal(Readout.figure(Quantity.FIGURE, e.getValue()));
            out.add(Component.translatable("feedback.readout.measured", name, value).withStyle(ChatFormatting.GRAY));
        });
        return out;
    }

    /** Lists {@link #VISIBLE} readings from {@link #scroll}, with a marker for what is out of sight. */
    private static void window(List<Component> lines, List<Component> tooltip) {
        if (lines.size() <= VISIBLE) {
            tooltip.addAll(lines);
            return;
        }
        int first = Math.max(0, Math.min(scroll, lines.size() - VISIBLE));
        int last = first + VISIBLE;
        tooltip.addAll(lines.subList(first, last));
        tooltip.add(Component.translatable("feedback.readout.more", first, lines.size() - last)
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Every baked figure, exact, one per line. */
    private static void truthFigures(ItemStack stack, ModularFigures f, List<Component> out) {
        // The truth tier prints every baked figure; the ones the type's measures name come first, in its order.
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : GearData.known().types().get(design.type());
        java.util.LinkedHashSet<ModularFigures.Fig> order = new java.util.LinkedHashSet<>(
                io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures.figs(type, null, design, f));
        order.addAll(java.util.Arrays.asList(ModularFigures.Fig.values()));
        for (ModularFigures.Fig fig : order) {
            float value = f.get(fig);
            if (value == 0)
                continue;
            String name = fig.name().toLowerCase(Locale.ROOT);
            out.add(caused(Readout.reading(Quantity.FIGURE, "feedback.readout.attributed",
                    Component.translatableWithFallback("modular.feedback.fig." + name, name),
                    Readout.figure(Quantity.FIGURE, value)), stack, fig));
        }
        out.add(Readout.reading(Quantity.FIGURE, "feedback.readout.modular_wear",
                Readout.figure(Quantity.FIGURE, ModularStacks.worn(stack) * 100), f.step()));
        shieldHeat(stack, f, out);
    }

    /** A shield's face temperature and the capacity it holds at that heat, at the truth tier. */
    private static void shieldHeat(ItemStack stack, ModularFigures f, List<Component> out) {
        net.minecraft.world.level.Level level = Minecraft.getInstance().level;
        if (level == null || !(stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularShield))
            return;
        out.add(Readout.reading(Quantity.FIGURE, "feedback.readout.shield_face", Readout.figure(Quantity.FIGURE,
                io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat.get(stack, level).value())));
        Component hold = Readout.reading(Quantity.FIGURE, "feedback.readout.shield_hold", Readout.figure(Quantity.FIGURE,
                f.get(ModularFigures.Fig.CAPACITY) * io.github.soundgoodizerfan.feedback.modular.combat.ShieldHeat.hold(level, stack)));
        var stands = io.github.soundgoodizerfan.feedback.modular.combat.ShieldHeat.stands(level, stack);
        out.add(stands.isEmpty() ? hold : Readout.gloss(hold, "feedback.gloss.shield_soften",
                Readout.number(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.SHIELD_SOFTEN_ONSET * 100),
                Readout.number(stands.get()), Readout.number(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.SHIELD_SOFTEN_FLOOR * 100)));
    }

    /** Behind Ctrl: the parts, what is fitted, and what each modifier on this item means. A hint to hold it otherwise. */
    private static void glossary(ItemStack stack, ModularFigures f, List<Component> tooltip) {
        List<ModularModifiers.Modifier> mods = ModularModifiers.of(stack);
        int step = ModularStacks.broken(stack) ? 0 : Math.min(f.step(), ModularTuning.WEAR_STEPS.length);
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : GearData.known().types().get(design.type());
        if (mods.isEmpty() && step == 0 && type == null)
            return;
        if (!Readout.glossing()) {
            tooltip.add(Component.translatable("feedback.gloss.hint").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        if (type != null) {
            ModularTooltip.contents(design, type).forEach(c -> tooltip.add(c.withStyle(ChatFormatting.GRAY)));
            io.github.soundgoodizerfan.feedback.weapon.GunSpec.of(stack)
                    .flatMap(io.github.soundgoodizerfan.feedback.weapon.GunTooltip::fittings).ifPresent(tooltip::add);
        }
        for (ModularModifiers.Modifier m : mods) {
            Component line = Component.literal("  ").append(m.line());
            Component cause = m.fig() == null ? null : cause(stack, m.fig());
            tooltip.add(cause == null ? line : Readout.gloss(line, "feedback.gloss.modular.cause", cause));
        }
        if (step > 0)
            tooltip.add(gloss("feedback.gloss.modular.wear",
                    Component.translatable("tooltip.feedback.modular.wear." + step),
                    Readout.number(ModularTuning.WEAR_STEPS[step - 1] * 100),
                    Readout.number(ModularTuning.WEAR_FACTOR[step] * 100)));
    }

    private static Component gloss(String key, Object... args) {
        return Component.literal("  ").append(Component.translatable(key, args)).withStyle(ChatFormatting.DARK_GRAY);
    }

    /** A file set's print: which two files the edge falls between, the hardest it is not scratched by and the softest that scratches it. */
    private static Component ladder(float hardness) {
        float[] files = ModularTuning.SCRATCH_FILES;
        if (hardness < files[0])
            return Component.translatable("feedback.readout.hardness.softer", Integer.toString(1));
        for (int i = files.length - 1; i >= 0; i--)
            if (hardness >= files[i])
                return i == files.length - 1
                        ? Component.translatable("feedback.readout.hardness.harder", i + 1)
                        : Component.translatable("feedback.readout.hardness.between", i + 1, i + 2);
        return Component.empty();
    }
}

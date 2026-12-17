// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.client.card.CardAnchors;
import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardScale;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.ReachCard;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** How a material burns. One card per material with a flame temperature that has an item or a fluid. */
public record FuelCard(ResourceLocation id, Material material) implements CardView {

    public static final String KIND = "feedback:fuel";
    public static final int WIDTH = 168, HEIGHT = 70 + ReachCard.HEIGHT;
    private static final int ROW = 11;

    /** The reach block goes under the burn and spread chips (the lowest, at 42). */
    private static final int REACH_Y = 54;

    @Override
    public int contentHeight() {
        return REACH_Y + ReachCard.HEIGHT;
    }

    public static List<FuelCard> cards(Map<ResourceLocation, Material> materials) {
        List<FuelCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.get(MaterialFacets.COMBUSTION).flatMap(c -> c.flameTemperature()).isPresent() && (!m.shownStacks(id).isEmpty() || liquid(id) != null))
                out.add(new FuelCard(id, m));
        });
        return out;
    }

    /** The liquid (not gas) a material is, by its id, or null: a fuel with no item form is poured, not stoked. */
    private static Fluid liquid(ResourceLocation id) {
        var fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(id);
        return fluid == Fluids.EMPTY || io.github.soundgoodizerfan.feedback.core.fluid.Fluids.isGas(fluid) ? null : fluid;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.fuel");
    }

    @Override
    public List<CardSlot> slots() {
        // Another mod's tallow burns as tallow: its items fuel the card too.
        List<ItemStack> items = material.shownStacks(id);
        var fluid = liquid(id);
        List<FluidStack> fluids = fluid == null ? List.of() : List.of(new FluidStack(fluid, FTuning.BUCKET_MB));
        return List.of(new CardSlot(WIDTH - 19, 1, CardSlot.Role.INPUT, items, fluids, List.of()));
    }

    /** The flame temperature on a heat strip against a campfire and lava; its ends are the coolest and hottest fuel loaded. */
    private CardScale strip() {
        float flame = material.get(MaterialFacets.COMBUSTION).orElseThrow().flameTemperature().get().value(), lo = flame, hi = flame;
        for (Material m : io.github.soundgoodizerfan.feedback.process.ClientMaterials.get().values()) {
            float t = m.get(MaterialFacets.COMBUSTION).flatMap(c -> c.flameTemperature()).map(v -> v.value()).orElse(0f);
            if (t > 0f) {
                lo = Math.min(lo, t);
                hi = Math.max(hi, t);
            }
        }
        return CardScale.auto(12, 30, 90, lo, hi, CardAnchors.heat(), flame, Readout.number(flame), "Tu",
                List.of(Component.translatable("feedback.jei.fuel.flame")), CardAnchors.unitTu());
    }

    private List<CardChip> chips() {
        var c = material.get(MaterialFacets.COMBUSTION).orElseThrow();
        List<CardChip> out = new ArrayList<>();
        out.add(CardChip.icon(CardChip.Glyph.THERMOMETER, 1, 29, List.of(Component.translatable("feedback.jei.fuel.flame"))));
        if (c.burnTicks().isPresent())
            out.add(CardChip.prefix(CardChip.Glyph.CLOCK, 1, 42, Readout.number(c.burnTicks().get() / FTuning.TICKS_PER_SECOND), "s",
                    List.of(Component.translatable("feedback.jei.fuel.burn", c.burnTicks().get())), List.of(Component.translatable("feedback.jei.unit.s"))));
        out.add(CardChip.prefix(CardChip.Glyph.FLAME, 74, 42, Readout.number(c.spread()), "",
                List.of(Component.translatable("feedback.jei.fuel.spread")), List.of()));
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        List<Component> chip = CardChip.hover(chips(), mouseX, mouseY);
        return chip.isEmpty() ? strip().hoverAt(mouseX, mouseY) : chip;
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("material." + id.getNamespace() + "." + id.getPath())
                .getString().toUpperCase(Locale.ROOT), 1, 1, 0xFF3F3F3F, false);
        graphics.fill(1, 22, WIDTH - 1, 23, 0x40000000);
        strip().draw(graphics);
        CardChip.drawAll(graphics, chips());
        ReachCard.draw(graphics, WIDTH, REACH_Y,io.github.soundgoodizerfan.feedback.instrument.Quantity.TEMPERATURE, 0xFF7A7A7A, 0xFF262626);
    }
}

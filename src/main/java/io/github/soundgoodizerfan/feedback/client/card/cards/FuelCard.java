// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

    public static List<FuelCard> cards(Map<ResourceLocation, Material> materials) {
        List<FuelCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.combustion().flatMap(c -> c.flameTemperature()).isPresent() && (!m.shownStacks(id).isEmpty() || liquid(id) != null))
                out.add(new FuelCard(id, m));
        });
        return out;
    }

    /** The liquid (not gas) a material is, by its id, or null: a fuel with no item form is poured, not stoked. */
    private static Fluid liquid(ResourceLocation id) {
        var fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(id);
        return fluid == Fluids.EMPTY || fluid.getFluidType().isLighterThanAir() ? null : fluid;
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

    private static void row(GuiGraphics graphics, Font font, int y, String labelKey, String value) {
        graphics.drawString(font, Component.translatable(labelKey), 1, y, 0xFF7A7A7A, false);
        graphics.drawString(font, value, 84, y, 0xFF262626, false);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("material." + id.getNamespace() + "." + id.getPath())
                .getString().toUpperCase(Locale.ROOT), 1, 1, 0xFF3F3F3F, false);
        graphics.fill(1, 22, WIDTH - 1, 23, 0x40000000);
        int y = 28;
        var c = material.combustion().orElseThrow();
        row(graphics, font, y, "feedback.jei.fuel.flame", Readout.number(c.flameTemperature().get().value()) + " Tu");
        y += ROW;
        if (c.burnTicks().isPresent()) {
            row(graphics, font, y, "feedback.jei.fuel.burn", c.burnTicks().get() + " t (" + Readout.number(c.burnTicks().get() / FTuning.TICKS_PER_SECOND) + " s)");
            y += ROW;
        }
        row(graphics, font, y, "feedback.jei.fuel.spread", Readout.number(c.spread()));
        ReachCard.draw(graphics, WIDTH, 70, io.github.soundgoodizerfan.feedback.instrument.Quantity.TEMPERATURE, 0xFF7A7A7A, 0xFF262626);
    }
}

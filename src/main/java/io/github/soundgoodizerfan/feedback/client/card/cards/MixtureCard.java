// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.client.card.CardAnchors;
import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.ReachCard;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.process.Mixture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A mixture card: a part slot per constituent, each with a share bar showing the window it must sit in; one stacked bar of the whole mix with
 * a grey segment for what else may be in it; a heat chip and a free-fall chip. The Mixer, the Reloading Press and a crucible's melt ledger ask this table.
 */
public record MixtureCard(Mixture recipe) implements CardView {

    private static final int WIDTH = 168, ROW = 16, TOP = 13, BAR_X = 29, BAR_W = 90, MAX_PARTS = 5;
    private static final int HEIGHT = TOP + ROW * MAX_PARTS + 12 + 22 + ReachCard.HEIGHT;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626, TRACK = 0xFF8B8B8B, STRAY = 0xFFBDBDBD;
    private static final int[] PART_COLOURS = {0xFF4F7FBF, 0xFFC9803A, 0xFF4FA05A, 0xFFA85C9E, 0xFFBFA43A};

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** The reach block goes under the heat chips (and the bar); a row of parts each takes {@link #ROW}. */
    private int reachY() {
        return Math.max(barY() + 8, CardChip.bottom(chips()) + 2);
    }

    @Override
    public int contentHeight() {
        return reachY() + ReachCard.HEIGHT;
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
        return Component.translatable("feedback.jei.mixture");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        // Parts are material amounts, not items: each part's slot shows one plain form and names the material; a lookup on any item of it still lists the mix under Uses.
        var materials = io.github.soundgoodizerfan.feedback.process.ClientMaterials.get();
        int row = 0;
        for (var id : recipe.parts().keySet()) {
            int y = TOP + ROW * row++;
            var trait = Mixture.traitOf(id);
            if (trait != null) {
                // A trait part: cycles the materials with the trait, one plain form each.
                var having = materials.entrySet().stream().filter(e -> e.getValue().traits().contains(trait) && !e.getValue().plainStack(e.getKey()).isEmpty()).toList();
                if (having.isEmpty())
                    continue;
                var slot = builder.addInputSlot(1, y).setStandardSlotBackground();
                having.forEach(e -> slot.addPlain(e.getKey(), e.getValue()));
                slot.addTooltip(Component.translatable("feedback.jei.mixture.trait." + trait.name().toLowerCase(Locale.ROOT)))
                        .addTooltip(window(recipe.parts().get(id)));
                continue;
            }
            var material = materials.get(id);
            if (material != null && !material.plainStack(id).isEmpty())
                builder.addInputSlot(1, y).setStandardSlotBackground().addMaterial(id, material).addTooltip(window(recipe.parts().get(id)));
        }
        if (recipe.hasFluidResult())
            builder.addOutputSlot(WIDTH - 19, 1).setOutputSlotBackground()
                    .addFluidStack(recipe.resultFluid().getFluid(), recipe.resultFluid().getAmount()).setFluidRenderer(Math.max(1, recipe.resultFluid().getAmount()), false, 16, 16);
        else
            builder.addOutputSlot(WIDTH - 19, 1).setOutputSlotBackground().addItemStack(recipe.result());
        return builder.slots();
    }

    /** "This part must be 55 to 65% of the mix." */
    private static Component window(Mixture.Range part) {
        return Component.translatable("feedback.jei.mixture.window", Math.round(part.min() * 100), Math.round(part.max() * 100));
    }

    private List<CardChip> chips() {
        List<CardChip> out = new ArrayList<>();
        int y = TOP + ROW * recipe.parts().size() + 12, x = 1;
        boolean floor = recipe.minTemperature().value() > -Float.MAX_VALUE, ceiling = recipe.maxTemperature().value() < Float.MAX_VALUE;
        String min = Readout.number(recipe.minTemperature().value()), max = Readout.number(recipe.maxTemperature().value());
        String band = floor && ceiling ? min + "-" + max : floor ? ">= " + min : ceiling ? "<= " + max : "";
        CardChip heat = band.isEmpty()
                ? CardChip.prefix(CardChip.Glyph.THERMOMETER, x, y, Component.translatable("feedback.jei.dip.any").getString(), "", List.of(Component.translatable("feedback.jei.mixture.heat")), List.of())
                : CardChip.prefix(CardChip.Glyph.THERMOMETER, x, y, band, "Tu", List.of(Component.translatable("feedback.jei.mixture.heat")), CardAnchors.unitTu());
        out.add(heat);
        if (recipe.freeFall())
            out.add(CardChip.icon(CardChip.Glyph.WEIGHT, x, y + 10, List.of(Component.translatable("feedback.jei.mixture.free_fall"))));
        int row = 0;
        for (var part : recipe.parts().values()) {
            if (part.dispersed())
                out.add(CardChip.badge(CardChip.Glyph.CELL, 1, TOP + ROW * row, List.of(Component.translatable("feedback.jei.mixture.dispersed"))));
            row++;
        }
        return out;
    }

    private int barY() {
        return TOP + ROW * recipe.parts().size() + 3;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        List<Component> chip = CardChip.hover(chips(), mouseX, mouseY);
        if (!chip.isEmpty())
            return chip;
        int row = 0;
        for (var part : recipe.parts().values()) {
            int y = TOP + ROW * row++;
            if (mouseX >= BAR_X && mouseX < BAR_X + BAR_W + 40 && mouseY >= y && mouseY < y + 16)
                return List.of(window(part));
        }
        if (mouseX >= BAR_X && mouseX < BAR_X + BAR_W && mouseY >= barY() - 2 && mouseY <= barY() + 8)
            return List.of(recipe.stray() > 0 ? Component.translatable("feedback.jei.mixture.stray", Math.round(recipe.stray() * 100))
                    : Component.translatable("feedback.jei.mixture.pure"));
        return List.of();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, (recipe.hasFluidResult() ? recipe.resultFluid().getHoverName() : recipe.result().getHoverName()).getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 24, TITLE_COLOUR);
        int row = 0;
        float sum = 0f;
        for (var part : recipe.parts().values()) {
            int y = TOP + ROW * row, colour = PART_COLOURS[row % PART_COLOURS.length];
            graphics.fill(BAR_X, y + 5, BAR_X + BAR_W, y + 11, TRACK);
            graphics.fill(BAR_X + Math.round(part.min() * BAR_W), y + 4, BAR_X + Math.max(Math.round(part.max() * BAR_W), Math.round(part.min() * BAR_W) + 1), y + 12, colour);
            graphics.drawString(font, Math.round(part.min() * 100) + "-" + Math.round(part.max() * 100), BAR_X + BAR_W + 3, y + 4, VALUE_COLOUR, false);
            graphics.drawString(font, "%", BAR_X + BAR_W + 3 + font.width(Math.round(part.min() * 100) + "-" + Math.round(part.max() * 100)) + 1, y + 4, LABEL_COLOUR, false);
            sum += (part.min() + part.max()) / 2f;
            row++;
        }
        // The mix as one bar: each part at the middle of its window, then the grey share anything else may take.
        int y = barY(), x = BAR_X;
        row = 0;
        float total = Math.max(1f, sum + recipe.stray());
        for (var part : recipe.parts().values()) {
            int w = Math.round((part.min() + part.max()) / 2f / total * BAR_W);
            graphics.fill(x, y, x + w, y + 6, PART_COLOURS[row++ % PART_COLOURS.length]);
            x += w;
        }
        if (recipe.stray() > 0)
            graphics.fill(x, y, BAR_X + BAR_W, y + 6, STRAY);
        graphics.fill(BAR_X, y + 6, BAR_X + BAR_W, y + 7, 0x40000000);
        CardChip.drawAll(graphics, chips());
        ReachCard.draw(graphics, WIDTH, reachY(),io.github.soundgoodizerfan.feedback.instrument.Quantity.TEMPERATURE, LABEL_COLOUR, VALUE_COLOUR);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardDepth;
import io.github.soundgoodizerfan.feedback.client.card.CardFlow;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardScale;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.ReachCard;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.geology.Basin;
import io.github.soundgoodizerfan.feedback.process.ClientTable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * A fluid vein card (a basin kind): the fluid it holds, the seep that shows it, a depth strip, the volume in place against a bucket, the
 * light and sulfur shares of its crude as two bars, and chips for drive, size, density and dimension. Output slots, so looking up crude oil shows
 * where it is found.
 */
public record BasinCard(Basin basin) implements CardView {

    private static final int WIDTH = 168, HEIGHT = 118 + ReachCard.HEIGHT, DEPTH_X = 152, DEPTH_H = 52, BAR_X = 12, BAR_W = 80;
    private static final int VOLUME_Y = 40, LIGHT_Y = 55, SULFUR_Y = 69, FLOW_Y = 86;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626, TRACK = 0xFF8B8B8B, LIGHT = 0xFFD9C27A, SULFUR = 0xFFC9B21A;

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** The reach block goes under the last chip. */
    private int reachY() {
        return CardChip.bottom(chips()) + 2;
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
        return Component.translatable("feedback.jei.basin");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        builder.addSlot(CardSlot.Role.OUTPUT, 1, 14).setOutputSlotBackground()
                .addFluidStack(BuiltInRegistries.FLUID.get(basin.fluid()), FTuning.BUCKET_MB).setFluidRenderer(FTuning.BUCKET_MB, false, 16, 16);
        basin.indicator().ifPresent(id -> builder.addOutputSlot(32, 14).setOutputSlotBackground()
                .addItemStack(new ItemStack(BuiltInRegistries.ITEM.get(id))));
        return builder.slots();
    }

    private CardScale volume() {
        float lo = basin.volumeMb(), hi = lo;
        for (Basin other : io.github.soundgoodizerfan.feedback.geology.BasinTable.get().clientEntries()) {
            lo = Math.min(lo, other.volumeMb());
            hi = Math.max(hi, other.volumeMb());
        }
        return CardScale.auto(BAR_X, VOLUME_Y, BAR_W, lo, hi,
                List.of(new CardScale.Mark(FTuning.BUCKET_MB, Component.translatable("feedback.jei.basin.bucket", FTuning.BUCKET_MB))),
                basin.volumeMb(), Readout.number(scaled(basin.volumeMb())), unit(basin.volumeMb()), List.of(Component.translatable("feedback.jei.basin.volume.tip")),
                List.of(Component.translatable(basin.volumeMb() >= FTuning.BUCKET_MB ? "feedback.jei.unit.bucket" : "feedback.jei.unit.mb")));
    }

    /** A vein holds millions of mB: print it in buckets (B) or thousands of buckets (kB) so the figure stays short. */
    private static float scaled(float mb) {
        return mb >= 1000f * FTuning.BUCKET_MB ? mb / (1000f * FTuning.BUCKET_MB) : mb >= FTuning.BUCKET_MB ? mb / FTuning.BUCKET_MB : mb;
    }

    private static String unit(float mb) {
        return mb >= 1000f * FTuning.BUCKET_MB ? "kB" : mb >= FTuning.BUCKET_MB ? "B" : "mB";
    }

    private List<CardChip> chips() {
        List<CardChip> out = new ArrayList<>();
        out.add(CardChip.icon(CardChip.Glyph.DROP, 1, VOLUME_Y - 1, List.of(Component.translatable("feedback.jei.basin.volume.tip"))));
        if (basin.indicator().isPresent())
            out.add(CardChip.badge(CardChip.Glyph.EYE, 32, 14, List.of(Component.translatable("feedback.jei.basin.seep.tip"))));
        out.add(CardChip.icon(CardChip.Glyph.LEAF, 1, LIGHT_Y - 1, List.of(Component.translatable("feedback.jei.basin.light.tip", Readout.number(basin.crude().lightFraction() * 100f)))));
        out.add(CardChip.icon(CardChip.Glyph.FLASK, 1, SULFUR_Y - 1, List.of(Component.translatable("feedback.jei.basin.sulfur.tip", Readout.number(basin.crude().sulfur() * 100f)))));
        CardFlow flow = new CardFlow(1, FLOW_Y, WIDTH);
        flow.add(CardChip.Glyph.GAUGE, Readout.number(basin.drivePu()), "Pu", Component.translatable("feedback.jei.basin.drive.tip"), "feedback.jei.unit.pu");
        flow.add(CardChip.Glyph.DRILL, basin.minY() + ".." + basin.maxY(), "Y", Component.translatable("feedback.jei.basin.depth.tip"), "feedback.jei.unit.y");
        flow.add(CardChip.Glyph.WEIGHT, Readout.number(basin.crude().density()), "Mu/mB", Component.translatable("feedback.jei.basin.density.tip"), "feedback.unit.density.hover");
        List<Component> dims = new ArrayList<>(List.of(Component.translatable("feedback.jei.ore_vein.dimension.tip")));
        basin.dimensions().forEach(d -> dims.add(Component.literal(d.getPath())));
        flow.add(CardChip.Glyph.GLOBE, "", "", dims, null);
        flow.add(CardChip.Glyph.GAUGE, basin.radius() + "x" + basin.thickness(), "blocks", Component.translatable("feedback.jei.ore_vein.size.tip", basin.radius(), basin.thickness()), null);
        out.addAll(flow.chips());
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        List<Component> chip = CardChip.hover(chips(), mouseX, mouseY);
        if (!chip.isEmpty())
            return chip;
        List<Component> depth = CardDepth.hover(DEPTH_X, 14, DEPTH_H, basin.minY(), basin.maxY(), mouseX, mouseY, Component.translatable("feedback.jei.basin.depth.tip"));
        return depth.isEmpty() ? volume().hoverAt(mouseX, mouseY) : depth;
    }

    private static void share(GuiGraphics graphics, int y, float share, int colour) {
        graphics.fill(BAR_X, y, BAR_X + BAR_W, y + 5, TRACK);
        graphics.fill(BAR_X, y, BAR_X + Math.round(Math.max(0f, Math.min(1f, share)) * BAR_W), y + 5, colour);
        graphics.drawString(Minecraft.getInstance().font, Readout.number(share * 100f) + "%", BAR_X + BAR_W + 3, y - 2, VALUE_COLOUR, false);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var font = Minecraft.getInstance().font;
        CardText.title(graphics, font, basin.kind().replace('_', ' ').toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        CardDepth.draw(graphics, DEPTH_X, 14, DEPTH_H, basin.minY(), basin.maxY());
        volume().draw(graphics);
        share(graphics, LIGHT_Y, basin.crude().lightFraction(), LIGHT);
        share(graphics, SULFUR_Y, basin.crude().sulfur(), SULFUR);
        CardChip.drawAll(graphics, chips());
        ReachCard.draw(graphics, WIDTH, reachY(),io.github.soundgoodizerfan.feedback.instrument.Quantity.PRESSURE, LABEL_COLOUR, VALUE_COLOUR);
    }
}

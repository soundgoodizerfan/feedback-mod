// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.ReachCard;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.geology.Basin;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
/**
 * A fluid vein card: a basin kind (petrochemistry spec 2.3) -- the fluid it holds, its seep on the
 * surface, and where, how big, how full and how hard it drives. Output slots, so looking up crude
 * oil shows where it is found.
 */
public record BasinCard(Basin basin) implements CardView {


    private static final int WIDTH = 168, HEIGHT = 108 + ReachCard.HEIGHT;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    private static void row(GuiGraphics graphics, Font font, int y, String labelKey, String value) {
        graphics.drawString(font, Component.translatable(labelKey), 1, y, LABEL_COLOUR, false);
        graphics.drawString(font, value, 84, y, VALUE_COLOUR, false);
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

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
        basin.indicator().ifPresent(id -> builder.addOutputSlot(WIDTH - 19, 14).setOutputSlotBackground()
                .addItemStack(new ItemStack(BuiltInRegistries.ITEM.get(id))));
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {

        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, basin.kind().replace('_', ' ').toUpperCase(Locale.ROOT), 1, 1, TITLE_COLOUR, false);
        int y = 36;
        row(graphics, font, y, "feedback.jei.basin.depth", "Y " + basin.minY() + " .. " + basin.maxY());
        y += 10;
        row(graphics, font, y, "feedback.jei.basin.size", basin.radius() + " x " + basin.thickness() + " blocks");
        y += 10;
        row(graphics, font, y, "feedback.jei.basin.weight", Integer.toString(basin.weight()));
        y += 10;
        row(graphics, font, y, "feedback.jei.basin.volume", Readout.number(basin.volumeMb()) + " mB");
        y += 10;
        row(graphics, font, y, "feedback.jei.basin.drive", Readout.number(basin.drivePu()) + " Pu");
        y += 10;
        row(graphics, font, y, "feedback.jei.basin.density", Readout.number(basin.crude().density()) + " Mu/mB");
        y += 10;
        row(graphics, font, y, "feedback.jei.basin.sulfur", Readout.number(basin.crude().sulfur() * 100f) + "%");
        y += 10;
        row(graphics, font, y, "feedback.jei.basin.light", Readout.number(basin.crude().lightFraction() * 100f) + "%");
        y += 10;
        row(graphics, font, y, "feedback.jei.basin.dimension", String.join(", ",
                basin.dimensions().stream().map(ResourceLocation::getPath).toList()));
        ReachCard.draw(graphics, WIDTH, 108, io.github.soundgoodizerfan.feedback.instrument.Quantity.PRESSURE, LABEL_COLOUR, VALUE_COLOUR);
        if (basin.indicator().isPresent()) {
            Component seep = Component.translatable("feedback.jei.basin.seep");
            graphics.drawString(font, seep, WIDTH - 23 - font.width(seep), 19, LABEL_COLOUR, false);
        }
    }
}

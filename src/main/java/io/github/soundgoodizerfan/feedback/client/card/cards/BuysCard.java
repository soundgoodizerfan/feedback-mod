// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.village.VillageEconomy;
import io.github.soundgoodizerfan.feedback.village.Want;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
/** A line of what villagers buy: the item (an apple stands for any food), the emeralds each, and the daily cap. */
public record BuysCard(Want want) implements CardView {


    private static final int WIDTH = 168, HEIGHT = 60;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    private static Component buyer(Want want) {
        if (want.profession().equals(Want.ANY))
            return Component.translatable("feedback.jei.buys.any");
        if (want.profession().equals(VillageEconomy.WANDERER))
            return Component.translatable("entity.minecraft.wandering_trader");
        return Component.translatable("entity." + want.profession().getNamespace() + ".villager." + want.profession().getPath());
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** The slot row, the daily-maximum chip under it, and the food note (wrapped to its column) beside the slots. */
    @Override
    public int contentHeight() {
        int end = Math.max(18 + SLOT_END, io.github.soundgoodizerfan.feedback.client.card.CardChip.bottom(chips()));
        if (want.food())
            end = Math.max(end, 22 + CardText.LINE * Minecraft.getInstance().font.split(Component.translatable("feedback.jei.buys.food"), 105).size());
        return end;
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
        return Component.translatable("feedback.jei.villager_trade");
    }

    @Override
    public List<CardSlot> slots() {

        CardLayout builder = new CardLayout();

        // Emeralds stay on the left as in the goods card; the arrow points at them from the item.
        builder.addOutputSlot(1, 18).setOutputSlotBackground().addItemStack(new ItemStack(Items.EMERALD, want.price()));
        builder.addSlot(CardSlot.Role.INPUT, WIDTH - 19, 18).setStandardSlotBackground().addItemStack(want.icon());
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {

        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, buyer(want).getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        CardText.arrowLeft(graphics, 20, 27, 10);
        if (want.food())
            CardText.wrap(graphics, font, Component.translatable("feedback.jei.buys.food"), 32, 22, 105, VALUE_COLOUR);
        io.github.soundgoodizerfan.feedback.client.card.CardChip.drawAll(graphics, chips());
    }

    /** The daily cap, as a chip between the slots. */
    private List<io.github.soundgoodizerfan.feedback.client.card.CardChip> chips() {
        return List.of(io.github.soundgoodizerfan.feedback.client.card.CardChip.prefix(io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.CLOCK,
                60, 36, String.valueOf(want.max()), "a day", List.of(Component.translatable("feedback.jei.buys.max", want.max())), List.of()));
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return io.github.soundgoodizerfan.feedback.client.card.CardChip.hover(chips(), mouseX, mouseY);
    }
}

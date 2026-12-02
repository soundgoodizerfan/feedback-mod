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
        return Component.translatable("feedback.jei.buys");
    }

    @Override
    public List<CardSlot> slots() {

        CardLayout builder = new CardLayout();

        builder.addSlot(CardSlot.Role.INPUT, 1, 18).setStandardSlotBackground().addItemStack(want.icon());
        builder.addOutputSlot(143, 18).setOutputSlotBackground().addItemStack(new ItemStack(Items.EMERALD, want.price()));
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {

        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, buyer(want).getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        // Between the two slots.
        int room = 115;
        int y = CardText.wrap(graphics, font, want.food() ? Component.translatable("feedback.jei.buys.food") : want.icon().getHoverName(), 24, 14, room, VALUE_COLOUR);
        y = CardText.wrap(graphics, font, Component.translatable("feedback.jei.buys.each", want.price()), 24, y, room, LABEL_COLOUR);
        CardText.wrap(graphics, font, Component.translatable("feedback.jei.buys.max", want.max()), 24, y, room, LABEL_COLOUR);
    }
}

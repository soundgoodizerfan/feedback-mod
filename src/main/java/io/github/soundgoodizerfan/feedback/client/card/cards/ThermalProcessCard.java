// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.List;

import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.ThermalCard;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** A thermal process (melting, smelting, alloying, cooking...) as a card; {@link ThermalCard} lays out and draws it. */
public record ThermalProcessCard(ThermalProcess recipe) implements CardView {

    public static final int WIDTH = 168;

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return ThermalCard.HEIGHT;
    }

    @Override
    public int contentHeight() {
        return ThermalCard.contentHeight(recipe, slots());
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.thermal_process");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        ThermalCard.layout(builder, recipe);
        return builder.slots();
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return ThermalCard.tooltipAt(recipe, io.github.soundgoodizerfan.feedback.client.card.CardDisplay.slots(this), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        ThermalCard.draw(recipe, io.github.soundgoodizerfan.feedback.client.card.CardDisplay.slots(this), graphics);
    }
}

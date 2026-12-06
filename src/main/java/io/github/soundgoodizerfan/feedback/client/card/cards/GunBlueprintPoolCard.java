// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The gun blueprints that turn up in chests, in a grid of slots, and (on their own cards) the early guns skeletons carry. A source chip says which, and
 * its hover says where to look. At most {@link #PER_CARD} to a card.
 */
public record GunBlueprintPoolCard(List<GunBlueprintPool.Listing> entries, boolean skeletons) implements CardView {

    public static final int PER_CARD = 18, COLUMNS = 9;
    private static final int WIDTH = 168, HEIGHT = 54, GRID_Y = 14;
    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** One row of slots for each {@link #COLUMNS} entries. */
    @Override
    public int contentHeight() {
        return GRID_Y + 18 * ((entries.size() + COLUMNS - 1) / COLUMNS);
    }

    /** Chest cards for every listing, then skeleton cards for the early ones, each at most {@link #PER_CARD} slots. */
    public static List<GunBlueprintPoolCard> cards(List<GunBlueprintPool.Listing> listings) {
        List<GunBlueprintPoolCard> out = new ArrayList<>();
        for (boolean skeletons : new boolean[] {false, true}) {
            List<GunBlueprintPool.Listing> pool = listings.stream().filter(l -> !skeletons || l.early()).toList();
            for (int i = 0; i < pool.size(); i += PER_CARD)
                out.add(new GunBlueprintPoolCard(pool.subList(i, Math.min(pool.size(), i + PER_CARD)), skeletons));
        }
        return out;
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
        return Component.translatable("feedback.jei.gun_blueprint_pool");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        for (int i = 0; i < entries.size(); i++)
            builder.addOutputSlot(1 + 18 * (i % COLUMNS), GRID_Y + 18 * (i / COLUMNS)).setOutputSlotBackground().addItemStack(GunBlueprintPool.blueprint(entries.get(i).design()));
        return builder.slots();
    }

    private List<CardChip> chips() {
        return List.of(skeletons
                ? CardChip.prefix(CardChip.Glyph.SKULL, 1, 2, Component.translatable("feedback.jei.gun_blueprint_pool.skeletons").getString(), "",
                        List.of(Component.translatable("feedback.jei.gun_blueprint_pool.early")), List.of())
                : CardChip.prefix(CardChip.Glyph.CHEST, 1, 2, Component.translatable("feedback.jei.gun_blueprint_pool.chests").getString(), "",
                        List.of(Component.translatable("feedback.jei.gun_blueprint_pool.chests.tip")), List.of()));
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return CardChip.hover(chips(), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        CardChip.drawAll(graphics, chips());
    }
}

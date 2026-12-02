// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool;
import net.minecraft.client.Minecraft;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
/** A gun blueprint that turns up in chests, and in skeletons' hands if the gun is an early one. */
public record GunBlueprintPoolCard(GunBlueprintPool.Listing entry) implements CardView {


    private static final int WIDTH = 168, HEIGHT = 44;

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
        return Component.translatable("feedback.jei.gun_blueprint_pool");
    }

    @Override
    public List<CardSlot> slots() {

        CardLayout builder = new CardLayout();

        builder.addOutputSlot(143, 6).setOutputSlotBackground().addItemStack(GunBlueprintPool.blueprint(entry.design()));
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {

        var font = Minecraft.getInstance().font;
        // Short of the blueprint's slot.
        int y = CardText.wrap(graphics, font, Component.translatable("feedback.jei.gun_blueprint_pool.chests"), 1, 3, 135, 0xFF262626);
        if (entry.early())
            CardText.wrap(graphics, font, Component.translatable("feedback.jei.gun_blueprint_pool.early"), 1, y + 2, 135, 0xFF7A7A7A);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.RemovalCard;
import io.github.soundgoodizerfan.feedback.process.ClientRemovals;
import io.github.soundgoodizerfan.feedback.process.Removal;
import java.util.List;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the material_removal cards; RemovalCard holds their slots and drawing, shared with the in-game guide. */
public class RemovalCategory extends ViewCategory<Removal> {

    static final RecipeType<Removal> TYPE = RecipeType.create("feedback", "material_removal", Removal.class);

    public RemovalCategory() {
        super(TYPE, Component.translatable("feedback.jei.material_removal"), new SwarfIcon(), RemovalCard.WIDTH_PX, RemovalCard.HEIGHT_PX, RemovalCard::new);
    }

    /** The swarf of every metal that has a removal, one a second: the waste names the family, and no one metal stands for it. */
    private static final class SwarfIcon implements IDrawable {

        private List<Removal> from;
        private List<ItemStack> swarf = List.of();

        @Override
        public int getWidth() {
            return 16;
        }

        @Override
        public int getHeight() {
            return 16;
        }

        @Override
        public void draw(GuiGraphics graphics, int x, int y) {
            // The table is replaced whole on a sync, so its identity says when to read it again.
            if (from != ClientRemovals.get()) {
                from = ClientRemovals.get();
                swarf = from.stream().map(Removal::swarf).filter(s -> !s.isEmpty()).map(ItemStack::getItem).distinct().map(ItemStack::new).toList();
            }
            if (!swarf.isEmpty())
                graphics.renderItem(swarf.get((int) (Util.getMillis() / 1000L % swarf.size())), x, y);
        }
    }
}

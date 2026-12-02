// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.CardText;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.village.VillageEconomy;
import io.github.soundgoodizerfan.feedback.village.Want;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A line of what villagers buy: the item (an apple stands for any food), the emeralds each, and the daily cap. */
public class BuysCategory implements IRecipeCategory<Want> {

    static final RecipeType<Want> TYPE = RecipeType.create("feedback", "buys", Want.class);

    private static final int WIDTH = 168, HEIGHT = 60;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    private final IDrawable icon;

    public BuysCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(Items.EMERALD));
    }

    @Override
    public RecipeType<Want> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("feedback.jei.buys");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Want want, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 18).setStandardSlotBackground().addItemStack(want.icon());
        builder.addOutputSlot(143, 18).setOutputSlotBackground().addItemStack(new ItemStack(Items.EMERALD, want.price()));
    }

    @Override
    public void draw(Want want, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, buyer(want).getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        // Between the two slots.
        int room = 115;
        int y = CardText.wrap(graphics, font, want.food() ? Component.translatable("feedback.jei.buys.food") : want.icon().getHoverName(), 24, 14, room, VALUE_COLOUR);
        y = CardText.wrap(graphics, font, Component.translatable("feedback.jei.buys.each", want.price()), 24, y, room, LABEL_COLOUR);
        CardText.wrap(graphics, font, Component.translatable("feedback.jei.buys.max", want.max()), 24, y, room, LABEL_COLOUR);
    }

    private static Component buyer(Want want) {
        if (want.profession().equals(Want.ANY))
            return Component.translatable("feedback.jei.buys.any");
        if (want.profession().equals(VillageEconomy.WANDERER))
            return Component.translatable("entity.minecraft.wandering_trader");
        return Component.translatable("entity." + want.profession().getNamespace() + ".villager." + want.profession().getPath());
    }
}

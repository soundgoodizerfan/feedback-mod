// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A JEI category whose recipes are shown as {@link CardView}s (a recipe may be its own card, or be wrapped by one): the slots and the drawing live in the card (shared with the in-game guide), and this
 * class only hands them to JEI. A category with a drawing JEI does itself (an arrow it takes from its helper) is not one of these yet.
 */
public class ViewCategory<V> implements IRecipeCategory<V> {

    private final RecipeType<V> type;
    private final Component title;
    private final IDrawable icon;
    private final int width, height;
    private final java.util.function.Function<V, ? extends CardView> view;

    public ViewCategory(RecipeType<V> type, Component title, IDrawable icon, int width, int height, java.util.function.Function<V, ? extends CardView> view) {
        this.view = view;
        this.type = type;
        this.title = title;
        this.icon = icon;
        this.width = width;
        this.height = height;
    }

    @Override
    public RecipeType<V> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, V card, IFocusGroup focuses) {
        for (CardSlot slot : view.apply(card).slots()) {
            IRecipeSlotBuilder b = switch (slot.role()) {
                case INPUT -> builder.addInputSlot(slot.x(), slot.y()).setStandardSlotBackground();
                case OUTPUT -> builder.addOutputSlot(slot.x(), slot.y()).setOutputSlotBackground();
                case CATALYST -> builder.addSlot(RecipeIngredientRole.CATALYST, slot.x(), slot.y()).setStandardSlotBackground();
            };
            if (!slot.items().isEmpty())
                b.addItemStacks(slot.items());
            for (var fluid : slot.fluids())
                b.addFluidStack(fluid.getFluid(), fluid.getAmount());
            if (!slot.tooltip().isEmpty())
                b.addRichTooltipCallback((view, tooltip) -> slot.tooltip().forEach(tooltip::add));
        }
    }

    @Override
    public java.util.List<Component> getTooltipStrings(V card, IRecipeSlotsView slots, double mouseX, double mouseY) {
        return view.apply(card).tooltipAt((int) mouseX, (int) mouseY);
    }

    @Override
    public void draw(V card, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        view.apply(card).draw(graphics, (int) mouseX, (int) mouseY);
    }
}

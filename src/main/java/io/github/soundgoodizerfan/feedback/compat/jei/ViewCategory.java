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

    /** A recipe's card and its slots, made once: the cards of some kinds scan every item to fill their slots. */
    private record Shown(CardView view, java.util.List<CardSlot> slots) {
    }

    private final java.util.Map<V, Shown> shown = new java.util.IdentityHashMap<>();

    private Shown shown(V card) {
        if (shown.size() > 20000)
            shown.clear();
        return shown.computeIfAbsent(card, c -> {
            CardView v = view.apply(c);
            return new Shown(v, v.slots());
        });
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

    private int measured;
    private Object measuredFor;

    /**
     * One size for the whole category: as tall as its tallest card's drawn content among the recipes JEI holds (categories are made before
     * recipes are registered, so this asks when first shown). Measured once per material table; the constructor's height stands in until
     * JEI is running and when the category has no recipe.
     */
    @Override
    public int getHeight() {
        var runtime = FeedbackJeiPlugin.runtime();
        if (runtime == null)
            return height;
        Object table = io.github.soundgoodizerfan.feedback.process.ClientMaterials.get();
        if (measuredFor != table) {
            measuredFor = table;
            int tallest = 0;
            for (V recipe : runtime.getRecipeManager().createRecipeLookup(type).includeHidden().get().toList())
                tallest = Math.max(tallest, view.apply(recipe).contentHeight());
            measured = tallest > 0 ? tallest : height;
        }
        return measured;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, V card, IFocusGroup focuses) {
        for (CardSlot slot : shown(card).slots) {
            IRecipeSlotBuilder b = switch (slot.role()) {
                case INPUT -> builder.addInputSlot(slot.x(), slot.y()).setStandardSlotBackground();
                case OUTPUT -> builder.addOutputSlot(slot.x(), slot.y()).setStandardSlotBackground();
                case CATALYST -> builder.addSlot(RecipeIngredientRole.CATALYST, slot.x(), slot.y()).setStandardSlotBackground();
            };
            if (!slot.items().isEmpty())
                b.addItemStacks(slot.items());
            for (var fluid : slot.fluids())
                b.addFluidStack(fluid.getFluid(), fluid.getAmount());
            if (slot.fluidCapacity() > 0)
                b.setFluidRenderer(slot.fluidCapacity(), false, 16, 16);
            if (!slot.tooltip().isEmpty())
                b.addRichTooltipCallback((view, tooltip) -> slot.tooltip().forEach(tooltip::add));
        }
        // After every drawn slot, so the slot order JEI hands back stays the card's.
        for (CardSlot slot : shown(card).slots)
            if (!slot.lookup().isEmpty())
                builder.addInvisibleIngredients(switch (slot.role()) {
                    case INPUT -> RecipeIngredientRole.INPUT;
                    case OUTPUT -> RecipeIngredientRole.OUTPUT;
                    case CATALYST -> RecipeIngredientRole.CATALYST;
                }).addItemStacks(slot.lookup());
    }

    @Override
    public void createRecipeExtras(mezz.jei.api.gui.widgets.IRecipeExtrasBuilder builder, V card, IFocusGroup focuses) {
        CardView v = shown(card).view;
        int[] area = v.scrollArea();
        if (area == null)
            return;
        var rect = new net.minecraft.client.gui.navigation.ScreenRectangle(area[0], area[1], area[2], area[3]);
        builder.addInputHandler(new mezz.jei.api.gui.inputs.IJeiInputHandler() {
            @Override
            public net.minecraft.client.gui.navigation.ScreenRectangle getArea() {
                return rect;
            }

            @Override
            public boolean handleMouseScrolled(double mouseX, double mouseY, double scrollDeltaX, double scrollDeltaY) {
                return v.scrolled(scrollDeltaY > 0 ? -1 : 1);
            }
        });
    }

    /** The card behind a recipe (the web wiki export reads its scroll area and scrolls it). */
    public CardView cardOf(V card) {
        return shown(card).view;
    }

    /** The extra tooltip lines of the card's slot {@code index} (JEI's slot order is the card's). */
    public java.util.List<Component> slotTooltip(V card, int index) {
        java.util.List<CardSlot> all = shown(card).slots;
        return index < all.size() ? all.get(index).tooltip() : java.util.List.of();
    }

    /** What each slot shows now (the export may force it), in slot order. */
    private static java.util.List<net.minecraft.world.item.ItemStack> displayed(IRecipeSlotsView slots) {
        var forced = io.github.soundgoodizerfan.feedback.client.card.CardDisplay.forced();
        if (forced != null)
            return forced;
        java.util.List<net.minecraft.world.item.ItemStack> displayed = new java.util.ArrayList<>();
        for (var slotView : slots.getSlotViews())
            displayed.add(slotView.getDisplayedItemStack().orElse(net.minecraft.world.item.ItemStack.EMPTY));
        return displayed;
    }

    @Override
    public java.util.List<Component> getTooltipStrings(V card, IRecipeSlotsView slots, double mouseX, double mouseY) {
        Shown s = shown(card);
        java.util.List<Component>[] lines = new java.util.List[1];
        // Text that follows a slot's stack follows the stack JEI shows, as in draw.
        io.github.soundgoodizerfan.feedback.client.card.CardDisplay.with(s.slots, displayed(slots), () -> lines[0] = s.view.tooltipAt((int) mouseX, (int) mouseY));
        return lines[0];
    }

    @Override
    public void draw(V card, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Shown s = shown(card);
        io.github.soundgoodizerfan.feedback.client.card.CardDisplay.with(s.slots, displayed(slots), () -> s.view.draw(graphics, (int) mouseX, (int) mouseY));
    }
}

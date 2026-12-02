// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.CardText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.GunOption;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A gun fitting: its slot, part and metal, and only the figures it changes. */
public class GunOptionCategory implements IRecipeCategory<GunOption> {

    static final RecipeType<GunOption> TYPE = RecipeType.create("feedback", "gun_option", GunOption.class);

    private static final int WIDTH = 168, HEIGHT = 110;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, VALUE_COLOUR = 0xFF262626;

    private final IDrawable icon;

    public GunOptionCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(FWeapons.GUN.get()));
    }

    @Override
    public RecipeType<GunOption> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("feedback.jei.gun_option");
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
    public void setRecipe(IRecipeLayoutBuilder builder, GunOption option, IFocusGroup focuses) {
        // text only: a fitting has no item of its own
    }

    @Override
    public void draw(GunOption o, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, Component.translatable(o.langKey()).getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("feedback.jei.gun_option.slot", o.slot()));
        lines.add(Component.translatable("feedback.jei.gun_option.part", o.part()));
        lines.add(Component.translatable("feedback.jei.gun_option.metal", fmt(o.metalMb())));
        lines.add(Component.translatable("feedback.jei.gun_option.reads." + o.form()));
        if (!o.trait().isEmpty()) lines.add(Component.translatable("feedback.jei.gun_option.trait", o.trait().replace('_', ' ')));
        int y = 14;
        for (Component line : lines)
            y = CardText.wrap(graphics, font, line, 1, y, WIDTH - 2, VALUE_COLOUR) + 1;
    }

    private static String pct(float f) {
        return String.format(Locale.ROOT, "%.0f%%", f * 100);
    }

    private static String fmt(float f) {
        return String.format(Locale.ROOT, "%.2f", f);
    }
}

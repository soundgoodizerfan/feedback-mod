// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.CardText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.process.ClientTable;
import io.github.soundgoodizerfan.feedback.worldgen.OreVein;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * An ore vein card: the ores a deposit holds, laid out core, cap, rim and scatter,
 * and where and how often it occurs. Output slots, so looking up an ore shows where it is found.
 */
public class OreVeinCategory implements IRecipeCategory<OreVein> {

    static final RecipeType<OreVein> TYPE = RecipeType.create("feedback", "ore_vein", OreVein.class);

    private static final int WIDTH = 168, HEIGHT = 200;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    private final IDrawable icon;

    public OreVeinCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(Items.IRON_PICKAXE));
    }

    @Override
    public RecipeType<OreVein> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("feedback.jei.ore_vein");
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

    private static ItemStack stack(ResourceLocation id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
    }

    /** Core first, then cap, rim and each scatter ore, in the order the slots are drawn. */
    private static List<ResourceLocation> ores(OreVein v) {
        List<ResourceLocation> out = new ArrayList<>();
        out.add(v.ore());
        v.layers().cap().ifPresent(z -> out.add(z.ore()));
        v.layers().rim().ifPresent(z -> out.add(z.ore()));
        v.layers().scatter().forEach(z -> out.add(z.ore()));
        return out;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, OreVein vein, IFocusGroup focuses) {
        List<ResourceLocation> ores = ores(vein);
        for (int i = 0; i < ores.size(); i++)
            builder.addOutputSlot(1 + i * 18, 14).setOutputSlotBackground().addItemStack(stack(ores.get(i)));
        List<ResourceLocation> signs = vein.indicators();
        for (int i = 0; i < signs.size(); i++)
            builder.addOutputSlot(WIDTH - 19 - (signs.size() - 1 - i) * 18, 14).setOutputSlotBackground().addItemStack(stack(signs.get(i)));
    }

    @Override
    public void draw(OreVein vein, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, stack(vein.ore()).getHoverName().getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        List<String> layers = new ArrayList<>();
        layers.add(Component.translatable("feedback.jei.ore_vein.core").getString());
        vein.layers().cap().ifPresent(z -> layers.add(Component.translatable("feedback.jei.ore_vein.cap").getString()));
        vein.layers().rim().ifPresent(z -> layers.add(Component.translatable("feedback.jei.ore_vein.rim").getString()));
        vein.layers().scatter().forEach(z -> layers.add(Component.translatable("feedback.jei.ore_vein.scatter").getString()));
        int y = 36;
        y = row(graphics, font, y, "feedback.jei.ore_vein.layers", String.join(", ", layers));
        y = row(graphics, font, y, "feedback.jei.ore_vein.depth", "Y " + vein.minY() + " .. " + vein.maxY()
                + (vein.triangle() ? " (mid)" : ""));
        y = row(graphics, font, y, "feedback.jei.ore_vein.size", vein.radius() + " x " + vein.thickness() + " blocks");
        y = row(graphics, font, y, "feedback.jei.ore_vein.density", Readout.number(vein.density() * 100f) + "%");
        y = row(graphics, font, y, "feedback.jei.ore_vein.rarity", rarity(vein));
        if (vein.province().isPresent()) {
            y = row(graphics, font, y, "feedback.jei.ore_vein.province", Component.translatable(
                    "feedback.ore_province." + vein.province().get()).getString());
        }
        if (!vein.biomeWeights().isEmpty()) {
            List<String> biomes = new ArrayList<>();
            for (OreVein.BiomeWeight bw : vein.biomeWeights())
                biomes.add(bw.biome().location().getPath() + " x" + Readout.number(bw.factor()));
            if (vein.biomeDefault() != 1f)
                biomes.add("else x" + Readout.number(vein.biomeDefault()));
            y = row(graphics, font, y, "feedback.jei.ore_vein.biomes", String.join(", ", biomes));
        }
        if (!vein.companions().isEmpty()) {
            List<String> names = new ArrayList<>();
            for (OreVein.Companion companion : vein.companions())
                ClientTable.ORE_VEINS.get().stream().filter(v -> v.id().filter(companion.vein()::equals).isPresent()).findFirst()
                        .ifPresent(v -> names.add(stack(v.ore()).getHoverName().getString()));
            y = row(graphics, font, y, "feedback.jei.ore_vein.companions", String.join(", ", names));
        }
        row(graphics, font, y, "feedback.jei.ore_vein.dimension", String.join(", ",
                vein.dimensions().stream().map(ResourceLocation::getPath).toList()));
        if (!vein.indicators().isEmpty()) {
            Component outcrop = Component.translatable("feedback.jei.ore_vein.outcrop");
            graphics.drawString(font, outcrop, WIDTH - 23 - (vein.indicators().size() - 1) * 18 - font.width(outcrop), 19, LABEL_COLOUR, false);
        }
    }

    /** A word and the share of its dimension's slots, from the weights the server synced: the share is the constant the word comes from. */
    private static String rarity(OreVein vein) {
        int total = 0;
        for (OreVein other : ClientTable.ORE_VEINS.get())
            if (!java.util.Collections.disjoint(other.dimensions(), vein.dimensions()))
                total += other.weight();
        double share = total <= 0 ? 0 : 100.0 * vein.weight() / total;
        String word = share < 1.0 ? "very_rare" : share < 2.0 ? "rare" : share < 3.5 ? "uncommon" : "common";
        return Component.translatable("feedback.jei.ore_vein.rarity." + word).getString() + " (" + Readout.number((float) share) + "%)";
    }

    /** A label and its value wrapped in the column beside it; the y the next row goes at. */
    private static int row(GuiGraphics graphics, Font font, int y, String labelKey, String value) {
        graphics.drawString(font, Component.translatable(labelKey), 1, y, LABEL_COLOUR, false);
        return CardText.wrap(graphics, font, Component.literal(value), 60, y, WIDTH - 61, VALUE_COLOUR);
    }
}

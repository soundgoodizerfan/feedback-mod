// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.process.CompoundTable;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
/**
 * What a plant gives the Brewing Stand: its family and the way it heads. Never a node, a position or a route (the table is client side and sees
 * all of it); the shape it walks is on the shape cards. One card per material that carries a {@code potion} block, found by the material's data; the slot is every item made of it.
 */
public record BrewingIngredientCard(ResourceLocation id, Material material) implements CardView {





    private static final int WIDTH = 128, HEIGHT = 58, ROW_HEIGHT = 9, ROW_Y = 37;

    public static List<BrewingIngredientCard> cards(Map<ResourceLocation, Material> materials) {
        List<BrewingIngredientCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.get(MaterialFacets.POTION).isPresent() && !m.shownStacks(id).isEmpty())
                out.add(new BrewingIngredientCard(id, m));
        });
        return out;
    }

    /** The compass point a heading in degrees (0 is east, 90 north) falls nearest, as a lang key tail. */
    public static String point(float degrees) {
        return POINTS[Math.floorMod(Math.round(degrees / 45f), 8)];
    }

    private static final String[] POINTS = {"east", "north_east", "north", "north_west", "west", "south_west", "south", "south_east"};

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** The stirring and cutting slots end the card. */
    @Override
    public int contentHeight() {
        return ROW_Y + SLOT_END;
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
        return Component.translatable("feedback.jei.brewing_ingredient");
    }

    @Override
    public List<CardSlot> slots() {
        var card = this;
        CardLayout builder = new CardLayout();

        builder.addInputSlot(WIDTH - 19, 1).setStandardSlotBackground().addItemStacks(card.material().shownStacks(card.id()));
        // Where it is stirred (the curve) and where it is cut (a longer curve).
        builder.addSlot(CardSlot.Role.CATALYST, 26, ROW_Y).setStandardSlotBackground().addItemStack(new net.minecraft.world.item.ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.BREWING_STAND.get()))
                .addTooltip(Component.translatable("feedback.jei.brewing_ingredient.stand"));
        builder.addSlot(CardSlot.Role.CATALYST, 46, ROW_Y).setStandardSlotBackground().addItemStack(new net.minecraft.world.item.ItemStack(io.github.soundgoodizerfan.feedback.registry.FModular.PREP_TABLE_ITEM.get()))
                .addTooltip(Component.translatable("feedback.jei.brewing_ingredient.prep"));
        return builder.slots();
    }

    private List<io.github.soundgoodizerfan.feedback.client.card.CardChip> chips() {
        Material.Potion plant = material.get(MaterialFacets.POTION).orElseThrow();
        List<io.github.soundgoodizerfan.feedback.client.card.CardChip> out = new ArrayList<>();
        if (plant.pull().isPresent())
            out.add(io.github.soundgoodizerfan.feedback.client.card.CardChip.icon(io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.GAUGE, 68, ROW_Y + 5,
                    List.of(Component.translatable("feedback.jei.brewing_ingredient.steadies." + (plant.pull().get().axisX() ? "x" : "y")))));
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        Material.Potion plant = material.get(MaterialFacets.POTION).orElseThrow();
        if (mouseX >= 1 && mouseX <= 21 && mouseY >= ROW_Y - 1 && mouseY <= ROW_Y + 18)
            return List.of(Component.translatable("feedback.jei.brewing_ingredient.heading", Component.translatable("feedback.jei.heading." + point(plant.heading()))));
        return io.github.soundgoodizerfan.feedback.client.card.CardChip.hover(chips(), mouseX, mouseY);
    }

    /** An arrow of {@code length} pixels from ({@code cx}, {@code cy}) along a heading in degrees (0 east, 90 north). */
    private static void arrow(GuiGraphics graphics, int cx, int cy, float degrees, int length) {
        double rad = Math.toRadians(degrees), dx = Math.cos(rad), dy = -Math.sin(rad);
        for (int i = 0; i <= length; i++)
            graphics.fill(cx + (int) Math.round(dx * i), cy + (int) Math.round(dy * i), cx + (int) Math.round(dx * i) + 1, cy + (int) Math.round(dy * i) + 1, 0xFF262626);
        for (double wing : new double[] {2.5, -2.5})
            for (int i = 1; i <= 3; i++) {
                double a = rad + Math.PI - wing * 0.25 * 1;
                graphics.fill(cx + (int) Math.round(dx * length + Math.cos(a) * i), cy + (int) Math.round(dy * length - Math.sin(a) * i),
                        cx + (int) Math.round(dx * length + Math.cos(a) * i) + 1, cy + (int) Math.round(dy * length - Math.sin(a) * i) + 1, 0xFF262626);
            }
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var card = this;

        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("material." + card.id().getNamespace() + "." + card.id().getPath())
                .getString().toUpperCase(Locale.ROOT), 1, 1, 0xFF3F3F3F, false);
        graphics.fill(1, 20, WIDTH - 1, 21, 0x40000000);
        Material.Potion plant = card.material().get(MaterialFacets.POTION).orElseThrow();
        int y = 25;
        graphics.drawString(font, Component.translatable("feedback.jei.brewing_ingredient.family"), 1, y, 0xFF7A7A7A, false);
        Component family = Component.translatable("compound.feedback." + plant.family());
        graphics.drawString(font, family, WIDTH - 1 - font.width(family), y, 0xFF262626, false);
        int dot = CompoundTable.get().find(plant.family()).flatMap(c -> c.color()).orElse(-1);
        if (dot >= 0)
            graphics.fill(WIDTH - 1 - font.width(family) - 8, y + 1, WIDTH - 1 - font.width(family) - 2, y + 7, 0xFF000000 | dot);
        // The heading as an arrow, and the chips and the slots that stir and cut.
        arrow(graphics, 11, ROW_Y + 9, plant.heading(), 8);
        io.github.soundgoodizerfan.feedback.client.card.CardChip.drawAll(graphics, chips());
    }
}

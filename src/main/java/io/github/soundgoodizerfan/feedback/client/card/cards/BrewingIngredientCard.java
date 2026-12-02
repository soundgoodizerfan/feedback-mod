// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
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





    private static final int WIDTH = 168, HEIGHT = 110, ROW_HEIGHT = 9;

    public static List<BrewingIngredientCard> cards(Map<ResourceLocation, Material> materials) {
        List<BrewingIngredientCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.potion().isPresent() && !m.shownStacks(id).isEmpty())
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
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var card = this;

        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("material." + card.id().getNamespace() + "." + card.id().getPath())
                .getString().toUpperCase(Locale.ROOT), 1, 1, 0xFF3F3F3F, false);
        graphics.fill(1, 22, WIDTH - 1, 23, 0x40000000);
        Material.Potion plant = card.material().potion().orElseThrow();
        int y = 28;
        graphics.drawString(font, Component.translatable("feedback.jei.brewing_ingredient.family"), 1, y, 0xFF7A7A7A, false);
        Component family = Component.translatable("compound.feedback." + plant.family());
        graphics.drawString(font, family, WIDTH - 1 - font.width(family), y, 0xFF262626, false);
        int dot = CompoundTable.get().find(plant.family()).flatMap(c -> c.color()).orElse(-1);
        if (dot >= 0)
            graphics.fill(WIDTH - 1 - font.width(family) - 8, y + 1, WIDTH - 1 - font.width(family) - 2, y + 7, 0xFF000000 | dot);
        y += ROW_HEIGHT;
        graphics.drawString(font, Component.translatable("feedback.jei.brewing_ingredient.heading", Component.translatable("feedback.jei.heading." + point(plant.heading()))), 1, y, 0xFF262626, false);
        y += ROW_HEIGHT;
        if (plant.pull().isPresent()) {
            graphics.drawString(font, Component.translatable("feedback.jei.brewing_ingredient.steadies." + (plant.pull().get().axisX() ? "x" : "y")), 1, y, 0xFF262626, false);
            y += ROW_HEIGHT;
        }
        y += 4;
        for (FormattedCharSequence line : font.split(Component.translatable("feedback.jei.brewing_ingredient.note"), WIDTH - 2)) {
            graphics.drawString(font, line, 1, y, 0xFF3F3F3F, false);
            y += ROW_HEIGHT;
        }
    }
}

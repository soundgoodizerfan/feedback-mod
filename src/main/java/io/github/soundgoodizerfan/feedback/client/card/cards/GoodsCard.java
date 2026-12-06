// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.village.Good;
import io.github.soundgoodizerfan.feedback.village.VillageEconomy;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
/** A villager's shop line: what it sells, for how many emeralds, from which trade level and standing. */
public record GoodsCard(Good good) implements CardView {


    private static final int WIDTH = 168, HEIGHT = 96;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    private static Component seller(Good good) {
        if (good.profession().equals(VillageEconomy.WANDERER))
            return Component.translatable("entity.minecraft.wandering_trader");
        return Component.translatable("entity." + good.profession().getNamespace() + ".villager." + good.profession().getPath());
    }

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
        return Component.translatable("feedback.jei.goods");
    }

    @Override
    public List<CardSlot> slots() {

        CardLayout builder = new CardLayout();

        builder.addSlot(CardSlot.Role.INPUT, 1, 22).setStandardSlotBackground().addItemStack(new ItemStack(Items.EMERALD, good.price()));
        builder.addOutputSlot(143, 22).setOutputSlotBackground().addItemStack(good.enchantedBook() ? new ItemStack(Items.ENCHANTED_BOOK) : good.stack());
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {

        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, seller(good).getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        io.github.soundgoodizerfan.feedback.client.card.CardChip.drawAll(graphics, chips());
        if (good.enchantedBook())
            CardText.wrap(graphics, font, Component.translatable("feedback.jei.goods.book"), 24, 60, 115, LABEL_COLOUR);
    }

    /** Level as star chip, stock a day as a clock chip, standing needed as a lock chip, the blueprint as a blueprint chip. */
    private List<io.github.soundgoodizerfan.feedback.client.card.CardChip> chips() {
        List<io.github.soundgoodizerfan.feedback.client.card.CardChip> out = new java.util.ArrayList<>();
        out.add(io.github.soundgoodizerfan.feedback.client.card.CardChip.prefix(io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.STAR, 30, 14,
                String.valueOf(good.level()), "", List.of(Component.translatable("feedback.jei.goods.level", good.level())), List.of()));
        out.add(io.github.soundgoodizerfan.feedback.client.card.CardChip.prefix(io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.CLOCK, 30, 26,
                String.valueOf(good.stock()), "a day", List.of(Component.translatable("feedback.jei.goods.stock", good.stock())), List.of()));
        if (good.standing() > 0)
            out.add(io.github.soundgoodizerfan.feedback.client.card.CardChip.prefix(io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.LOCK, 30, 38,
                    String.valueOf(good.standing()), "", List.of(Component.translatable("feedback.jei.goods.standing", good.standing())), List.of()));
        good.blueprint().ifPresent(b -> out.add(io.github.soundgoodizerfan.feedback.client.card.CardChip.prefix(
                io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.BLUEPRINT, 30, 50,
                b.getPath().replace('_', ' '), "", List.of(Component.translatable("feedback.jei.goods.blueprint", b.getPath().replace('_', ' '))), List.of())));
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return io.github.soundgoodizerfan.feedback.client.card.CardChip.hover(chips(), mouseX, mouseY);
    }
}

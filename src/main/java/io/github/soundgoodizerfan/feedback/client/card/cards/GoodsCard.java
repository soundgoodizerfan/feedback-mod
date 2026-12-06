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


    private static final int WIDTH = 168, HEIGHT = 56;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;

    private static Component seller(Good good) {
        if (good.profession().equals(VillageEconomy.WANDERER))
            return Component.translatable("entity.minecraft.wandering_trader");
        return Component.translatable("entity." + good.profession().getNamespace() + ".villager." + good.profession().getPath());
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    @Override
    public int contentHeight() {
        return Math.max(22 + SLOT_END, io.github.soundgoodizerfan.feedback.client.card.CardChip.bottom(chips()));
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
        return Component.translatable("feedback.jei.villager_trade");
    }

    @Override
    public List<CardSlot> slots() {

        CardLayout builder = new CardLayout();

        builder.addSlot(CardSlot.Role.INPUT, 1, 22).setStandardSlotBackground().addItemStack(new ItemStack(Items.EMERALD, good.price()));
        var out = builder.addOutputSlot(WIDTH - 19, 22).setStandardSlotBackground().addItemStack(good.enchantedBook() ? new ItemStack(Items.ENCHANTED_BOOK) : good.stack());
        if (good.enchantedBook())
            out.addTooltip(Component.translatable("feedback.jei.goods.book"));
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {

        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, seller(good).getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        CardText.arrow(graphics, 20, 31, 10);
        io.github.soundgoodizerfan.feedback.client.card.CardChip.drawAll(graphics, chips());
    }

    /** Level as star chip, stock a day as a clock chip, standing needed as a lock chip, the blueprint as a blueprint chip. */
    private List<io.github.soundgoodizerfan.feedback.client.card.CardChip> chips() {
        var flow = new io.github.soundgoodizerfan.feedback.client.card.CardFlow(32, 14, WIDTH - 20).rows(4);
        flow.add(io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.STAR,String.valueOf(good.level()), "",
                Component.translatable("feedback.jei.goods.level", good.level()), null);
        flow.add(io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.CLOCK, String.valueOf(good.stock()), "a day",
                Component.translatable("feedback.jei.goods.stock", good.stock()), null);
        if (good.standing() > 0)
            flow.add(io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.LOCK, String.valueOf(good.standing()), "",
                    Component.translatable("feedback.jei.goods.standing", good.standing()), null);
        good.blueprint().ifPresent(b -> flow.add(io.github.soundgoodizerfan.feedback.client.card.CardChip.Glyph.BLUEPRINT, b.getPath().replace('_', ' '), "",
                Component.translatable("feedback.jei.goods.blueprint", b.getPath().replace('_', ' ')), null));
        return flow.chips();
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return io.github.soundgoodizerfan.feedback.client.card.CardChip.hover(chips(), mouseX, mouseY);
    }
}

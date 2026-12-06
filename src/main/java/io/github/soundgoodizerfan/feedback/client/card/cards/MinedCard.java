// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
/**
 * What breaking an ore block gives: the ore block (and its deepslate twin) in, the material's lump or raw piece out. Read off the material's
 * forms, so a pack's ore appears with no data of its own; the loot table stays server-side. It is how galena and pyrite are obtained.
 */
public record MinedCard(List<Item> ores, Item drop) implements CardView {





    private static final int WIDTH = 168, HEIGHT = 36;

    /** One card per material that has an ore block and a lump or raw form. */
    public static List<MinedCard> cards(Map<ResourceLocation, Material> materials) {
        List<MinedCard> out = new ArrayList<>();
        materials.forEach((id, m) -> {
            var drop = m.item(id, "lump").or(() -> m.item(id, "raw"));
            var ore = m.item(id, "ore");
            if (drop.isEmpty() || ore.isEmpty())
                return;
            List<Item> ores = new ArrayList<>(List.of(ore.get()));
            m.item(id, "deepslate_ore").filter(d -> d != ore.get()).ifPresent(ores::add);
            out.add(new MinedCard(ores, drop.get()));
        });
        return out;
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    @Override
    public int contentHeight() {
        return 14 + SLOT_END;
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
        return Component.translatable("feedback.jei.mined");
    }

    @Override
    public List<CardSlot> slots() {
        var card = this;
        CardLayout builder = new CardLayout();

        builder.addSlot(CardSlot.Role.INPUT, 1, 14).setStandardSlotBackground()
                .addItemStacks(card.ores().stream().map(ItemStack::new).toList());
        builder.addSlot(CardSlot.Role.CATALYST, 28, 14).setStandardSlotBackground()
                .addItemStacks(io.github.soundgoodizerfan.feedback.client.card.CardTools.toolStacks(net.neoforged.neoforge.common.ItemAbilities.PICKAXE_DIG));
        builder.addSlot(CardSlot.Role.OUTPUT, 60, 14).setOutputSlotBackground().addItemStack(new ItemStack(card.drop()));
        // A pick enchanted with silk touch lifts the block itself: the book leads to the ore block.
        builder.addSlot(CardSlot.Role.CATALYST, 100, 14).setStandardSlotBackground().addItemStack(silkBook());
        builder.addOutputSlot(130, 14).setOutputSlotBackground().addItemStack(new ItemStack(card.ores().get(0)));
        return builder.slots();
    }

    /** An enchanted book of silk touch, or a plain book when the client has no world to look the enchantment up in. */
    private static ItemStack silkBook() {
        var level = Minecraft.getInstance().level;
        if (level == null)
            return new ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK);
        ItemStack book = new ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK);
        level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getHolder(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH).ifPresent(h -> {
                    var stored = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
                    stored.set(h, 1);
                    book.set(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
                });
        return book;
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var card = this;

        var font = Minecraft.getInstance().font;
        graphics.drawString(font, new ItemStack(card.ores().get(0)).getHoverName().getString().toUpperCase(java.util.Locale.ROOT), 1, 1, 0xFF3F3F3F, false);
        // arrows: ore to drop through the pick; silk touch to the block itself
        graphics.fill(46, 20, 58, 22, 0xFF8B8B8B);
        graphics.fill(118, 20, 128, 22, 0xFF8B8B8B);
    }
}

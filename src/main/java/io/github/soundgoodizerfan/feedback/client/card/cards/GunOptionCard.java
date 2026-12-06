// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardFlow;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.weapon.GunOption;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A gun fitting: metal in a slot, the option's part out, and the gun part it fits as a slot. What the option reads sits on the option slot's
 * hover; the figures it sets and its trait are chips, the metal amount a chip with its unit.
 */
public record GunOptionCard(GunOption option) implements CardView {

    private static final int WIDTH = 168, HEIGHT = 70, ROW_Y = 14, CHIPS_Y = 38, PARAMS_X = 62;
    private static final int TITLE_COLOUR = 0xFF3F3F3F;

    @Override
    public int contentHeight() {
        return Math.max(ROW_Y + SLOT_END, CardChip.bottom(chips()));
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    private static ItemStack part(String id) {
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("feedback", id);
        return BuiltInRegistries.ITEM.containsKey(rl) ? new ItemStack(BuiltInRegistries.ITEM.get(rl)) : ItemStack.EMPTY;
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
        return Component.translatable("feedback.jei.gun_option");
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        // The metal: any metal's ingot, so a lookup of an ingot finds the fittings it makes.
        List<ItemStack> metals = new ArrayList<>();
        ClientMaterials.get().forEach((id, m) -> m.stack(id, "ingot").ifPresent(metals::add));
        if (!metals.isEmpty())
            builder.addInputSlot(1, ROW_Y).setStandardSlotBackground().addItemStacks(metals);
        ItemStack made = part(option.form());
        if (!made.isEmpty())
            builder.addOutputSlot(52, ROW_Y).setOutputSlotBackground().addItemStack(made)
                    .addTooltip(Component.translatable("feedback.jei.gun_option.reads." + option.form()));
        ItemStack fits = part(option.part());
        if (fits.isEmpty())
            fits = part("gun_" + option.part());
        if (!fits.isEmpty())
            builder.addSlot(CardSlot.Role.CATALYST, 103, ROW_Y).setStandardSlotBackground().addItemStack(fits)
                    .addTooltip(Component.translatable("feedback.jei.gun_option.slot", option.slot()));
        return builder.slots();
    }

    private List<CardChip> chips() {
        CardFlow flow = new CardFlow(1, CHIPS_Y, WIDTH);
        flow.add(CardChip.Glyph.DROP, Readout.number(option.metalMb()), "mB", Component.translatable("feedback.jei.gun_option.metal", Readout.number(option.metalMb())), "feedback.jei.unit.mb");
        flow.add(CardChip.Glyph.TABLE, option.slot(), "", Component.translatable("feedback.jei.gun_option.slot", option.slot()), null);
        if (!option.trait().isEmpty())
            flow.add(CardChip.Glyph.STAR, option.trait().replace('_', ' '), "", Component.translatable("feedback.jei.gun_option.trait", option.trait().replace('_', ' ')), null);
        // The figures it sets: three at most on the card, the rest folded into one chip whose hover lists them all.
        CardFlow figures = new CardFlow(PARAMS_X, CHIPS_Y, WIDTH);
        List<Map.Entry<String, Float>> params = new ArrayList<>(option.params().entrySet());
        Component reads = Component.translatable("feedback.jei.gun_option.reads." + option.form());
        int shown = params.size() > 3 ? 2 : params.size();
        for (int i = 0; i < shown; i++)
            figures.add(CardChip.Glyph.GAUGE, params.get(i).getKey().replace('_', ' ') + " " + Readout.number(params.get(i).getValue()), "", reads, null);
        if (params.size() > shown) {
            List<Component> all = new ArrayList<>(List.of(reads));
            params.forEach(e -> all.add(Component.literal(e.getKey().replace('_', ' ') + " " + Readout.number(e.getValue()))));
            figures.add(CardChip.Glyph.GAUGE, "+" + (params.size() - shown), "", all, null);
        }
        List<CardChip> out = new ArrayList<>(flow.chips());
        out.addAll(figures.chips());
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return CardChip.hover(chips(), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var font = Minecraft.getInstance().font;
        CardText.title(graphics, font, Component.translatable(option.langKey()).getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        CardText.arrow(graphics, 22, ROW_Y + 8, 26);
        CardText.arrow(graphics, 73, ROW_Y + 8, 26);
        CardChip.drawAll(graphics, chips());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.GunOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
/** A gun fitting: its slot, part and metal, and only the figures it changes. */
public record GunOptionCard(GunOption option) implements CardView {


    private static final int WIDTH = 168, HEIGHT = 110;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, VALUE_COLOUR = 0xFF262626;

    private static String pct(float f) {
        return String.format(Locale.ROOT, "%.0f%%", f * 100);
    }

    private static String fmt(float f) {
        return String.format(Locale.ROOT, "%.2f", f);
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
        return Component.translatable("feedback.jei.gun_option");
    }

    @Override
    public List<CardSlot> slots() {

        CardLayout builder = new CardLayout();

        // text only: a fitting has no item of its own
        return builder.slots();
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        var o = option;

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
}

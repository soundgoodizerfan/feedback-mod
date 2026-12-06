// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.process.Operation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * The card {@link io.github.soundgoodizerfan.feedback.client.card.cards.DeformationCard} and
 * {@link io.github.soundgoodizerfan.feedback.client.card.cards.RemovalCard} share: the input, the operation as an item slot cycling every
 * tool or machine that does it (shown like a mould), the output, and chips for the work needed and the hardness the tool must beat.
 * The two records differ only in what their hardness means, so the caller names that chip's hover.
 */
public final class WorkCard {

    public static final int WIDTH = 150;
    public static final int HEIGHT = 62;

    private static final int TITLE_COLOUR = 0xFF3F3F3F;
    private static final int RULE_COLOUR = 0x40000000;
    private static final int OP_X = 40, OUT_X = 100, SLOT_Y = 16, BYPRODUCT_Y = 36, CHIP_Y = 42;

    private WorkCard() {
    }

    /** The input, the operation's tools and the output; {@code byproduct} (swarf, slag) sits under the output when there is one. */
    public static void slots(CardLayout builder, Ingredient input, Operation operation, ItemStack result) {
        builder.addInputSlot(1, SLOT_Y).setStandardSlotBackground().addIngredients(input);
        builder.addSlot(CardSlot.Role.CATALYST, OP_X, SLOT_Y).setStandardSlotBackground().addItemStacks(CardTools.operationStacks(operation))
                .addTooltip(Component.translatable(operation.translationKey()).withStyle(net.minecraft.ChatFormatting.GOLD));
        builder.addOutputSlot(OUT_X, SLOT_Y).setOutputSlotBackground().addItemStack(result);
    }

    /** The place of a second output (swarf, slag). */
    public static int byproductX() {
        return OUT_X;
    }

    public static int byproductY() {
        return BYPRODUCT_Y;
    }

    /** The chips of a card: work, the hardness to beat, and a working window when there is one ({@code window} is null for none). */
    public static List<CardChip> chips(int work, St hardness, String hardnessHover, String window) {
        List<CardChip> out = new ArrayList<>();
        out.add(CardChip.prefix(CardChip.Glyph.HAMMER, 1, CHIP_Y, String.valueOf(work), "Wu",
                List.of(Component.translatable("feedback.jei.work.chip")), List.of(Component.translatable("feedback.jei.unit.wu"))));
        out.add(CardChip.prefix(CardChip.Glyph.WEIGHT, 56, CHIP_Y, Readout.number(hardness.value()), "St",
                List.of(Component.translatable(hardnessHover)), List.of(Component.translatable("feedback.jei.unit.st"))));
        if (window != null)
            out.add(CardChip.prefix(CardChip.Glyph.THERMOMETER, 1, CHIP_Y + 12, window, "Tu",
                    List.of(Component.translatable("feedback.jei.worked_at")), CardAnchors.unitTu()));
        return out;
    }

    public static void draw(GuiGraphics graphics, ItemStack result, List<CardChip> chips) {
        CardText.title(graphics, Minecraft.getInstance().font, result.getHoverName().getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        graphics.fill(1, 11, WIDTH - 1, 12, RULE_COLOUR);
        // arrows: input to the tool to the output
        arrow(graphics, 20, SLOT_Y + 4);
        arrow(graphics, 62, SLOT_Y + 4);
        CardChip.drawAll(graphics, chips);
    }

    private static void arrow(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y + 3, x + 11, y + 5, 0xFF8B8B8B);
        for (int i = 0; i < 4; i++)
            graphics.fill(x + 11 + i, y + i, x + 12 + i, y + 8 - i, 0xFF8B8B8B);
    }
}

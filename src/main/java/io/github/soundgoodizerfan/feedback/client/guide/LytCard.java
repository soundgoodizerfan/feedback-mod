// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import guideme.document.LytRect;
import guideme.document.block.LytBlock;
import guideme.document.interaction.GuideTooltip;
import guideme.document.interaction.InteractiveElement;
import guideme.document.interaction.ItemTooltip;
import guideme.document.interaction.TextTooltip;
import guideme.layout.LayoutContext;
import guideme.render.RenderContext;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * A {@link CardView} as a block of a guide page: the card's own drawing on the pale panel the cards are written for, then its slots
 * (a stack cycling every two seconds when a slot holds several), with a tooltip when the pointer is over one. The same card JEI shows.
 */
public class LytCard extends LytBlock implements InteractiveElement {

    private static final int HEAD = 12, SLOT = 18, CYCLE_MS = 2000;
    private static final int PANEL = 0xFFC6C6C6, FRAME_DARK = 0xFF373737, FRAME_LIGHT = 0xFFFFFFFF, SLOT_FILL = 0xFF8B8B8B;

    private final CardView view;
    /** The slots, read once when the card is first drawn: some cards scan every item to fill them. */
    private List<CardSlot> slots;

    public LytCard(CardView view) {
        this.view = view;
    }

    @Override
    protected LytRect computeLayout(LayoutContext context, int x, int y, int availableWidth) {
        return new LytRect(x, y, view.width() + 2, view.height() + HEAD + 2);
    }

    @Override
    protected void onLayoutMoved(int deltaX, int deltaY) {
    }

    @Override
    public void renderBatch(RenderContext context, net.minecraft.client.renderer.MultiBufferSource buffers) {
    }

    private List<CardSlot> slots() {
        if (slots == null)
            slots = view.slots();
        return slots;
    }

    private int originX() {
        return bounds.x() + 1;
    }

    private int originY() {
        return bounds.y() + HEAD + 1;
    }

    @Override
    public void render(RenderContext context) {
        var graphics = context.guiGraphics();
        var font = net.minecraft.client.Minecraft.getInstance().font;
        graphics.drawString(font, view.heading(), bounds.x(), bounds.y() + 2, context.isDarkMode() ? 0xFFDDDDDD : 0xFF3F3F3F, false);
        graphics.fill(bounds.x(), bounds.y() + HEAD, bounds.right(), bounds.bottom(), PANEL);
        graphics.pose().pushPose();
        graphics.pose().translate(originX(), originY(), 0);
        io.github.soundgoodizerfan.feedback.client.card.CardDisplay.with(slots(), null, () -> view.draw(graphics, 0, 0));
        graphics.pose().popPose();
        for (CardSlot slot : slots()) {
            int sx = originX() + slot.x() - 1, sy = originY() + slot.y() - 1;
            graphics.fill(sx, sy, sx + SLOT, sy + SLOT, FRAME_DARK);
            graphics.fill(sx + 1, sy + 1, sx + SLOT, sy + SLOT, FRAME_LIGHT);
            graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, SLOT_FILL);
            ItemStack stack = shownStack(slot);
            if (!stack.isEmpty())
                context.renderItem(stack, sx + 1, sy + 1, 16, 16);
            else {
                FluidStack fluid = shownFluid(slot);
                if (!fluid.isEmpty())
                    context.renderFluid(fluid, sx + 1, sy + 1, 0, 16, 16);
            }
        }
    }

    private static int cycle(int size) {
        return size <= 1 ? 0 : (int) (System.currentTimeMillis() / CYCLE_MS % size);
    }

    private static ItemStack shownStack(CardSlot slot) {
        return slot.items().isEmpty() ? ItemStack.EMPTY : slot.items().get(cycle(slot.items().size()));
    }

    private static FluidStack shownFluid(CardSlot slot) {
        return slot.fluids().isEmpty() || !slot.items().isEmpty() ? FluidStack.EMPTY : slot.fluids().get(cycle(slot.fluids().size()));
    }

    @Override
    public Optional<GuideTooltip> getTooltip(float x, float y) {
        int mx = (int) x - originX(), my = (int) y - originY();
        for (CardSlot slot : slots()) {
            if (mx < slot.x() - 1 || my < slot.y() - 1 || mx >= slot.x() - 1 + SLOT || my >= slot.y() - 1 + SLOT)
                continue;
            ItemStack stack = shownStack(slot);
            List<Component> extra = new ArrayList<>(slot.tooltip());
            if (!stack.isEmpty() && extra.isEmpty())
                return Optional.of(new ItemTooltip(stack));
            List<Component> lines = new ArrayList<>();
            if (!stack.isEmpty())
                lines.add(stack.getHoverName());
            else {
                FluidStack fluid = shownFluid(slot);
                if (!fluid.isEmpty())
                    lines.add(fluid.getHoverName());
            }
            lines.addAll(extra);
            return lines.isEmpty() ? Optional.empty() : Optional.of(new TextTooltip(lines));
        }
        var lines = view.tooltipAt(mx, my);
        return lines.isEmpty() ? Optional.empty() : Optional.of(new TextTooltip(lines));
    }
}

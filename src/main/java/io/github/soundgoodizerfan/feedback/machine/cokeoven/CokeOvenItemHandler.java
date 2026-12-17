// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.cokeoven;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What a hopper or belt sees at the oven's hatch: the charge slots, whole stacks. Like the crucible's handler it reports no completion: an
 * extractor takes what is in a slot, finished or not, so a hopper under the hatch is a second machine racing the first. A stack of the
 * same item may be topped up while its slot's hold has not begun; once it has, more of it goes to another slot, so a piece added late
 * never rides the progress of the batch already cooking.
 */
public class CokeOvenItemHandler implements IItemHandler {

    private final CokeOvenPortBlockEntity port;

    /** The port is held, not the oven: a pipe or belt that caches this handler keeps it across the box forming and breaking. */
    public CokeOvenItemHandler(CokeOvenPortBlockEntity port) {
        this.port = port;
    }

    @Override
    public int getSlots() {
        return port.oven().map(o -> o.getContents().size()).orElse(0);
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return port.oven().map(o -> slot < o.getContents().size() ? o.getItem(slot) : ItemStack.EMPTY).orElse(ItemStack.EMPTY);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        var found = port.oven();
        if (stack.isEmpty() || found.isEmpty() || slot >= found.get().getContents().size())
            return stack;
        var oven = found.get();
        ItemStack held = oven.getItem(slot);
        if (!held.isEmpty() && (!ItemStack.isSameItemSameComponents(held, stack) || oven.slotStarted(slot)))
            return stack;
        int room = stack.getMaxStackSize() - held.getCount();
        int moved = Math.min(room, stack.getCount());
        if (moved <= 0)
            return stack;
        if (!simulate)
            oven.addTo(slot, stack.copyWithCount(moved));
        return moved >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        var found = port.oven();
        if (found.isEmpty() || slot >= found.get().getContents().size())
            return ItemStack.EMPTY;
        var oven = found.get();
        ItemStack held = oven.getItem(slot);
        if (amount <= 0 || held.isEmpty())
            return ItemStack.EMPTY;
        if (simulate)
            return held.copyWithCount(Math.min(amount, held.getCount()));
        return oven.takeFrom(slot, amount);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }
}

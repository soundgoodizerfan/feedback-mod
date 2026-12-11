// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.upgrade;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.world.item.ItemStack;

/**
 * A rack of Function Cards fitted to a controller (Feedtape spec §12): the functions on its cards are callable by name from the
 * program on this controller and on every controller linked to it, and with one fitted a program may declare
 * {@code global function}s and its variables may be read and written by linked controllers. Holds up to
 * {@code ControlTuning.LIBRARY_RACK_CARDS} cards, which drop beside it when it comes off; the holder persists them.
 */
public class LibraryRackFitting implements UpgradeFitting {

    private final List<ItemStack> cards = new ArrayList<>();

    public List<ItemStack> cards() {
        return cards;
    }

    public boolean full() {
        return cards.size() >= ControlTuning.LIBRARY_RACK_CARDS;
    }

    @Override
    public List<ItemStack> heldItems() {
        return List.copyOf(cards);
    }

    @Override
    public ItemStack getPickItem() {
        return new ItemStack(FItems.LIBRARY_RACK.get());
    }
}

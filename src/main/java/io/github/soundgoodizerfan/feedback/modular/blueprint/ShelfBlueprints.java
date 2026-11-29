// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.blueprint;

import io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseShelfBlockEntity;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;

/**
 * The blueprints on the treatise shelves touching a table, as one menu sees them: a mirror of up to {@link #MAX} of them (inactive slots, so
 * the ordinary slot sync carries them to the client) and the one the maker has picked, which a table uses when its own blueprint slot is
 * empty. A pick is the mirror's index plus one, 0 for none.
 */
public final class ShelfBlueprints {

    public static final int MAX = 18;

    private final Container mirror = new SimpleContainer(MAX);
    private final DataSlot pick = DataSlot.standalone();

    /** Whether {@code stack} is a blueprint sheet or a book of them. */
    public static boolean isBlueprint(ItemStack stack) {
        return stack.getItem() instanceof ModularBlueprintItem || stack.getItem() instanceof BlueprintBookItem;
    }

    /** Mirror slot {@code i}: never drawn, never taken from or put in; it exists to be synced. Add them last, after every real slot. */
    public Slot slot(int i) {
        return new Slot(mirror, i, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }

            @Override
            public boolean isActive() {
                return false;
            }
        };
    }

    public void register(java.util.function.Consumer<Slot> addSlot, java.util.function.Consumer<DataSlot> addData) {
        for (int i = 0; i < MAX; i++)
            addSlot.accept(slot(i));
        addData.accept(pick);
    }

    /** Server side: re-reads the shelves touching the table. The mirror changes only where a stack differs. */
    public void refresh(ContainerLevelAccess access) {
        ItemStack[] found = new ItemStack[MAX];
        java.util.Arrays.fill(found, ItemStack.EMPTY);
        access.execute((level, pos) -> {
            int n = 0;
            for (Direction d : Direction.values())
                if (level.getBlockEntity(pos.relative(d)) instanceof TreatiseShelfBlockEntity shelf)
                    for (int i = 0; i < shelf.getContainerSize() && n < MAX; i++)
                        if (isBlueprint(shelf.getItem(i)))
                            found[n++] = shelf.getItem(i);
        });
        for (int i = 0; i < MAX; i++)
            if (!ItemStack.matches(mirror.getItem(i), found[i]))
                mirror.setItem(i, found[i].copy());
        if (pick.get() > 0 && mirror.getItem(pick.get() - 1).isEmpty())
            pick.set(0);
    }

    /** Server side: pick listed blueprint {@code i}, or let it go when it is already the pick. */
    public void choose(int i) {
        if (i < 0 || i >= MAX || mirror.getItem(i).isEmpty())
            return;
        pick.set(pick.get() == i + 1 ? 0 : i + 1);
    }

    public ItemStack get(int i) {
        return mirror.getItem(i);
    }

    /** The index picked, or -1. */
    public int picked() {
        return pick.get() - 1;
    }

    /** {@code own} when something is in the table's slot, else the picked shelf blueprint (or empty). */
    public ItemStack resolve(ItemStack own) {
        return !own.isEmpty() || pick.get() <= 0 ? own : mirror.getItem(pick.get() - 1);
    }

    /** The menu button id for picking listed blueprint {@code i}. */
    public static final int BTN_PICK = 400;
}

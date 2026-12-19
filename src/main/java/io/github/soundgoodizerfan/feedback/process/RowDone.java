// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A seam for another mod that used to hear its furnace finish a recipe: told when a vessel completes a thermal row, with the first input it ate. */
public interface RowDone {

    List<RowDone> LISTENERS = new CopyOnWriteArrayList<>();

    void done(Level level, BlockPos vessel, ItemStack first, ThermalProcess row);

    static void fire(Level level, BlockPos vessel, ItemStack first, ThermalProcess row) {
        for (RowDone l : LISTENERS)
            l.done(level, vessel, first, row);
    }
}

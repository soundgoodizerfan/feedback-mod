// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.List;

/**
 * Asks whether a player may break blocks that something other than the tool in their hand breaks (a thrown body, a cast). The break event always means the held
 * tool to whoever listens, so the main hand is empty while it is posted: an axe held meanwhile fells no tree and takes no wear.
 */
public final class HandlessBreak {

    private HandlessBreak() {
    }

    /** Whether {@code p} may break every one of {@code blocks}; nothing is broken here. */
    public static boolean allowed(ServerLevel level, ServerPlayer p, List<BlockPos> blocks) {
        var items = p.getInventory().items;
        int slot = p.getInventory().selected;
        ItemStack held = items.set(slot, ItemStack.EMPTY);
        try {
            for (BlockPos at : blocks)
                if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, at, level.getBlockState(at), p)).isCanceled())
                    return false;
            return true;
        } finally {
            ItemStack given = items.set(slot, held);
            if (!given.isEmpty() && !p.getInventory().add(given)) // a listener handed something over meanwhile
                p.drop(given, false);
        }
    }
}

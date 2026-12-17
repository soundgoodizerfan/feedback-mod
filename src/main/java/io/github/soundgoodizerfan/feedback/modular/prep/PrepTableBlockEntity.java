// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Prep Table's contents: the part benches', with a knife where the hammer is, and the counter's board after them: {@link #BOARD_SLOTS}
 * cells, each holding a stack of food that is cut, kneaded and ages on its own ({@link PrepCounter}). Like every bench slot the board is kept
 * when the screen closes.
 */
public class PrepTableBlockEntity extends PartBenchBlockEntity {

    /** The counter's cells, and where they start in the container (right after the bench's own slots). */
    public static final int BOARD_SLOTS = 6, BOARD = PartBenchBlockEntity.SIZE, COUNTER_SIZE = BOARD + BOARD_SLOTS;

    public PrepTableBlockEntity(BlockPos pos, BlockState state) {
        super(FModular.PREP_TABLE_ENTITY.get(), pos, state, COUNTER_SIZE);
    }

    /**
     * A hopper may not push food into a board cell: food gets onto the board through the menu, which keeps one stack per cell and
     * refuses what is not food. The bench's other slots keep what they always did (any slot takes anything from a hopper).
     */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < BOARD;
    }

    /** Nor may a hopper pull a piece off the board from under a game that is being played on it. */
    @Override
    public boolean canTakeItem(Container target, int slot, ItemStack stack) {
        return slot < BOARD;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.feedback.prep_table");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PrepTableMenu(id, inventory, this);
    }
}

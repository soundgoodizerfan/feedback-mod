// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.crucible;

import java.util.List;

import io.github.soundgoodizerfan.feedback.process.MoltenVessel;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A melt vessel with charge slots a {@link CrucibleMenu} can show: the crucible, and a smeltery's controller. Every change to a slot goes
 * through it so the vessel syncs and stamps the heat a piece has soaked.
 */
public interface ChargeVessel extends MoltenVessel {

    List<ItemStack> getContents();

    /** What the piece in a slot is doing, for the readouts. */
    io.github.soundgoodizerfan.feedback.machine.vessel.ProcessState slotState(int slot);

    ItemStack getItem(int slot);

    /** Takes up to {@code count} from a slot, at the vessel's heat. */
    ItemStack takeFrom(int slot, int count);

    /** Puts a stack into a slot by hand. */
    void putItem(int slot, ItemStack stack);

    /** Puts one item of the stack in a free slot; false when none is free. */
    boolean insert(ItemStack stack);

    /** Takes a whole slot out, at the vessel's heat. */
    ItemStack removeItem(int slot);

    void sync();

    /** Whether the vessel is shut and takes nothing by hand or hopper (a crucible under a shut lid). */
    default boolean isClosed() {
        return false;
    }

    /** The settled layers of a melt that stands in two or more, bottom first. */
    java.util.List<io.github.soundgoodizerfan.feedback.process.AlloyMix.Layer> meltLayers();

    /** The block entity behind it, for reach checks and the level. */
    default BlockEntity entity() {
        return (BlockEntity) this;
    }
}

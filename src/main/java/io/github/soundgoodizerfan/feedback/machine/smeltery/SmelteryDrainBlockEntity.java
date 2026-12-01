// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import java.util.Optional;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The drain's link to the controller that last found it in its wall: the faucet set against it asks it for the smeltery. */
public class SmelteryDrainBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos controller;

    public SmelteryDrainBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SMELTERY_DRAIN.get(), pos, state);
    }

    /** Called by the controller on each scan that finds this drain in its wall. */
    void link(BlockPos controllerPos) {
        if (!controllerPos.equals(controller)) {
            controller = controllerPos.immutable();
            setChanged();
        }
    }

    /** The formed smeltery this drain is in the wall of, if any. */
    Optional<SmelteryControllerBlockEntity> smeltery() {
        if (level == null || controller == null)
            return Optional.empty();
        return level.getBlockEntity(controller) instanceof SmelteryControllerBlockEntity smeltery && smeltery.isFormed()
                ? Optional.of(smeltery) : Optional.empty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (controller != null)
            tag.putLong("Controller", controller.asLong());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        controller = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
    }
}

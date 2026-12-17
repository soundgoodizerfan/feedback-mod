// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.cokeoven;

import java.util.Optional;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A hatch's or tap's link to the controller that last found it in its wall: what it hands out is the oven behind it, if that is still formed. */
public class CokeOvenPortBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos controller;

    public CokeOvenPortBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.COKE_OVEN_PORT.get(), pos, state);
    }

    /** Called by the controller on each scan that finds this port in its wall. */
    void link(BlockPos controllerPos) {
        if (!controllerPos.equals(controller)) {
            controller = controllerPos.immutable();
            setChanged();
        }
    }

    /** The formed oven this port is in the wall of, if any. */
    public Optional<CokeOvenControllerBlockEntity> oven() {
        if (level == null || controller == null)
            return Optional.empty();
        return level.getBlockEntity(controller) instanceof CokeOvenControllerBlockEntity oven && oven.isFormed()
                ? Optional.of(oven) : Optional.empty();
    }

    public boolean isTap() {
        return getBlockState().getBlock() instanceof CokeOvenPortBlock port && port.isTap();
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

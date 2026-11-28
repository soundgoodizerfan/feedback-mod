// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinBlockEntity;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** The faucet's link to the controller that last found it in its wall, and the pour. */
public class SmelteryFaucetBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos controller;

    public SmelteryFaucetBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SMELTERY_FAUCET.get(), pos, state);
    }

    /** Called by the controller on each scan that finds this faucet in its wall. */
    void link(BlockPos controllerPos) {
        if (!controllerPos.equals(controller)) {
            controller = controllerPos.immutable();
            setChanged();
        }
    }

    void tickServer() {
        if (level == null || controller == null || level.getGameTime() % SmelteryTuning.FAUCET_PERIOD_TICKS != 0L)
            return;
        if (!(level.getBlockEntity(controller) instanceof SmelteryControllerBlockEntity smeltery) || !smeltery.isFormed())
            return;
        var tank = smeltery.getTank();
        FluidStack offered = tank.drain(SmelteryTuning.FAUCET_MB, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty())
            return;
        Direction out = getBlockState().getValue(SmelteryFaucetBlock.FACING);
        BlockPos target = worldPosition.relative(out).below();
        int took;
        if (level.getBlockEntity(target) instanceof CastingBasinBlockEntity basin)
            took = basin.pourIn(offered, smeltery.getTemperature());
        else {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, target, Direction.UP);
            took = handler == null ? 0 : handler.fill(offered, IFluidHandler.FluidAction.EXECUTE);
        }
        if (took <= 0)
            return;
        smeltery.onDrained(tank.drain(took, IFluidHandler.FluidAction.EXECUTE));
        if (level instanceof ServerLevel server)
            server.sendParticles(ParticleTypes.FALLING_LAVA, worldPosition.getX() + 0.5 + out.getStepX() * 0.7,
                    worldPosition.getY() + 0.2, worldPosition.getZ() + 0.5 + out.getStepZ() * 0.7, 1, 0.0, 0.0, 0.0, 0.0);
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

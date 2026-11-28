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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** The faucet's link to the controller that last found it in its wall, and the pour. */
public class SmelteryFaucetBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos controller;
    /** Whether the last pour step moved melt, so the stream's first drop gets a sound and the lull between pours does not. */
    private boolean pouring;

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
        if (took <= 0) {
            pouring = false;
            return;
        }
        smeltery.onDrained(tank.drain(took, IFluidHandler.FluidAction.EXECUTE));
        if (level instanceof ServerLevel server) {
            // A stream, not a drop: a falling line from the spout to the pool, a flash where it lands, and its sound.
            double x = worldPosition.getX() + 0.5 + out.getStepX() * 0.7, z = worldPosition.getZ() + 0.5 + out.getStepZ() * 0.7;
            double top = worldPosition.getY() + 0.2, bottom = target.getY() + 0.9;
            for (double y = top; y > bottom; y -= 0.25)
                server.sendParticles(ParticleTypes.FALLING_LAVA, x, y, z, 1, 0.02, 0.0, 0.02, 0.0);
            server.sendParticles(ParticleTypes.LAVA, x, bottom, z, 2, 0.1, 0.0, 0.1, 0.0);
            if (!pouring)
                server.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.7f, 0.8f);
            else if (server.random.nextInt(3) == 0)
                server.playSound(null, target, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.4f, 0.9f + server.random.nextFloat() * 0.3f);
        }
        pouring = true;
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

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.MeltReceiver;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** The faucet's pour: it reads the drain behind it and fills what is directly below it. */
public class SmelteryFaucetBlockEntity extends BlockEntity {

    /** Whether the last pour step moved melt, so the stream's first drop gets a sound and the lull between pours does not. */
    private boolean pouring;

    public SmelteryFaucetBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SMELTERY_FAUCET.get(), pos, state);
    }

    void tickServer() {
        if (level == null || level.getGameTime() % SmelteryTuning.FAUCET_PERIOD_TICKS != 0L)
            return;
        Direction out = getBlockState().getValue(SmelteryFaucetBlock.FACING);
        if (!(level.getBlockEntity(worldPosition.relative(out.getOpposite())) instanceof SmelteryDrainBlockEntity drain))
            return;
        var formed = drain.smeltery();
        if (formed.isEmpty())
            return;
        SmelteryControllerBlockEntity smeltery = formed.get();
        var tank = smeltery.getTank();
        // A melt that has settled in layers gives the drain whatever stands at its height in the wall.
        boolean layered = !smeltery.meltLayers().isEmpty();
        FluidStack offered = layered ? smeltery.meltAt(smeltery.heightMb(drain.getBlockPos().getY()), SmelteryTuning.FAUCET_MB)
                : tank.drain(SmelteryTuning.FAUCET_MB, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty())
            return;
        BlockPos target = worldPosition.below();
        int took;
        if (level.getBlockEntity(target) instanceof MeltReceiver receiver)
            took = receiver.pourIn(offered, smeltery.getTemperature());
        else {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, target, Direction.UP);
            took = handler == null ? 0 : handler.fill(offered, IFluidHandler.FluidAction.EXECUTE);
        }
        if (took <= 0) {
            pouring = false;
            return;
        }
        if (layered) {
            smeltery.onDrained(offered.copyWithAmount(took));
            Feedback.LOGGER.debug("Smeltery drain at y {} drew {} mB of {} from {} layers", drain.getBlockPos().getY(), took,
                    offered.getFluid().getFluidType().getDescriptionId(), smeltery.meltLayers().size());
        } else
            smeltery.onDrained(tank.drain(took, IFluidHandler.FluidAction.EXECUTE));
        if (level instanceof ServerLevel server) {
            // A stream, not a drop: a falling line from the spout to the pool, a flash where it lands, and its sound.
            double x = worldPosition.getX() + 0.5 - out.getStepX() * 0.12, z = worldPosition.getZ() + 0.5 - out.getStepZ() * 0.12;
            double top = worldPosition.getY() + 0.3, bottom = target.getY() + 0.9;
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
}

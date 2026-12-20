// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.MeltReceiver;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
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

    /**
     * What the last pour step moved (empty for nothing): the stream's first drop gets a sound, and the client draws the stream from it.
     * Synced once per change, never per pour: the client draws the column itself.
     */
    private Fluid pouring = Fluids.EMPTY;

    public SmelteryFaucetBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SMELTERY_FAUCET.get(), pos, state);
    }

    /** The melt running from the spout, or {@link Fluids#EMPTY}; client side, what the renderer draws. */
    public Fluid pouring() {
        return pouring;
    }

    void tickServer() {
        if (level == null || level.getGameTime() % SmelteryTuning.FAUCET_PERIOD_TICKS != 0L)
            return;
        Fluid moved = pour();
        if (moved != pouring) {
            pouring = moved;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** One pour step; returns the fluid it moved, or {@link Fluids#EMPTY}. */
    private Fluid pour() {
        Direction out = getBlockState().getValue(SmelteryFaucetBlock.FACING);
        if (!(level.getBlockEntity(worldPosition.relative(out.getOpposite())) instanceof SmelteryDrainBlockEntity drain))
            return Fluids.EMPTY;
        var formed = drain.smeltery();
        if (formed.isEmpty())
            return Fluids.EMPTY;
        SmelteryControllerBlockEntity smeltery = formed.get();
        var tank = smeltery.getTank();
        // A melt that has settled in layers gives the drain whatever stands at its height in the wall.
        boolean layered = !smeltery.meltLayers().isEmpty();
        FluidStack offered = layered ? smeltery.meltAt(smeltery.heightMb(drain.getBlockPos().getY()), SmelteryTuning.FAUCET_MB)
                : tank.drain(SmelteryTuning.FAUCET_MB, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty())
            return Fluids.EMPTY;
        BlockPos target = worldPosition.below();
        int took;
        if (level.getBlockEntity(target) instanceof MeltReceiver receiver)
            took = receiver.pourIn(offered, smeltery.getTemperature());
        else {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, target, Direction.UP);
            took = handler == null ? 0 : handler.fill(offered, IFluidHandler.FluidAction.EXECUTE);
        }
        if (took <= 0)
            return Fluids.EMPTY;
        if (layered) {
            smeltery.onDrained(offered.copyWithAmount(took));
            Feedback.LOGGER.debug("Smeltery drain at y {} drew {} mB of {} from {} layers", drain.getBlockPos().getY(), took,
                    offered.getFluid().getFluidType().getDescriptionId(), smeltery.meltLayers().size());
        } else
            smeltery.onDrained(tank.drain(took, IFluidHandler.FluidAction.EXECUTE));
        // The stream and its splash are drawn on the client (SmelteryFaucetRenderer); the server keeps only the sound.
        if (level instanceof ServerLevel server) {
            if (pouring == Fluids.EMPTY)
                server.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.7f, 0.8f);
            else if (server.random.nextInt(3) == 0)
                server.playSound(null, target, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.4f, 0.9f + server.random.nextFloat() * 0.3f);
        }
        return offered.getFluid();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (pouring != Fluids.EMPTY)
            tag.putString("Pouring", BuiltInRegistries.FLUID.getKey(pouring).toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pouring = tag.contains("Pouring") ? BuiltInRegistries.FLUID.get(ResourceLocation.parse(tag.getString("Pouring"))) : Fluids.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

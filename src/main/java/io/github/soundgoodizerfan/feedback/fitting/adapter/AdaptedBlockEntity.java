// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.adapter;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block entity that can carry adapter fittings (a coil that heats it, a motor that turns it): the {@link Adapters} it holds, their
 * lifecycle, and the client sync every such machine uses. It says nothing about rotation: a machine that is also on a shaft owns a
 * {@link io.github.soundgoodizerfan.feedback.core.rotation.RotationPort} (see {@code RotationNode}), and one that is not (a thermal
 * vessel) carries fittings all the same.
 */
public abstract class AdaptedBlockEntity extends BlockEntity implements io.github.soundgoodizerfan.feedback.core.electric.ElectricHolder {

    private final Adapters adapters = new Adapters(this);

    /** Set by chunk unload, so {@link #setRemoved} does not mistake an unload for the block being broken. */
    protected boolean unloaded;

    protected AdaptedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Adapters adapters() {
        return adapters;
    }

    /** The electric ports of the fittings mounted here: each shares this block entity's position and touches the line across its own face. A machine that is also an electric member owns a port of its own and adds it. */
    @Override
    public java.util.List<io.github.soundgoodizerfan.feedback.core.electric.ElectricPort> electricPorts() {
        return adapters.ports();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide)
            adapters.start();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        unloaded = true;
    }

    /** Server side, after the fittings are dealt with and before the block entity is removed: leave whatever grids this one is on. */
    protected void leaveGrids() {
    }

    @Override
    public void setRemoved() {
        // Unload leaves a grid without rebuilding, which could break blocks and load chunks (Create's KineticBlockEntity makes the same distinction).
        if (level != null && !level.isClientSide) {
            // Broken, not unloaded and not carried off as part of a moving build: the fittings fall off.
            if (!unloaded && !io.github.soundgoodizerfan.feedback.machine.bearing.BlockMoves.active()
                    && !level.getBlockState(worldPosition).is(getBlockState().getBlock()))
                adapters.drops().forEach(stack -> net.minecraft.world.level.block.Block.popResource(level, worldPosition, stack));
            adapters.stop(unloaded);
            leaveGrids();
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        adapters.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        adapters.load(tag, registries);
    }

    /** Tell clients this block entity's state now. */
    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

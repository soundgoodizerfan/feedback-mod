// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.spring;

import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

/** A Spring Mount: a block that carries one {@link SpringEnd}, on its plate. */
public class SpringMountBlockEntity extends BlockEntity implements SpringEnd.Host {

    private final SpringEnd end = new SpringEnd(this);

    public SpringMountBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SPRING_MOUNT.get(), pos, state);
    }

    public SpringEnd end() {
        return end;
    }

    public boolean free() {
        return end.free();
    }

    public ItemStack spring() {
        return end.spring();
    }

    @Override
    public Level level() {
        return level;
    }

    @Override
    public BlockPos pos() {
        return worldPosition;
    }

    @Override
    public boolean removed() {
        return isRemoved();
    }

    /** The point the spring ends on, in this block's own space: on the plate. */
    @Override
    public Vector3d anchor() {
        Direction f = getBlockState().getValue(SpringMountBlock.FACING);
        return new Vector3d(worldPosition.getX() + 0.5 - 0.25 * f.getStepX(), worldPosition.getY() + 0.5 - 0.25 * f.getStepY(),
                worldPosition.getZ() + 0.5 - 0.25 * f.getStepZ());
    }

    @Override
    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SpringMountBlockEntity mount) {
        mount.end.tick();
    }

    @Override
    public void onChunkUnloaded() {
        end.unload();
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        end.unload();
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        end.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        end.load(tag, registries);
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

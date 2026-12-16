// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.creative;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A fire at any temperature, with no fuel to run out. Heats whatever sits on top, like a firebox. */
public class CreativeHeatBlockEntity extends BlockEntity implements HeatSource, CreativeSource {

    private boolean on = true;
    private float tu = 1500f;

    public CreativeHeatBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.CREATIVE_HEAT.get(), pos, state);
    }

    @Override
    public net.minecraft.core.Direction heatFacing() {
        return HeatSource.facingOf(getBlockState());
    }

    @Override
    public Tu getFireTu() {
        return on ? new Tu(tu) : AmbientTable.at(level, worldPosition);
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.thermal.FireSpan catchUp(long gap) {
        return on ? new io.github.soundgoodizerfan.feedback.core.thermal.FireSpan(gap, tu)
                : io.github.soundgoodizerfan.feedback.core.thermal.FireSpan.NONE;
    }

    @Override
    public boolean on() {
        return on;
    }

    @Override
    public List<Param> params() {
        return List.of(new Param("temperature", tu, 50f, 0f, 10000f));
    }

    @Override
    public void configure(boolean on, float[] values) {
        this.on = on;
        this.tu = CreativeSource.clamp(params().get(0), values[0]);
        setChanged();
        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("On", on);
        tag.putFloat("Tu", tu);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        on = tag.getBoolean("On");
        tu = tag.getFloat("Tu");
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

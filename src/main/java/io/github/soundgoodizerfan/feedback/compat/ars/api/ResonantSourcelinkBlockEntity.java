// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationHolder;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPort;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A crystal wheel on a shaft. Each crystal rings at its own speed, from its hardness over its density; it gives nothing under half that
 * or over one and a half times it, most at it, and cracks if driven past the upper end. It draws the same power at its speed whatever the
 * crystal, and enough that a Source Hearth raising steam for it burns more than it gives back.
 */
final class ResonantSourcelinkBlockEntity extends CrystalSourcelinkBlockEntity implements RotationPort.Host, RotationHolder {

    /** RPM of a crystal whose hardness equals its density. */
    private static final float RING_RPM = 10f;
    /** Su times RPM drawn at the ringing speed. */
    private static final float POWER = 4096f;
    private static final float CRACK_PER_TICK = 0.0001f;

    private final RotationPort port = new RotationPort(this, this);
    private boolean unloaded;

    ResonantSourcelinkBlockEntity(BlockPos pos, BlockState state) {
        super(Sourcelinks.RESONANT_ENTITY.get(), pos, state);
    }

    private static float ringing(Material crystal) {
        return RING_RPM * (float) Math.sqrt(crystal.hardness().value() / crystal.density().muPerMb());
    }

    @Override
    void drive() {
        Material crystal = material();
        float made = 0f;
        if (crystal != null) {
            float off = Math.abs(port.getRpm().value()) / ringing(crystal) - 1f;
            if (off > 0.5f)
                wear(CRACK_PER_TICK);
            made = MOST * Math.min(1f, share()) * Math.max(0f, 1f - 4f * off * off);
            give(made);
        }
        if (level.getGameTime() % 10 == 0)
            show(made > 0f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && level.isClientSide)
            port.tickClient();
    }

    /** How far the crystal and its shaft have turned, in degrees. */
    float angle(float partialTick) {
        return port.getVisualAngle(partialTick);
    }

    @Override
    void setCrystal(net.minecraft.world.item.ItemStack stack) {
        super.setCrystal(stack);
        port.loadChanged();
    }

    @Override
    public Su getLoadSu() {
        Material crystal = material();
        return new Su(crystal == null ? 0f : POWER / ringing(crystal));
    }

    @Override
    public Rpm getGeneratedRpm() {
        return new Rpm(0);
    }

    @Override
    public Su getCapacitySu() {
        return new Su(0);
    }

    @Override
    public Drag getDragSuPerRpm() {
        return new Drag(0);
    }

    @Override
    public Inertia getInertia() {
        return RotationTuning.SHAFT_INERTIA;
    }

    @Override
    public void sync() {
        setChanged();
        updateBlock();
    }

    @Override
    public RotationPort rotationPort(int voxel) {
        return voxel == PortAddress.WHOLE ? port : null;
    }

    @Override
    public List<RotationPort> rotationPorts() {
        return List.of(port);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        port.added();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        unloaded = true;
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide)
            port.removed(unloaded);
        super.setRemoved();
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        port.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        port.load(tag);
    }
}

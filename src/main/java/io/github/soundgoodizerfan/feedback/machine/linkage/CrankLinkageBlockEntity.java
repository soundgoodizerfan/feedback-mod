// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.linkage;

import io.github.soundgoodizerfan.feedback.core.rotation.RotationTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.core.unit.Su;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Counts out strokes from rotation and hands them to whatever it is pointed at.
 *
 * <h2>Why the load is borrowed rather than owned</h2>
 * The linkage reports the driven machine's Su as its own, so a hammer's 80 Su appears on the
 * rotation network even though the hammer is not on it. Otherwise a machine could be driven for
 * free simply because a converter sat between it and the shaft.
 * <p>
 * The stroke is paid for in torque like everything else on the run. The machine's figure is what the run
 * must carry; the linkage's own shaft carries it divided by the gear ratio, which the network refers back
 * by the same ratio, so the run pays the machine's figure whatever the gearing between. A linkage geared
 * down turns slower under more torque, and the same torque behind each blow is what the gear advantage is.
 */
public class CrankLinkageBlockEntity extends RotationNode {

    /** Fractional strokes accumulated since the last one landed. */
    private float strokeProgress;

    /** Block event id: strokes landed this tick; the parameter is the progress left toward the next, in thousandths. */
    private static final int EVENT_STROKE = 1;

    /** Client only: how far through a stroke the drawn crank is, 0 as one lands. Free-runs on the synced speed, realigned by each landing. */
    private float drawnPhase;

    public CrankLinkageBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.CRANK_LINKAGE.get(), pos, state);
    }

    @Override
    public void tickClient() {
        super.tickClient();
        drawnPhase = (drawnPhase + strokesPerTick()) % 1f;
    }

    /** Client only: the stroke phase partway through the current tick. The ram, a driven bellows and a driven hammer head are all drawn from it. */
    public float getStrokePhase(float partialTick) {
        return (drawnPhase + strokesPerTick() * partialTick) % 1f;
    }

    private float strokesPerTick() {
        return Math.abs(getRpm().value()) * MachineTuning.STROKES_PER_RPM_PER_TICK;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != EVENT_STROKE)
            return super.triggerEvent(id, param);
        if (level != null && level.isClientSide)
            drawnPhase = param / 1000f;
        return true;
    }

    public Throw getThrow() {
        return getBlockState().getValue(CrankLinkageBlock.THROW);
    }

    public Direction getFacing() {
        return getBlockState().getValue(CrankLinkageBlock.FACING);
    }

    /** The reciprocating machine in front, if there is one. */
    @Nullable
    public Reciprocating getDriven() {
        if (level == null)
            return null;
        BlockEntity be = level.getBlockEntity(worldPosition.relative(getFacing()));
        return be instanceof Reciprocating reciprocating ? reciprocating : null;
    }

    public void tickServer() {
        float rpm = Math.abs(getRpm().value());
        if (rpm <= 0) {
            strokeProgress = 0;
            return;
        }

        strokeProgress += rpm * MachineTuning.STROKES_PER_RPM_PER_TICK;
        if (strokeProgress < 1)
            return;

        Reciprocating driven = getDriven();
        // Count down rather than zeroing, so a fast linkage can land more than one stroke per
        // tick instead of silently throwing the extras away.
        while (strokeProgress >= 1) {
            strokeProgress -= 1;
            if (driven != null)
                driven.onStroke(getThrow(), getGearAdvantage());
        }
        if (level != null)
            level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_STROKE, (int) (strokeProgress * 1000));
    }

    /**
     * Whether a linkage is turning in front of the machine at this position.
     *
     * <h2>Why an instrument asks the drive and not the machine</h2>
     * A reciprocating machine has no idea whether it is working. It is told, one stroke at a time,
     * and between strokes it looks exactly like a stopped one -- so "is this hammer running" is a
     * question about the shaft, the same way overstress is a question about the network rather
     * than about any node. Asking the six neighbours is the whole of it: a linkage drives what it
     * faces, and nothing else reaches a machine.
     */
    public static boolean isDriving(@Nullable Level level, BlockPos machinePos) {
        return driving(level, machinePos) != null;
    }

    /** The linkage turning and facing the machine at {@code machinePos}, or null: what {@link #isDriving} asks. */
    @Nullable
    public static CrankLinkageBlockEntity driving(@Nullable Level level, BlockPos machinePos) {
        if (level == null)
            return null;
        for (Direction from : Direction.values()) {
            if (level.getBlockEntity(machinePos.relative(from)) instanceof CrankLinkageBlockEntity linkage
                    && linkage.getFacing() == from.getOpposite()
                    && linkage.isTurning())
                return linkage;
        }
        return null;
    }

    /**
     * How much more torque this linkage's shaft carries than the run's, which is how much the gearing multiplies the force behind a blow.
     *
     * <h2>Why this is the reciprocal of the speed ratio</h2>
     * A gear train trades speed for torque and keeps the product: turn at half the speed and the shaft
     * carries twice the torque ({@code RotationNetwork} refers every Su this way). The linkage runs at its own
     * geared speed, so blows fall half as often on their own -- work per second is unchanged, and what changes is
     * whether any one blow clears the material's hardness floor at all. That is philosophy §6's second answer
     * to the force problem: the short throw spends precision, a gear train spends capital and
     * space. The same figure scales {@link #getLoadSu()}, so the run is charged what the strokes need and no more.
     *
     * <h2>What it is measured against</h2>
     * The gearing is measured against whatever drives the run: its source, or the member a belt, motor or splitter couples through
     * ({@code RotationNetwork#getDriverRatio}). A run driven only by a coupling is therefore measured against that coupling and not
     * against an arbitrary node; a run nothing drives is coasting and measured against nothing.
     */
    public float getGearAdvantage() {
        float ratio = Math.abs(getRatio());
        return ratio == 0 || getNetwork() == null ? 1 : getNetwork().getDriverRatio() / ratio;
    }

    @Override
    public Su getLoadSu() {
        Reciprocating driven = getDriven();
        // The machine's figure is a torque on the run's shaft; this shaft carries it times the advantage, and the network refers it back by the ratio.
        return driven == null ? NO_SU : new Su(driven.getLoadSu().value() * getGearAdvantage());
    }

    @Override
    public Drag getDragSuPerRpm() {
        return MachineTuning.SHAFT_DRAG_SU_PER_RPM;
    }

    @Override
    public Inertia getInertia() {
        return RotationTuning.SHAFT_INERTIA;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("StrokeProgress", strokeProgress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        strokeProgress = tag.getFloat("StrokeProgress");
    }
}

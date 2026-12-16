// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.pulley;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.core.rotation.RotationNetwork;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.machine.Wearing;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.block.entity.BlockEntity;
import io.github.soundgoodizerfan.feedback.core.port.PortAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The one genuinely new engine piece in this document -- everything else in the machine shop
 * extends `DeformationTable`/`RemovalTable` or reuses `Switchable`/`Blown`. A pulley couples to a
 * shaft locally exactly like a Cog (its own axis, {@link PulleyBlock#hasShaftTowards}), and is a
 * completely ordinary member of that local network as far as {@code RotationPropagator} is
 * concerned -- it has no idea a second, distant pulley exists.
 *
 * <h2>Why a belt does not merge two networks into one</h2>
 * A Shaft run is rigid: {@code RotationNetwork} gives it exactly one speed, and overstress reads
 * as zero across the whole thing at once. A belt's entire reason to exist is that it does *not*
 * do that -- it sheds excess load by slipping, leaving the driving side turning. That is a second
 * network with an independent speed, not a gear ratio inside one network, so a belt pair is
 * deliberately never flood-filled together. Instead, once a tick, whichever pulley's own network
 * has no source of its own is driven through {@link RotationNetwork#couple} at its partner's
 * live speed times the diameter ratio, with the belt's capacity, and the Su it carries is charged
 * to the partner's network through {@link RotationNetwork#carry}. No rebuild, no merge, and
 * the propagator never has to know belts exist.
 *
 * <h2>Slip conserves power</h2>
 * Asked to carry more than its capacity, the belt slips: the driven side turns at
 * {@code capacity / demand} of the nominal speed. The driver is charged only the capacity, and
 * the driven side gets its full demand at the reduced speed -- Su x RPM is the same on both
 * ends, so slip makes nothing for free.
 * <p>
 * The one accepted limitation: if both linked segments already have their own independent source,
 * neither side ever writes to the other, so a belt between two already-driven networks quietly
 * does nothing rather than fighting over whose speed wins.
 *
 * <h2>Wear</h2>
 * A belt wears only while slipping, which is misuse -- carrying more than it was built for -- and
 * a worn belt carries proportionally less, which makes it slip sooner.
 */
public class PulleyBlockEntity extends RotationNode implements Wearing, io.github.soundgoodizerfan.feedback.core.hazard.Corrodible {

    /** The other end of this pulley's belt: a pulley block ({@code WHOLE}) or a pulley voxel of the cell at that position; null for none. The same record on both ends and for both sizes. */
    @Nullable
    private PortAddress belt;

    private float condition = 1f;

    /** Whether the belt drove anything last tick, purely for {@link #isRunning}'s purposes. */
    private boolean transmitting;

    public PulleyBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.PULLEY.get(), pos, state);
    }

    public int getRadius() {
        return getBlockState().getBlock() instanceof PulleyBlock pulley ? pulley.getRadius() : 1;
    }

    @Nullable
    public PortAddress getBelt() {
        return belt;
    }

    private PortAddress address() {
        return PortAddress.block(worldPosition);
    }

    /** This pulley's partner block moved to {@code pos} (a Lift carried it): the belt keeps it. */
    public void followedTo(BlockPos pos) {
        belt = new PortAddress(pos, belt == null ? PortAddress.WHOLE : belt.voxel());
        sync();
    }

    /**
     * Blocks moved ({@code moves}, old to new; this pulley among them, now at its position): the partner's address follows if it moved too,
     * and a partner that did not is told this pulley's new one.
     */
    public void retarget(java.util.Map<BlockPos, BlockPos> moves) {
        if (belt == null || level == null)
            return;
        BlockPos moved = moves.get(belt.pos());
        if (moved != null) {
            belt = new PortAddress(moved, belt.voxel());
        } else if (level.isLoaded(belt.pos())) {
            if (belt.isVoxel() && level.getBlockEntity(belt.pos()) instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell)
                cell.farMovedTo(belt.voxel(), worldPosition);
            else if (level.getBlockEntity(belt.pos()) instanceof PulleyBlockEntity other)
                other.followedTo(worldPosition);
        }
        sync();
    }

    /** Links this pulley to pulley voxel {@code index} of {@code cell}, symmetrically, dropping either one's previous belt. */
    public boolean linkMicro(io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell, int index) {
        if (level == null || cell.getLevel() != level || cell.get(index) == null
                || !(cell.get(index).getBlock() instanceof PulleyBlock))
            return false;
        var sub = dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.getContaining(level, cell.getBlockPos());
        net.minecraft.world.phys.Vec3 there = net.minecraft.world.phys.Vec3.atCenterOf(cell.getBlockPos());
        if (sub != null)
            there = sub.logicalPose().transformPosition(there);
        net.minecraft.world.phys.Vec3 here = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);
        var own = dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.getContaining(level, worldPosition);
        if (own != null)
            here = own.logicalPose().transformPosition(here);
        if (there.distanceTo(here) > FTuning.BELT_MAX_LENGTH)
            return false;
        unlinkBelt();
        cell.unlinkBelt(index);
        belt = new PortAddress(cell.getBlockPos(), index);
        cell.setBelt(index, address());
        sync();
        return true;
    }

    /**
     * Links this pulley to {@code other}, symmetrically, dropping either one's previous belt.
     * Refuses itself, and anything further than {@link FTuning#BELT_MAX_LENGTH}.
     */
    public boolean linkBelt(PulleyBlockEntity other) {
        if (other == this || level == null || other.level != level
                || !worldPosition.closerThan(other.worldPosition, FTuning.BELT_MAX_LENGTH))
            return false;
        unlinkBelt();
        other.unlinkBelt();
        belt = other.address();
        other.belt = address();
        sync();
        other.sync();
        return true;
    }

    /** Drops this pulley's belt from both ends. The far end is only touched if it is loaded. */
    public void unlinkBelt() {
        if (belt == null || level == null)
            return;
        if (belt.isVoxel()) {
            if (level.isLoaded(belt.pos()) && level.getBlockEntity(belt.pos()) instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell) {
                var far = cell.belt(belt.voxel());
                if (far != null && far.equals(address()))
                    cell.unlinkBelt(belt.voxel());
            }
            belt = null;
            sync();
            return;
        }
        if (level.isLoaded(belt.pos()) && level.getBlockEntity(belt.pos()) instanceof PulleyBlockEntity partner
                && address().equals(partner.belt)) {
            partner.belt = null;
            partner.sync();
        }
        belt = null;
        sync();
    }

    @Override
    public Drag getDragSuPerRpm() {
        return MachineTuning.PULLEY_DRAG_SU_PER_RPM;
    }

    @Override
    public Inertia getInertia() {
        return MachineTuning.PULLEY_INERTIA;
    }

    @Override
    public float getCondition() {
        return condition;
    }

    @Override
    public void corrode(float amount) {
        condition = Math.max(FTuning.BELT_CONDITION_FLOOR, condition - amount);
        setChanged();
    }

    @Override
    public boolean isRunning() {
        return transmitting;
    }

    public void tickServer() {
        transmitting = false;
        if (level == null || level.isClientSide || belt == null)
            return;
        // An unloaded partner is not a missing one: keep the belt, just do nothing this tick.
        if (!level.isLoaded(belt.pos()))
            return;
        RotationNetwork theirs;
        float partnerRpm, partnerRadius, partnerRatio;
        if (belt.isVoxel()) {
            // The other end is a pulley voxel: a quarter the size, so its radius counts a quarter.
            if (!(level.getBlockEntity(belt.pos()) instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell)
                    || cell.rotor(belt.voxel()) == null || !(cell.get(belt.voxel()).getBlock() instanceof PulleyBlock pb)) {
                belt = null;
                sync();
                return;
            }
            var rotor = cell.rotor(belt.voxel());
            theirs = rotor.getNetwork();
            partnerRpm = rotor.getRpm().value();
            partnerRatio = rotor.getRatio();
            partnerRadius = pb.getRadius() / (float) io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity.N;
        } else if (level.getBlockEntity(belt.pos()) instanceof PulleyBlockEntity partner) {
            theirs = partner.getNetwork();
            partnerRpm = partner.getRpm().value();
            partnerRatio = partner.getRatio();
            partnerRadius = partner.getRadius();
        } else {
            belt = null;
            sync();
            return;
        }

        RotationNetwork own = getNetwork();
        if (own == null || theirs == null || own == theirs || getRatio() == 0)
            return;

        // Only the side with no source of its own is driven -- see the class doc's "accepted limitation".
        if (own.getCapacitySu().value() > 0)
            return;

        // The belt in one place: follows the partner's speed across the diameters, slips and wears past its capacity, loads the far run.
        var result = io.github.soundgoodizerfan.feedback.core.rotation.BeltDrive.step(own, getRatio(), getRadius(), theirs, partnerRpm, partnerRadius, partnerRatio, condition);
        if (result.condition() != condition) {
            condition = result.condition();
            setChanged();
        }
        transmitting = result.transmitting();
    }

    // Condition rides on the dropped item (loot table copy_components), so mining a worn machine
    // and putting it back does not make it new.

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        condition = input.getOrDefault(FDataComponents.TOOL_CONDITION.get(), 1f);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (condition < 1f)
            builder.set(FDataComponents.TOOL_CONDITION.get(), condition);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Condition");
    }

    // sync() is inherited from RotationNode -- no need to redefine it here.

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (belt != null) {
            tag.putLong("BeltPartner", belt.pos().asLong());
            tag.putInt("BeltVoxel", belt.voxel());
        }
        tag.putFloat("Condition", condition);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        belt = tag.contains("BeltPartner") ? new PortAddress(BlockPos.of(tag.getLong("BeltPartner")), tag.contains("BeltVoxel") ? tag.getInt("BeltVoxel") : PortAddress.WHOLE) : null;
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
    }
}

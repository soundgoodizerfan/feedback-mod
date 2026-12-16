// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import dev.ryanhcode.sable.companion.SableCompanion;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNetwork;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;


/**
 * Belts between pulley voxels: the same slip-not-stall belt as {@code PulleyBlockEntity}, with each end
 * addressed by its cell and voxel. A belt links two pulleys of one body (or both in the world), so the
 * two ends (each a {@link PortAddress}: a cell's position and the pulley voxel, or a pulley block's position and {@code WHOLE}) share a frame and the Lift moves both; {@link MicroCellBlockEntity#moved} carries the
 * partner's address with it. One end at a time is driven: the side with no source of its own turns at the
 * other's speed across the pulleys' radii, with the belt's capacity, and the load it carries is charged to
 * the other's run. A belt wears only while it slips.
 */
public final class MicroBelts {

    private MicroBelts() {
    }

    /** A Belt item used on pulley voxel {@code index} of {@code cell}: the first click selects, the second links (see {@code BeltLinkManager}). */
    public static void select(Player player, MicroCellBlockEntity cell, int index) {
        io.github.soundgoodizerfan.feedback.machine.pulley.BeltLinkManager.get().select(player, cell.getLevel(),
                new PortAddress(cell.getBlockPos(), index), cell.get(index).getBlock().getName(), null);
    }

    private static boolean pulley(MicroCellBlockEntity cell, int index) {
        return cell.get(index) != null && cell.get(index).getBlock() instanceof PulleyBlock;
    }

    public static boolean link(MicroCellBlockEntity a, int ia, MicroCellBlockEntity b, int ib) {
        Level level = a.getLevel();
        if (level == null || b.getLevel() != level || !pulley(a, ia) || !pulley(b, ib) || a == b && ia == ib
                || !a.getBlockPos().closerThan(b.getBlockPos(), FTuning.BELT_MAX_LENGTH)
                || SableCompanion.INSTANCE.getContaining(level, a.getBlockPos()) != SableCompanion.INSTANCE.getContaining(level, b.getBlockPos()))
            return false;
        a.unlinkBelt(ia);
        b.unlinkBelt(ib);
        a.setBelt(ia, new PortAddress(b.getBlockPos(), ib));
        b.setBelt(ib, new PortAddress(a.getBlockPos(), ia));
        return true;
    }

    /** One game tick of pulley voxel {@code index}: drives its own run from its partner's, if it has none of its own. */
    public static void step(Level level, MicroCellBlockEntity cell, int index) {
        PortAddress far = cell.belt(index);
        MicroRotor own = cell.rotor(index);
        if (far == null || own == null || !level.isLoaded(far.pos()))
            return;
        float theirRpm, theirRadius, theirRatio;
        RotationNetwork yours;
        if (!far.isVoxel()) {
            // The far end is a pulley block: full size, its radius whole against this voxel's quarter.
            if (!(level.getBlockEntity(far.pos()) instanceof io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlockEntity block)
                    || !block.getBelt().equals(new PortAddress(cell.getBlockPos(), index))) {
                cell.unlinkBelt(index);
                return;
            }
            yours = block.getNetwork();
            theirRpm = block.getRpm().value();
            theirRatio = block.getRatio();
            theirRadius = block.getRadius();
        } else {
            if (!(level.getBlockEntity(far.pos()) instanceof MicroCellBlockEntity other) || !pulley(other, far.voxel())) {
                cell.unlinkBelt(index);
                return;
            }
            MicroRotor theirs = other.rotor(far.voxel());
            yours = theirs == null ? null : theirs.getNetwork();
            theirRpm = theirs == null ? 0 : theirs.getRpm().value();
            theirRatio = theirs == null ? 1f : theirs.getRatio();
            theirRadius = radius(other, far.voxel());
        }
        RotationNetwork mine = own.getNetwork();
        if (mine == null || yours == null || mine == yours || own.getRatio() == 0 || mine.getCapacitySu().value() > 0)
            return;
        var result = io.github.soundgoodizerfan.feedback.core.rotation.BeltDrive.step(mine, own.getRatio(), radius(cell, index), yours, theirRpm, theirRadius, theirRatio, cell.beltCondition(index));
        if (result.condition() != cell.beltCondition(index))
            cell.wearBelt(index, result.condition());
    }

    /** A pulley voxel's radius in block pulley units: a quarter of its block's. */
    private static float radius(MicroCellBlockEntity cell, int index) {
        return cell.get(index).getBlock() instanceof PulleyBlock p ? p.getRadius() / (float) MicroCellBlockEntity.N : 1;
    }
}

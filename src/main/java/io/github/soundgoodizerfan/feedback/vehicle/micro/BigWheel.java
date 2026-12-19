/*
 * Feedback -- a Minecraft technology mod.
 * Copyright (C) 2026 soundgoodizerfan
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * Assets under src/main/resources/assets are NOT covered by this licence.
 * See LICENSE-ASSETS.
 */
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import io.github.soundgoodizerfan.feedback.vehicle.Superobject;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The road under a full-size tire hub at a quarter step ({@link BigParts}): what {@link TireHubBlockEntity} does for a hub block,
 * run by the cell that holds the part's core voxel. Its speed is that voxel's rotor, so a shaft into the axle drives it.
 * shortcut: the weight is shared over these wheels only, not with hub blocks on the same vehicle; share them if a car mixes both.
 */
public final class BigWheel {

    /** As the hub block's: how far before the tread touches the road the spring takes hold, blocks. */
    private static final double SLACK = 0.0625;
    private static final Set<BigWheel> LIVE = ConcurrentHashMap.newKeySet();

    private final MicroCellBlockEntity cell;
    private final int index;
    private Set<SubLevel> vehicle = Set.of();
    private double carried = 1;
    private int ticks;
    private final double[] contact = new double[7];

    BigWheel(MicroCellBlockEntity cell, int index) {
        this.cell = cell;
        this.index = index;
    }

    /** True if voxel {@code index} of {@code cell} is the one that drives a full-size hub. */
    static boolean drives(MicroCellBlockEntity cell, int index) {
        BlockState state = cell.get(index);
        if (cell.weld(index) >= 0 || state == null || !(state.getBlock() instanceof TireHubBlock) || cell.getLevel() == null)
            return false;
        var at = BigParts.voxel(cell.getBlockPos(), index);
        return BigParts.core(BigParts.min(cell.getLevel(), at), state).equals(at);
    }

    /** One physics step on the body the cell is in. */
    void step(ServerLevel level, ServerSubLevel body, double dt) {
        BlockState state = cell.get(index);
        var shape = state == null ? null : MicroWheels.shapeOf(state, false);
        var rotor = cell.rotor(index);
        if (shape == null || rotor == null)
            return;
        LIVE.add(this);
        if (ticks++ % 20 == 0) {
            vehicle = new HashSet<SubLevel>(Superobject.of(level, body));
            LIVE.removeIf(w -> w.cell.isRemoved() || w.cell.get(w.index) == null);
            int wheels = 0;
            double mass = 0;
            for (BigWheel w : LIVE)
                if (w.cell.getLevel() == level && vehicle.contains(dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.getContaining(level, w.cell.getBlockPos())))
                    wheels++;
            for (SubLevel s : vehicle)
                mass += ((ServerSubLevel) s).getMassTracker().getMass();
            carried = mass / Math.max(1, wheels);
        }
        Direction.Axis axle = state.getValue(TireHubBlock.AXIS);
        Vector3d axis = body.logicalPose().transformNormal(new Vector3d(axle == Direction.Axis.X ? 1 : 0, axle == Direction.Axis.Y ? 1 : 0,
                axle == Direction.Axis.Z ? 1 : 0));
        // The part's middle: two voxels in from its min corner.
        var min = BigParts.min(level, BigParts.voxel(cell.getBlockPos(), index));
        Vector3d centre = body.logicalPose().transformPosition(new Vector3d((min.getX() + 2) / 4.0, (min.getY() + 2) / 4.0, (min.getZ() + 2) / 4.0));
        MicroWheels.step(level, body, vehicle, centre, axis, shape, carried, 0, 1, rotor.getRpm().value() * 2 * Math.PI / 60, SLACK, contact, dt);
    }
}

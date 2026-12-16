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
package io.github.soundgoodizerfan.feedback.core.rotation;

import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The whitelist of rotation parts that may be a micro-block voxel ({@code docs/dev/vehicle.md},
 * <em>Micro rotation nodes</em>): pure transmission -- shafts, bearings, flywheels, cogs, gearboxes.
 * A machine, a source or anything with an inventory never implements this. Its full-size drag and
 * inertia are stated here because a voxel has no block entity to ask; the voxel scales them.
 */
public interface MicroRotation extends Rotatable {

    Drag getDragSuPerRpm();

    Inertia getInertia();

    /**
     * Whether this part, placed as a voxel, is a hosted block entity of the cell (running its full-size block entity at a voxel's scale, as any
     * hosted machine does) instead of a {@code MicroRotor}. The cell makes it from the mote it was placed from; a mote of it drops back.
     */
    default boolean hosted() {
        return false;
    }

    /**
     * Whether this part does something every server tick as a voxel (a pulley's belt, a differential's share, a flywheel's rim): the cell then
     * calls {@link #microTick} for it, and for no other part. Nothing by default; a shaft or cog is carried by the run and needs no tick.
     */
    default boolean ticksAsVoxel() {
        return false;
    }

    /** One server tick of this part as the voxel {@code rotor}; the part keeps what it needs between ticks on the rotor. */
    default void microTick(net.minecraft.world.level.Level level, io.github.soundgoodizerfan.feedback.vehicle.micro.MicroRotor rotor) {
    }

    /** The block's own placement; every {@code Block} already has it. */
    @Nullable
    BlockState getStateForPlacement(BlockPlaceContext context);

    /**
     * The state this part takes as a voxel placed against {@code against}, the voxel clicked (null if
     * none). A part whose full-size placement reads the block it is placed against (a cog takes a
     * shaft's axis) says so here, because for a voxel that block is the clicked voxel, not anything
     * the world holds behind the cell.
     */
    @Nullable
    default BlockState getStateForPlacement(BlockPlaceContext context, @Nullable BlockState against) {
        return getStateForPlacement(context);
    }
}

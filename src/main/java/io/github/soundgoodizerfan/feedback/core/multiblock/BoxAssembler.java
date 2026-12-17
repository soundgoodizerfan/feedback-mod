// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.multiblock;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Box mode: the rectangular open-topped cavity round one air cell, any size between the limits, read from the world with no pattern.
 * The caller says what a wall cell is ({@link WallTest}) and the box is found from the air: it grows from the start cell through
 * air to the first non-air block each way, then a layer counts toward the height while every cell of its four walls and its floor
 * passes the test. Edges and corners are not tested, only the six-sided faces (a wall's corner may be anything).
 * <p>
 * A closed box ({@code closedRoof}) turns the open top round: the layer above the last wall layer must be wall too, over the whole interior,
 * and its cells are returned with the walls (a roof is wall: it leaks and wears like the rest).
 * <p>
 * Never refused, like {@link Structure}: a box that is too small, holed or roofed still returns what it found, with {@code formed}
 * false and {@link Structure.Flaw}s naming the cells at fault.
 * <p>
 * Cost: one scan reads the faces and the interior, about a thousand block states for the largest box. A caller scans on a timer,
 * never per tick.
 */
public final class BoxAssembler {

    private static final int MAX_FLAWS = 16;

    /** What a wall cell is to the caller: null if it cannot be one, else the figures it contributes. */
    public interface WallTest<W> {
        @Nullable
        W test(Level level, BlockPos pos, BlockState state);
    }

    public record Cell<W>(BlockPos pos, W wall) {
    }

    /**
     * The scan. {@code interior} is the cavity's own interior bounds (inclusive, minimum and maximum corner); {@code walls} are the
     * floor cells and each layer's four wall faces; {@code height} the layers counted (the floor is below {@code min.y}).
     */
    public record Box<W>(boolean formed, BlockPos min, BlockPos max, List<Cell<W>> walls, List<Structure.Flaw> flaws) {
        public int width() {
            return max.getX() - min.getX() + 1;
        }

        public int depth() {
            return max.getZ() - min.getZ() + 1;
        }

        public int height() {
            return max.getY() - min.getY() + 1;
        }

        public int volume() {
            return width() * depth() * height();
        }

        /** Faces of the interior that touch a wall or floor cell: the area heat leaks through. */
        public int faces() {
            return width() * depth() + 2 * (width() + depth()) * height();
        }
    }

    private BoxAssembler() {
    }

    /**
     * Finds the box round {@code start}, an air cell. {@code minSide} and {@code maxSide} bound the width and depth, {@code minHeight}
     * and {@code maxHeight} the height.
     */
    public static <W> Box<W> scan(Level level, BlockPos start, int minSide, int maxSide, int minHeight, int maxHeight, WallTest<W> test) {
        return scan(level, start, minSide, maxSide, minHeight, maxHeight, test, false);
    }

    /** {@link #scan(Level, BlockPos, int, int, int, int, WallTest)} that may require a roof instead of an open top. */
    public static <W> Box<W> scan(Level level, BlockPos start, int minSide, int maxSide, int minHeight, int maxHeight, WallTest<W> test,
                                  boolean closedRoof) {
        List<Structure.Flaw> flaws = new ArrayList<>();
        if (!level.getBlockState(start).isAir())
            return new Box<>(false, start, start, List.of(), List.of(new Structure.Flaw(start, "not open air")));
        int west = reach(level, start, Direction.WEST, maxSide), east = reach(level, start, Direction.EAST, maxSide);
        int north = reach(level, start, Direction.NORTH, maxSide), south = reach(level, start, Direction.SOUTH, maxSide);
        int down = reach(level, start, Direction.DOWN, maxHeight);
        // The widest the air runs is the box; the first non-air cell each way is the wall that has to be there.
        int minX = start.getX() - west, maxX = start.getX() + east;
        int minZ = start.getZ() - north, maxZ = start.getZ() + south;
        int floorY = start.getY() - down - 1;
        BlockPos min = new BlockPos(minX, floorY + 1, minZ);

        List<Cell<W>> walls = new ArrayList<>();
        // Floor first: every floor cell is a wall.
        for (int x = minX; x <= maxX; x++)
            for (int z = minZ; z <= maxZ; z++)
                wall(level, new BlockPos(x, floorY, z), test, walls, flaws);

        int layers = 0;
        for (int y = floorY + 1; y < floorY + 1 + maxHeight; y++) {
            List<Cell<W>> layer = new ArrayList<>();
            List<Structure.Flaw> layerFlaws = new ArrayList<>();
            boolean ok = true;
            for (int x = minX; x <= maxX && ok; x++)
                for (int z = minZ; z <= maxZ && ok; z++) {
                    BlockPos in = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(in);
                    if (!state.isAir()) {
                        ok = false;
                        layerFlaws.add(new Structure.Flaw(in, "obstructed"));
                    }
                    // Wall faces are the cells just outside the interior's four sides.
                    if (x == minX)
                        wall(level, new BlockPos(x - 1, y, z), test, layer, layerFlaws);
                    if (x == maxX)
                        wall(level, new BlockPos(x + 1, y, z), test, layer, layerFlaws);
                    if (z == minZ)
                        wall(level, new BlockPos(x, y, z - 1), test, layer, layerFlaws);
                    if (z == maxZ)
                        wall(level, new BlockPos(x, y, z + 1), test, layer, layerFlaws);
                }
            // A layer with any missing wall face ends the box: the top of the wall is where the box stops.
            if (!ok || !layerFlaws.isEmpty()) {
                // A closed box also names the hole that stopped a wall short of the roof (the roof layer's own cells are "obstructed", not holes).
                if (layers == 0 || closedRoof)
                    for (Structure.Flaw f : layerFlaws)
                        if (flaws.size() < MAX_FLAWS && (layers == 0 || !"obstructed".equals(f.what())))
                            flaws.add(f);
                break;
            }
            walls.addAll(layer);
            layers++;
        }
        BlockPos max = new BlockPos(maxX, floorY + Math.max(layers, 1), maxZ);
        int width = maxX - minX + 1, depth = maxZ - minZ + 1;
        boolean sized = width >= minSide && width <= maxSide && depth >= minSide && depth <= maxSide
                && layers >= minHeight && layers <= maxHeight;
        if (!sized && flaws.size() < MAX_FLAWS)
            flaws.add(new Structure.Flaw(start, "box is " + width + "x" + depth + "x" + layers + ", wants "
                    + minSide + " to " + maxSide + " wide and deep and " + minHeight + " to " + maxHeight + " high"));
        if (closedRoof) {
            // Closed top: the layer just above the last wall layer is wall over the whole interior, or the box is not sealed.
            if (layers > 0)
                for (int x = minX; x <= maxX; x++)
                    for (int z = minZ; z <= maxZ; z++)
                        wall(level, new BlockPos(x, floorY + 1 + layers, z), test, walls, flaws);
            if (start.getY() > floorY + layers && flaws.size() < MAX_FLAWS)
                flaws.add(new Structure.Flaw(start, "above the top of the wall"));
            return new Box<>(sized && flaws.isEmpty(), min, max, walls, flaws);
        }
        // Open top: the layer just above the last wall layer must be air over the whole interior.
        boolean open = true;
        if (layers > 0)
            for (int x = minX; x <= maxX && open; x++)
                for (int z = minZ; z <= maxZ && open; z++) {
                    BlockPos above = new BlockPos(x, floorY + 1 + layers, z);
                    if (!level.getBlockState(above).isAir()) {
                        open = false;
                        if (flaws.size() < MAX_FLAWS)
                            flaws.add(new Structure.Flaw(above, "roofed over"));
                    }
                }
        if (start.getY() > floorY + layers && flaws.size() < MAX_FLAWS)
            flaws.add(new Structure.Flaw(start, "above the top of the wall"));
        boolean formed = sized && open && flaws.isEmpty();
        return new Box<>(formed, min, max, walls, flaws);
    }

    private static <W> void wall(Level level, BlockPos pos, WallTest<W> test, List<Cell<W>> into, List<Structure.Flaw> flaws) {
        if (!level.isLoaded(pos)) {
            flaws.add(new Structure.Flaw(pos, "not loaded"));
            return;
        }
        W wall = test.test(level, pos, level.getBlockState(pos));
        if (wall == null) {
            if (flaws.size() < MAX_FLAWS)
                flaws.add(new Structure.Flaw(pos, "not a wall"));
        } else {
            into.add(new Cell<>(pos.immutable(), wall));
        }
    }

    /** Air cells in a straight line from {@code start} (excluding it), up to {@code max}. */
    private static int reach(Level level, BlockPos start, Direction d, int max) {
        int n = 0;
        BlockPos at = start.relative(d);
        while (n < max && level.isLoaded(at) && level.getBlockState(at).isAir()) {
            n++;
            at = at.relative(d);
        }
        return n;
    }
}

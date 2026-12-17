// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.multiblock;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lattice mode: a solid body (cells that touch, not air) with a shell round it, any size, found from a controller set in the shell.
 * Box mode grows a cavity through air; a lattice is full of blocks, so this floods the other way: from the controller's neighbours
 * through every cell the caller calls a lattice cell, takes the bounding box of what it reached, and tests the one-block layer just
 * outside each of the box's six faces with the caller's {@link BoxAssembler.WallTest}. Edges and corners are not tested, and the
 * controller stands in the shell and counts as wall.
 * <p>
 * Never refused, like {@link Structure}: a hole in the shell or a controller off the shell is a flaw and {@code formed} is false, and
 * the lattice found is still returned so the machine runs on what is there.
 * <p>
 * Cost: one scan reads the lattice and the faces, about a thousand block states for a 10-wide body; callers scan on a timer.
 */
public final class LatticeAssembler {

    private static final int MAX_FLAWS = 8;

    /** Whether a cell is part of the body (a fuel channel, a moderator), not shell and not air. */
    public interface CellTest {
        boolean lattice(Level level, BlockPos pos, BlockState state);
    }

    /** {@code min} and {@code max} bound the body (inclusive); {@code holes} counts every missing shell cell, {@code flaws} names the first few. */
    public record Result<W>(boolean formed, BlockPos min, BlockPos max, List<BlockPos> lattice, List<BoxAssembler.Cell<W>> shell,
                            List<Structure.Flaw> flaws, int holes) {
        public boolean contains(BlockPos p) {
            return p.getX() >= min.getX() && p.getX() <= max.getX() && p.getY() >= min.getY() && p.getY() <= max.getY()
                    && p.getZ() >= min.getZ() && p.getZ() <= max.getZ();
        }

        /** Faces of the body on its bounding box: the surface its neutrons, heat or light leave through. */
        public int surface() {
            int w = max.getX() - min.getX() + 1, h = max.getY() - min.getY() + 1, d = max.getZ() - min.getZ() + 1;
            return 2 * (w * h + w * d + h * d);
        }
    }

    private LatticeAssembler() {
    }

    /** Scans from {@code controller}; no cell farther than {@code maxSide} from it on any axis is read. */
    public static <W> Result<W> scan(Level level, BlockPos controller, int maxSide, CellTest cells, BoxAssembler.WallTest<W> wall) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> lattice = new ArrayList<>();
        for (Direction d : Direction.values()) {
            BlockPos n = controller.relative(d);
            if (seen.add(n) && is(level, n, cells))
                queue.add(n);
        }
        int minX = Integer.MAX_VALUE, minY = minX, minZ = minX, maxX = Integer.MIN_VALUE, maxY = maxX, maxZ = maxX;
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            lattice.add(at);
            minX = Math.min(minX, at.getX());
            maxX = Math.max(maxX, at.getX());
            minY = Math.min(minY, at.getY());
            maxY = Math.max(maxY, at.getY());
            minZ = Math.min(minZ, at.getZ());
            maxZ = Math.max(maxZ, at.getZ());
            for (Direction d : Direction.values()) {
                BlockPos n = at.relative(d);
                if (Math.abs(n.getX() - controller.getX()) > maxSide || Math.abs(n.getY() - controller.getY()) > maxSide
                        || Math.abs(n.getZ() - controller.getZ()) > maxSide)
                    continue;
                if (seen.add(n) && is(level, n, cells))
                    queue.add(n);
            }
        }
        if (lattice.isEmpty())
            return new Result<>(false, controller, controller, List.of(), List.of(), List.of(new Structure.Flaw(controller, "no lattice")), 0);
        BlockPos min = new BlockPos(minX, minY, minZ), max = new BlockPos(maxX, maxY, maxZ);
        List<BoxAssembler.Cell<W>> shell = new ArrayList<>();
        List<Structure.Flaw> flaws = new ArrayList<>();
        int[] holes = {0};
        boolean seated = false;
        // Each face layer: the two x faces over the body's y and z, the two y faces over x and z, the two z faces over x and y.
        for (int a = minY; a <= maxY; a++)
            for (int b = minZ; b <= maxZ; b++) {
                seated |= face(level, new BlockPos(minX - 1, a, b), controller, wall, shell, flaws, holes);
                seated |= face(level, new BlockPos(maxX + 1, a, b), controller, wall, shell, flaws, holes);
            }
        for (int a = minX; a <= maxX; a++)
            for (int b = minZ; b <= maxZ; b++) {
                seated |= face(level, new BlockPos(a, minY - 1, b), controller, wall, shell, flaws, holes);
                seated |= face(level, new BlockPos(a, maxY + 1, b), controller, wall, shell, flaws, holes);
            }
        for (int a = minX; a <= maxX; a++)
            for (int b = minY; b <= maxY; b++) {
                seated |= face(level, new BlockPos(a, b, minZ - 1), controller, wall, shell, flaws, holes);
                seated |= face(level, new BlockPos(a, b, maxZ + 1), controller, wall, shell, flaws, holes);
            }
        if (!seated)
            flaws.add(new Structure.Flaw(controller, "controller not in the shell"));
        return new Result<>(seated && holes[0] == 0, min, max, lattice, shell, flaws, holes[0]);
    }

    private static boolean is(Level level, BlockPos pos, CellTest cells) {
        return level.isLoaded(pos) && cells.lattice(level, pos, level.getBlockState(pos));
    }

    /** Tests one shell cell; true if it is the controller itself. */
    private static <W> boolean face(Level level, BlockPos pos, BlockPos controller, BoxAssembler.WallTest<W> test,
                                    List<BoxAssembler.Cell<W>> shell, List<Structure.Flaw> flaws, int[] holes) {
        if (pos.equals(controller))
            return true;
        W w = level.isLoaded(pos) ? test.test(level, pos, level.getBlockState(pos)) : null;
        if (w == null) {
            holes[0]++;
            if (flaws.size() < MAX_FLAWS)
                flaws.add(new Structure.Flaw(pos.immutable(), "not a wall"));
        } else {
            shell.add(new BoxAssembler.Cell<>(pos.immutable(), w));
        }
        return false;
    }
}

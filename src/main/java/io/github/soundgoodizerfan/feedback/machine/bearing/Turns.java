// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.bearing;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import org.jetbrains.annotations.Nullable;

/**
 * The turn a body takes when a bearing puts it back, once: a rotation of the cube as a signed permutation matrix (row i is the axis and sign
 * world axis i comes from), applied to a position about a pivot and to a state's direction and axis properties. A hinge turns {@link #about} its
 * axis by whole quarter turns; any other joint's whole rotation is {@link #snap}ped to the nearest of the 24. Full-size blocks
 * ({@link TurnedTransform}) and finespace voxels ({@code MicroBearings}) both ask here.
 */
public final class Turns {

    private Turns() {
    }

    /** {@code k} quarter turns, right-handed, about {@code axis}. */
    public static int[][] about(Direction.Axis axis, int k) {
        int[][] m = new int[3][3];
        for (int j = 0; j < 3; j++) {
            int x = j == 0 ? 1 : 0, y = j == 1 ? 1 : 0, z = j == 2 ? 1 : 0;
            for (int i = 0; i < k; i++) {
                int t;
                switch (axis) {
                    case X -> { t = y; y = -z; z = t; }
                    case Y -> { t = z; z = -x; x = t; }
                    case Z -> { t = x; x = -y; y = t; }
                }
            }
            m[0][j] = x;
            m[1][j] = y;
            m[2][j] = z;
        }
        return m;
    }

    /**
     * The turn of body {@code s} against {@code parent} (null: the world) as the nearest of the 24
     * cube rotations: a signed permutation matrix, row i the axis and sign that world axis i comes from.
     * A body assembled from rest sits at its parent's pose, so the relative turn is the whole turn.
     */
    public static int[][] snap(ServerSubLevel s, @Nullable ServerSubLevel parent) {
        org.joml.Quaterniond rel = new org.joml.Quaterniond(s.logicalPose().orientation());
        if (parent != null)
            rel = new org.joml.Quaterniond(parent.logicalPose().orientation()).conjugate().mul(rel);
        org.joml.Matrix3d r = new org.joml.Matrix3d().set(rel);
        double[][] a = {{r.m00, r.m10, r.m20}, {r.m01, r.m11, r.m21}, {r.m02, r.m12, r.m22}};
        int[][] m = new int[3][3];
        boolean[] used = new boolean[3];
        for (int i = 0; i < 3; i++) {
            int best = -1;
            for (int j = 0; j < 3; j++)
                if (!used[j] && (best < 0 || Math.abs(a[i][j]) > Math.abs(a[i][best])))
                    best = j;
            used[best] = true;
            m[i][best] = a[i][best] < 0 ? -1 : 1;
        }
        // A reflection is not a turn: flip one row's sign to make the determinant +1.
        int det = m[0][0] * (m[1][1] * m[2][2] - m[1][2] * m[2][1]) - m[0][1] * (m[1][0] * m[2][2] - m[1][2] * m[2][0])
                + m[0][2] * (m[1][0] * m[2][1] - m[1][1] * m[2][0]);
        if (det < 0)
            for (int j = 0; j < 3; j++)
                m[2][j] = -m[2][j];
        return m;
    }

    /** Voxel {@code v} turned about the centre of voxel {@code b} by the rotation {@code m} (rows from {@link #snap}). */
    public static BlockPos turn(BlockPos v, BlockPos b, int[][] m) {
        int x = 2 * (v.getX() - b.getX()), y = 2 * (v.getY() - b.getY()), z = 2 * (v.getZ() - b.getZ());
        int nx = m[0][0] * x + m[0][1] * y + m[0][2] * z, ny = m[1][0] * x + m[1][1] * y + m[1][2] * z, nz = m[2][0] * x + m[2][1] * y + m[2][2] * z;
        return new BlockPos(b.getX() + nx / 2, b.getY() + ny / 2, b.getZ() + nz / 2);
    }

    /** {@code state} turned by {@code m}: its axis and Direction properties. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BlockState turn(BlockState state, int[][] m) {
        for (Property<?> property : state.getProperties()) {
            Object value = state.getValue(property);
            Direction d = value instanceof Direction dir ? dir : value instanceof Direction.Axis a ? Direction.get(Direction.AxisDirection.POSITIVE, a) : null;
            if (d == null)
                continue;
            int x = d.getStepX(), y = d.getStepY(), z = d.getStepZ();
            Direction to = Direction.fromDelta(m[0][0] * x + m[0][1] * y + m[0][2] * z, m[1][0] * x + m[1][1] * y + m[1][2] * z,
                    m[2][0] * x + m[2][1] * y + m[2][2] * z);
            Object turned = to == null ? null : value instanceof Direction ? to : to.getAxis();
            if (turned != null && property.getPossibleValues().contains(turned))
                state = state.setValue((Property) property, (Comparable) turned);
        }
        return state;
    }
}

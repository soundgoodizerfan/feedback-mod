// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import io.github.soundgoodizerfan.feedback.control.data.DataLinkStore;
import io.github.soundgoodizerfan.feedback.machine.bearing.BlockMoves;
import io.github.soundgoodizerfan.feedback.machine.bearing.Joint;
import io.github.soundgoodizerfan.feedback.machine.bearing.JointBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlockEntity;
import io.github.soundgoodizerfan.feedback.vehicle.Superobject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Glue: the weld tool used on a block of one physics body, then on a block of another (or of the world), makes the two
 * one body. The blocks of one move into the other where they stand now, and the emptied body goes.
 * Bearings on the body that goes come along and keep what they hold. shortcut: the two must already be lined up (turned
 * within about 11 degrees of each other), and the body that goes must not be one a bearing holds (the other is taken
 * instead if it is free).
 */
public final class Glue {

    private Glue() {
    }

    /** True if a bearing in some body of the same vehicle holds {@code body}. */
    private static boolean held(ServerLevel level, ServerSubLevel body) {
        for (ServerSubLevel s : Superobject.of(level, body))
            for (Superobject.Hold h : Superobject.holds(level, s))
                if (h.child() == body)
                    return true;
        return false;
    }

    /** Returns {@code joined}, or {@code same}, {@code has_joint}, {@code misaligned} or {@code blocked}. */
    public static String merge(ServerLevel level, BlockPos a, BlockPos b) {
        ServerSubLevel sa = Joint.parentOf(level, a), sb = Joint.parentOf(level, b);
        if (sa == sb)
            return "same";
        // The world, or else the first body, takes the other.
        ServerSubLevel into = sb == null ? null : sa, from = sb == null ? sa : sb;
        // The body that goes is never one a bearing holds (that bearing would lose it): swap if the other is free.
        if (held(level, from) && into != null && !held(level, into)) {
            ServerSubLevel t = into;
            into = from;
            from = t;
        }
        if (held(level, from))
            return "has_joint";
        Quaterniond turn = new Quaterniond(from.logicalPose().orientation());
        if (into != null)
            turn = new Quaterniond(into.logicalPose().orientation()).conjugate().mul(turn);
        if (2 * Math.acos(Math.min(1, Math.abs(turn.w))) > 0.2)
            return "misaligned";
        var box = from.getPlot().getBoundingBox();
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
            if (!level.getBlockState(p).isAir())
                blocks.add(p.immutable());
        if (blocks.isEmpty())
            return "same";
        BlockPos start = blocks.get(0);
        Vector3d where = from.logicalPose().transformPosition(new Vector3d(start.getX() + 0.5, start.getY() + 0.5, start.getZ() + 0.5));
        if (into != null)
            where = into.logicalPose().transformPositionInverse(where, new Vector3d());
        BlockPos to = BlockPos.containing(where.x, where.y, where.z);
        var transform = new SubLevelAssemblyHelper.AssemblyTransform(start, to, 0, Rotation.NONE, level);
        for (BlockPos p : blocks)
            if (!level.getBlockState(transform.apply(p)).canBeReplaced())
                return "blocked";
        Map<BlockPos, BlockPos> moves = new HashMap<>();
        for (BlockPos p : blocks)
            moves.put(p, transform.apply(p));
        DataLinkStore.moved(level, moves);
        BlockMoves.enter();
        try {
            SubLevelAssemblyHelper.moveBlocks(level, transform, blocks);
        } finally {
            BlockMoves.leave();
        }
        // Bearings the body carried keep what they hold: each joint follows its block into the new plot.
        BlockPos delta = to.subtract(start);
        for (BlockPos p : blocks) {
            var put = level.getBlockEntity(transform.apply(p));
            if (put instanceof MicroCellBlockEntity cell) {
                cell.moved(delta);
                cell.retarget(moves);
            } else if (put instanceof RotaryBearingBlockEntity bearing)
                bearing.moved(delta);
            else if (put instanceof JointBlockEntity joint)
                joint.moved(delta);
            else if (put instanceof PulleyBlockEntity pulley)
                pulley.retarget(moves);
        }
        from.getPlot().destroyAllBlocks();
        ServerSubLevelContainer.getContainer(level).removeSubLevel(from, SubLevelRemovalReason.REMOVED);
        return "joined";
    }
}

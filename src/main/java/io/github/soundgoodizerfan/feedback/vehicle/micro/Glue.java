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
 * instead if it is free); a body a bearing holds goes into a body, never into the world, and the bearing then holds that body.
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

    /** Whether {@code src}'s voxels can join {@code dst}: none shared, and nothing in {@code src} that is more than a voxel (a machine, belt, spring or bearing). */
    private static boolean mergeable(MicroCellBlockEntity src, MicroCellBlockEntity dst) {
        if (src.hasHosted() || src.holdsBearing() || !src.springEnds().isEmpty())
            return false;
        for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++)
            if (src.get(i) != null && (dst.get(i) != null || src.belt(i) != null))
                return false;
        return true;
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
        // A body a bearing holds can still be welded into another body: the bearing then holds that one. Not into the world, and not
        // into the very body the bearing stands in (it would hold its own housing).
        List<Superobject.Hold> holding = new ArrayList<>();
        if (held(level, from)) {
            if (into == null)
                return "has_joint";
            for (ServerSubLevel s : Superobject.of(level, from))
                for (Superobject.Hold h : Superobject.holds(level, s))
                    if (h.child() == from) {
                        if (s == into)
                            return "has_joint";
                        holding.add(h);
                    }
        }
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
        // A micro cell landing on a micro cell is not in the way if their voxels do not overlap: the voxels join the cell that is there.
        List<BlockPos> merged = new ArrayList<>();
        for (BlockPos p : blocks)
            if (!level.getBlockState(transform.apply(p)).canBeReplaced()) {
                if (level.getBlockEntity(p) instanceof MicroCellBlockEntity src && level.getBlockEntity(transform.apply(p)) instanceof MicroCellBlockEntity dst
                        && mergeable(src, dst)) {
                    merged.add(p);
                    continue;
                }
                org.slf4j.LoggerFactory.getLogger("feedback.glue").info("[feedback] glue blocked: {} ({}) would land on {} ({}); moving {} blocks, offset {}, into {}",
                        p, level.getBlockState(p), transform.apply(p), level.getBlockState(transform.apply(p)), blocks.size(), to.subtract(start), into == null ? "world" : into.getUniqueId());
                return "blocked";
            }
        List<BlockPos> moving = new ArrayList<>(blocks);
        moving.removeAll(merged);
        Map<BlockPos, BlockPos> moves = new HashMap<>();
        for (BlockPos p : blocks)
            moves.put(p, transform.apply(p));
        DataLinkStore.moved(level, moves);
        BlockMoves.enter();
        try {
            if (!moving.isEmpty())
                SubLevelAssemblyHelper.moveBlocks(level, transform, moving);
        } finally {
            BlockMoves.leave();
        }
        for (BlockPos p : merged) {
            var src = (MicroCellBlockEntity) level.getBlockEntity(p);
            var dst = (MicroCellBlockEntity) level.getBlockEntity(transform.apply(p));
            for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++) {
                if (src.get(i) == null)
                    continue;
                dst.set(i, src.get(i));
                dst.setSkin(i, src.skin(i));
                dst.setOrder(i, src.order(i));
                dst.setWeld(i, src.weld(i));
            }
            dst.commit();
        }
        // Bearings that held the body now hold the one it went into.
        for (Superobject.Hold h : holding) {
            h.joint().retarget(into.getUniqueId(), to.subtract(start));
            if (level.getBlockEntity(h.pos()) != null)
                level.getBlockEntity(h.pos()).setChanged();
        }
        // Bearings the body carried keep what they hold: each joint follows its block into the new plot.
        BlockPos delta = to.subtract(start);
        for (BlockPos p : moving) {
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

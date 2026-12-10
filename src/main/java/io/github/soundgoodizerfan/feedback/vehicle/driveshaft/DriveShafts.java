// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.driveshaft;

import io.github.soundgoodizerfan.feedback.core.rotation.Rotatable;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNetworks;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPropagator;
import io.github.soundgoodizerfan.feedback.machine.bearing.Joint;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;
import io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What a drive shaft does, for a Drive Joint block and for a Drive Joint voxel alike: the owner end (the one clicked first, which
 * holds the rod) publishes a {@link RotationNetworks.Link} to the far end, 1:1 with the sign the two shafts' directions give, and
 * the rod comes off when it is stretched past {@link #LIMIT}. Rotation only: it never pulls on either body.
 */
public final class DriveShafts {

    /** Longest a rod is fitted, anchor to anchor, in blocks; and how far a fitted one may be stretched before it comes off. */
    public static final double REACH = 8, LIMIT = 10;

    /** Who owns a micro voxel's link in {@link RotationNetworks}: the cell and the voxel. */
    public record MicroOwner(BlockPos cell, int index) {
    }

    /** The link an owner end has published now. */
    public static final class Published {
        private RotationNetworks.Link link;
    }

    private static final Map<SpringEnd, Published> MICRO = Collections.synchronizedMap(new WeakHashMap<>());

    private DriveShafts() {
    }

    /** A rod end resolved to the member it turns: the block, or a voxel of the cell at that position. */
    private record Ref(BlockPos pos, int index, BlockState state) {
    }

    @Nullable
    private static Ref ref(SpringEnd.Host host) {
        if (host instanceof DriveJointBlockEntity joint)
            return new Ref(joint.getBlockPos(), -1, joint.getBlockState());
        if (host instanceof MicroCellBlockEntity.SpringHost voxel) {
            BlockState state = voxel.cell().get(voxel.index());
            return state != null && state.getBlock() instanceof DriveJointBlock ? new Ref(voxel.cell().getBlockPos(), voxel.index(), state) : null;
        }
        return null;
    }

    /** The positive sense of the end's turn (RPM is read about it) in the world now. */
    private static Vector3d worldAxis(ServerLevel server, Ref end) {
        var axis = ((Rotatable) end.state.getBlock()).getRotationAxis(end.state);
        Vector3d v = new Vector3d(axis == net.minecraft.core.Direction.Axis.X ? 1 : 0, axis == net.minecraft.core.Direction.Axis.Y ? 1 : 0,
                axis == net.minecraft.core.Direction.Axis.Z ? 1 : 0);
        var body = Joint.parentOf(server, end.pos);
        return body == null ? v : body.logicalPose().transformNormal(v);
    }

    /** Why a rod cannot run between {@code a} and {@code b} as they stand ("too_far"), or null if it can. Any straight line will do. */
    public static String problem(ServerLevel server, SpringEnd a, SpringEnd b, double reach) {
        return a.worldAnchor(server).distance(b.worldAnchor(server)) > reach ? "too_far" : null;
    }

    /**
     * Speed of the far end over this one. The rod turns about its own line, so each end's turn counts with or against it by whether
     * its positive sense runs along the rod: 1 when both do or neither does, else -1.
     */
    private static float ratio(ServerLevel server, SpringEnd end, Ref a, SpringEnd far, Ref b) {
        Vector3d rod = far.worldAnchor(server).sub(end.worldAnchor(server));
        return (worldAxis(server, a).dot(rod) < 0 ? -1f : 1f) * (worldAxis(server, b).dot(rod) < 0 ? -1f : 1f);
    }

    /** One game tick of an owner end {@code end}: publish its link, withdraw it, or let the rod come off. {@code owner} keys the link. */
    public static void tick(ServerLevel server, SpringEnd end, Object owner, Published published) {
        SpringEnd far = end.spring().isEmpty() ? null : end.other();
        Ref a = ref(end.host()), b = far == null ? null : ref(far.host());
        if (a == null || b == null || !server.isLoaded(b.pos)) {
            publish(server, owner, published, null);
            return;
        }
        if (problem(server, end, far, LIMIT) != null) {
            publish(server, owner, published, null);
            Block.popResource(server, a.pos, end.unfit());
            server.playSound(null, a.pos, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1f, 0.8f);
            return;
        }
        publish(server, owner, published, new RotationNetworks.Link(a.pos, b.pos, ratio(server, end, a, far, b), a.index, b.index));
    }

    /** The published state of a micro voxel's end, with the link taken back if its cell goes. */
    public static void tickMicro(ServerLevel server, MicroCellBlockEntity cell, int index, SpringEnd end) {
        Published published = MICRO.computeIfAbsent(end, e -> new Published());
        MicroOwner owner = new MicroOwner(cell.getBlockPos(), index);
        end.onUnload(() -> withdraw(server, owner, published, false));
        tick(server, end, owner, published);
    }

    private static void publish(Level level, Object owner, Published published, @Nullable RotationNetworks.Link next) {
        if (java.util.Objects.equals(next, published.link))
            return;
        published.link = next;
        for (BlockPos touched : RotationNetworks.of(level).setLinks(owner, next == null ? List.of() : List.of(next)))
            RotationPropagator.rebuildFrom(level, touched);
    }

    /** Takes the owner's link back. Rebuilds the runs it joined only when told to: not on an unload, which must not load chunks. */
    public static void withdraw(Level level, Object owner, Published published, boolean rebuild) {
        if (published.link == null)
            return;
        published.link = null;
        var touched = RotationNetworks.of(level).setLinks(owner, List.of());
        if (rebuild)
            for (BlockPos pos : touched)
                RotationPropagator.rebuildFrom(level, pos);
    }
}

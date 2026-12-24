// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.data;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.fitting.Fittable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

/**
 * Something that can be linked to another one, invisibly, with the data connector -- no cable
 * block, nothing in the world but the two endpoints. Philosophy's own §"how data gets to the
 * controller" already committed to no wire being a real thing in the world; this is that
 * paragraph, typed.
 *
 * <h2>Read from MrCrayfish's Furniture Mod: Refurbished (MIT), and what changed</h2>
 * {@code IElectricityNode} is the shape this is adapted from: a capability the holder implements,
 * a set of connections it owns, default connect/disconnect/search methods. Left behind
 * deliberately: {@code isSourceNode}/power/overload -- a data link never carries current, it just
 * lets a reading be asked for, so there is no "powered" state and nothing to overload. Also left
 * behind: its electricity-specific rendering. The visible-with-tool-in-hand overlay is built,
 * from the same mod's 1.21.1 branch -- {@code client/DataNodeRenderer} queues draws that
 * {@code DeferredDataRenderer} flushes into the entity-outline target once a frame.
 * <p>
 * Widened from the original: a node's identity is {@link #getNodePos()} <em>and</em>
 * {@link #getNodeSide()}, not position alone, because a {@link Fittable} holder can carry several
 * sensor fittings -- one per side -- each its own node. An unsided node (a controller) answers
 * {@code null} for its side.
 */
public interface DataNode {

    BlockPos getNodePos();

    @Nullable
    Direction getNodeSide();

    Level getNodeLevel();

    /** The block entity that carries this node; null only for a mounted instrument on a block with none. */
    BlockEntity getNodeOwner();

    /** The other ends this node is linked to: held, saved and synced by {@link DataLinkStore}, never by the block. */
    default Set<DataNodeRef> getNodeLinks() {
        return DataLinkStore.linksOf(getNodeLevel(), getNodeRef());
    }

    /** Records that this node's links changed: saved, and sent to the players watching it. */
    default void linksChanged() {
        DataLinkStore.changed(getNodeLevel(), getNodeRef());
    }

    /**
     * What this node is and offers: its kinds, the signals it reads, whether it can be driven. Override to
     * declare directly; the default reads the block's {@code data_kind/} tags and the interfaces it implements.
     */
    default DataSpec dataSpec() {
        return DataSpec.derive(this);
    }

    /** This node's reading of {@code signal} (on {@code channel}, for a node with several); by default what its interfaces offer. */
    default float readSignal(net.minecraft.resources.ResourceLocation signal, int channel) {
        return DataSpec.readDerived(this, signal, channel);
    }

    /**
     * A reading that is words, not a number (a name on one of this node's lines), asked by a program as {@code device.method(channel)}.
     * Null when this node has none by that name or channel; a node with only numbers never overrides it.
     */
    @Nullable
    default String readText(String method, int channel) {
        return null;
    }

    /**
     * A card drives this node with a Boolean or a Float on {@code channel}. Returns 1 if it just switched on, -1 if it
     * just switched off, 0 otherwise (the Computer's console prints the change).
     */
    default int writeSignal(int channel, Object value) {
        return DataSpec.writeDerived(this, channel, value);
    }

    default DataNodeRef getNodeRef() {
        // A machine hosted in a finespace cell stands at the cell's position; its voxel is what tells it from the cell's other hosted nodes.
        BlockEntity owner = getNodeOwner();
        if (owner != null && getNodeSide() == null && owner.getLevel() != null
                && owner.getLevel().getBlockEntity(getNodePos()) instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell
                && cell != owner) {
            int voxel = cell.voxelOf(owner);
            if (voxel >= 0)
                return new DataNodeRef(getNodePos(), null, voxel);
        }
        return new DataNodeRef(getNodePos(), getNodeSide());
    }

    /**
     * A small box, block-relative, marking where this node sits for the connector's visual --
     * centred for an unsided node, pulled toward the face for a sided one. Read from MrCrayfish's
     * Furniture Mod: Refurbished's {@code IModuleNode.DEFAULT_NODE_BOX}, the same small
     * center-cube shape.
     */
    default AABB getNodeBox() {
        return boxFor(getNodeSide());
    }

    /** Shared by {@link #getNodeBox()} and anything drawing a link to an unresolved reference. */
    static AABB boxFor(@Nullable Direction side) {
        AABB center = new AABB(0.375, 0.375, 0.375, 0.625, 0.625, 0.625);
        if (side == null)
            return center;
        double reach = 0.375;
        return center.move(side.getStepX() * reach, side.getStepY() * reach, side.getStepZ() * reach);
    }

    default boolean isNodeValid() {
        return !getNodeOwner().isRemoved();
    }

    /**
     * A small fixed cap on fan-out. Not tuned to anything yet -- move it to {@code FTuning} the
     * day a real number matters to a player.
     */
    default int getMaxNodeLinks() {
        return 4;
    }

    default boolean canLinkTo(DataNode other) {
        return this != other && isNodeValid() && other.isNodeValid()
                && getNodeLinks().size() < getMaxNodeLinks()
                && other.getNodeLinks().size() < other.getMaxNodeLinks()
                && !getNodeLinks().contains(other.getNodeRef());
    }

    default boolean linkTo(DataNode other) {
        pruneNodeLinks();
        other.pruneNodeLinks();
        if (!canLinkTo(other))
            return false;
        getNodeLinks().add(other.getNodeRef());
        other.getNodeLinks().add(this.getNodeRef());
        linksChanged();
        other.linksChanged();
        return true;
    }

    default void unlink(DataNodeRef ref) {
        if (getNodeLinks().remove(ref)) {
            DataLinkStore.forgetColor(getNodeLevel(), getNodeRef(), ref);
            linksChanged();
        }
    }

    /** Forgets links whose far end is gone, so dead links stop counting against the cap.
     * An end in an unloaded chunk is kept -- it may well still exist. */
    default void pruneNodeLinks() {
        Level level = getNodeLevel();
        if (level != null && getNodeLinks().removeIf(ref -> level.isLoaded(ref.pos()) && resolve(level, ref).isEmpty()))
            linksChanged();
    }

    /** This node is going away: take it off every loaded far end, then forget them all. */
    default void unlinkAll() {
        Level level = getNodeLevel();
        if (level != null)
            for (DataNodeRef ref : getNodeLinks())
                resolve(level, ref).ifPresent(other -> other.unlink(getNodeRef()));
        getNodeLinks().clear();
        linksChanged();
    }

    /**
     * Resolves a reference back to a live node, the same re-derive-don't-cache trade
     * {@code ThermalBody} makes for a workpiece's temperature. An unsided reference must land on
     * a block entity that is itself a {@code DataNode}; a sided one must land on a
     * {@link Fittable} holder carrying a {@code DataNode}-shaped fitting (a {@code SensorFitting})
     * on that exact side.
     */
    static Optional<DataNode> resolve(Level level, DataNodeRef ref) {
        return Optional.ofNullable(resolveOrNull(level, ref));
    }

    /** {@link #resolve} without the {@link Optional}, for per-tick callers that must not allocate. */
    @Nullable
    static DataNode resolveOrNull(Level level, DataNodeRef ref) {
        // Never load a chunk to answer: getBlockEntity on an unloaded position would.
        if (!level.isLoaded(ref.pos()))
            return null;
        // A mounted instrument is the node of its face, whatever the block under it is.
        if (ref.side() != null) {
            var mounted = io.github.soundgoodizerfan.feedback.fitting.mount.InstrumentStore.get(level, ref.pos(), ref.side());
            if (mounted != null)
                return mounted;
        }
        BlockEntity be = level.getBlockEntity(ref.pos());
        if (be == null)
            return null;
        if (ref.isVoxel())
        {
            if (!(be instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell))
                return null;
            DataNode voxelNode = cell.nodeFor(ref.voxel());
            return voxelNode != null ? voxelNode : cell.hosted(ref.voxel()) instanceof DataNode hosted ? hosted : null;
        }
        if (ref.side() == null)
            return be instanceof DataNode node ? node : null;
        if (be instanceof Fittable fittable && fittable.getSidedFitting(ref.side()) instanceof DataNode node)
            return node;
        return null;
    }
}

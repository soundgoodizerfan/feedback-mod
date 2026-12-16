// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.pulley;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroBelts;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Select-then-connect, server-side -- the same shape {@code control.data.DataLinkManager} already
 * uses for the data connector, applied to a belt instead. No cable entity, no in-world belt block;
 * a belt is two pulleys that know each other's position, exactly the way a data link is two nodes
 * that know each other's reference.
 */
public final class BeltLinkManager {

    private static final BeltLinkManager INSTANCE = new BeltLinkManager();

    public static BeltLinkManager get() {
        return INSTANCE;
    }

    /** A pulley a player has selected: the dimension and where it is (a pulley block, or a pulley voxel of a cell). */
    private record Pending(net.minecraft.resources.ResourceKey<Level> dimension, PortAddress at) {
    }

    private final Map<UUID, Pending> pending = new HashMap<>();

    private BeltLinkManager() {
    }

    /** Called server-side when a player right-clicks a pulley block with a Belt in hand. */
    public void onPulleyInteract(Player player, Level level, PulleyBlockEntity pulley) {
        select(player, level, PortAddress.block(pulley.getBlockPos()),
                level.getBlockState(pulley.getBlockPos()).getBlock().getName(), pulley.getBlockPos());
    }

    /**
     * A Belt used on the pulley at {@code here}, a block or a voxel alike: the first click selects it, the second links the two, whatever
     * sizes they are. {@code line} is where the selection line is drawn from, or null (a voxel's cell sits in its body's plot: no line).
     */
    public void select(Player player, Level level, PortAddress here, Component name, @org.jetbrains.annotations.Nullable BlockPos line) {
        Pending first = pending.remove(player.getUUID());
        if (first == null || first.at().equals(here) && first.dimension() == level.dimension()) {
            pending.put(player.getUUID(), new Pending(level.dimension(), here));
            io.github.soundgoodizerfan.feedback.net.AimPayloads.linkFrom(player, line, name);
            return;
        }
        // A selection made in another dimension would otherwise resolve at the same coordinates here.
        boolean ok = first.dimension() == level.dimension() && level.isLoaded(first.at().pos()) && link(level, first.at(), here);
        io.github.soundgoodizerfan.feedback.net.AimPayloads.linkDone(player);
        player.displayClientMessage(Component.translatable(ok ? "feedback.belt.linked" : "feedback.belt.failed"), true);
    }

    private static boolean link(Level level, PortAddress a, PortAddress b) {
        var ea = level.getBlockEntity(a.pos());
        var eb = level.getBlockEntity(b.pos());
        if (a.isVoxel() && b.isVoxel())
            return ea instanceof MicroCellBlockEntity ca && eb instanceof MicroCellBlockEntity cb && MicroBelts.link(ca, a.voxel(), cb, b.voxel());
        if (a.isVoxel())
            return eb instanceof PulleyBlockEntity pb && ea instanceof MicroCellBlockEntity ca && pb.linkMicro(ca, a.voxel());
        if (b.isVoxel())
            return ea instanceof PulleyBlockEntity pa && eb instanceof MicroCellBlockEntity cb && pa.linkMicro(cb, b.voxel());
        return ea instanceof PulleyBlockEntity pa && eb instanceof PulleyBlockEntity pb && pa.linkBelt(pb);
    }

    /** Drops a player's half-made belt so it cannot outlive the session. */
    public void clear(Player player) {
        pending.remove(player.getUUID());
    }
}

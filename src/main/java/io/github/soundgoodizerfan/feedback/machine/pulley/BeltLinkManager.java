// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.pulley;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;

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

    /**
     * Called server-side when a player right-clicks a pulley with a Belt in hand, a block or a voxel of a finespace cell alike: the first click
     * selects it, the second links the two, whatever sizes they are.
     */
    public void onPulleyInteract(Player player, Level level, PulleyBlockEntity pulley) {
        PortAddress here = pulley.address();
        Pending first = pending.remove(player.getUUID());
        if (first == null || first.at().equals(here) && first.dimension() == level.dimension()) {
            pending.put(player.getUUID(), new Pending(level.dimension(), here));
            // A voxel's cell sits in its body's plot: no line to draw from it.
            io.github.soundgoodizerfan.feedback.net.AimPayloads.linkFrom(player, pulley.isFine() ? null : pulley.getBlockPos(), pulley.getBlockState().getBlock().getName());
            return;
        }
        // A selection made in another dimension would otherwise resolve at the same coordinates here.
        PulleyBlockEntity from = first.dimension() == level.dimension() ? PulleyBlockEntity.at(level, first.at()) : null;
        boolean ok = from != null && from.linkBelt(pulley);
        io.github.soundgoodizerfan.feedback.net.AimPayloads.linkDone(player);
        player.displayClientMessage(Component.translatable(ok ? "feedback.belt.linked" : "feedback.belt.failed"), true);
    }

    /** Drops a player's half-made belt so it cannot outlive the session. */
    public void clear(Player player) {
        pending.remove(player.getUUID());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A suspension spring between two micro voxels: use a metal coil spring on one voxel, then on another. Use it again on a
 * voxel that holds one to take it back. The spring itself is the same as between Spring Mounts ({@link SpringEnd}).
 */
public final class MicroSprings {

    /** Longest a spring is fitted, voxel centre to voxel centre, in blocks. */
    private static final double REACH = 8;

    private record Pending(GlobalPos cell, int index) {
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private MicroSprings() {
    }

    public static void use(Player player, MicroCellBlockEntity cell, int index, ItemStack coil) {
        ServerLevel level = (ServerLevel) cell.getLevel();
        String result = pick(level, player, cell, index, coil);
        if (result != null)
            player.displayClientMessage(Component.translatable("message.feedback.spring." + result), true);
    }

    private static String pick(ServerLevel level, Player player, MicroCellBlockEntity cell, int index, ItemStack coil) {
        var here = cell.springEnd(index, false);
        if (here != null && !here.free()) {
            // A used end: the spring comes back.
            ItemStack spring = here.unfit();
            if (!spring.isEmpty() && !player.isCreative() && !player.getInventory().add(spring))
                player.drop(spring, false);
            return null;
        }
        Pending first = PENDING.remove(player.getUUID());
        if (first == null || first.cell().dimension() != level.dimension() || !level.isLoaded(first.cell().pos())
                || first.cell().pos().equals(cell.getBlockPos()) && first.index() == index
                || !(level.getBlockEntity(first.cell().pos()) instanceof MicroCellBlockEntity start)
                || start.get(first.index()) == null || start.springEnd(first.index(), false) != null && !start.springEnd(first.index(), false).free()) {
            PENDING.put(player.getUUID(), new Pending(GlobalPos.of(level.dimension(), cell.getBlockPos()), index));
            return "first";
        }
        SpringEnd a = start.springEnd(first.index(), true), b = cell.springEnd(index, true);
        double length = a.worldAnchor(level).distance(b.worldAnchor(level));
        if (length > REACH)
            return "too_far";
        a.fit(b, coil, length);
        if (!player.isCreative())
            coil.shrink(1);
        return "fitted";
    }
}

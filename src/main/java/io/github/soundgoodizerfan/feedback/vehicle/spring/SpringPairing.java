// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.spring;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

/**
 * Fitting a coil spring between two ends, once, for a Spring Mount block and a voxel of a finespace cell alike: use a coil on one end, then on
 * another; use it on an end that holds one to take that back. An end is named by its {@link PortAddress}: a mount is the whole block, a voxel is
 * its index in its cell. The spring itself is {@link SpringEnd}.
 */
public final class SpringPairing {

    /** Longest a spring is fitted, end to end, in blocks. */
    private static final double REACH = 8;

    /** What is being fitted: a coil spring between spring ends, or a metal rod between drive joints. The messages are the kind's. */
    public enum Kind {
        SPRING("spring"), ROD("drive_shaft");

        private final String messages;

        Kind(String messages) {
            this.messages = messages;
        }
    }

    private record Pending(ResourceKey<Level> dimension, PortAddress at) {
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private SpringPairing() {
    }

    /** A coil used on the end at {@code at}: the message is shown to the player. */
    public static void use(Player player, ServerLevel level, PortAddress at, ItemStack coil, Kind kind) {
        String result = pick(level, player, at, coil, kind);
        if (result != null)
            player.displayClientMessage(Component.translatable("message.feedback." + kind.messages + "." + result), true);
    }

    /**
     * The end of {@code kind} at {@code at}: a spring's is a Spring Mount's, or any voxel's own end (made if {@code make}); a rod's is a Drive
     * Joint's, a block or one hosted in a voxel. Null for none (or an unloaded place).
     */
    @Nullable
    public static SpringEnd endAt(Level level, PortAddress at, boolean make, Kind kind) {
        if (!level.isLoaded(at.pos()))
            return null;
        var be = level.getBlockEntity(at.pos());
        if (kind == Kind.ROD) {
            var joint = at.isVoxel() ? be instanceof MicroCellBlockEntity cell ? cell.hosted(at.voxel()) : null : be;
            return joint instanceof io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveJointBlockEntity drive ? drive.end() : null;
        }
        if (at.isVoxel())
            return be instanceof MicroCellBlockEntity cell && cell.get(at.voxel()) != null ? cell.springEnd(at.voxel(), make) : null;
        return be instanceof SpringMountBlockEntity mount ? mount.end() : null;
    }

    /** A used end's spring comes back to the player. */
    public static void takeBack(Player player, SpringEnd end) {
        ItemStack spring = end.unfit();
        if (!spring.isEmpty() && !player.isCreative() && !player.getInventory().add(spring))
            player.drop(spring, false);
    }

    @Nullable
    private static String pick(ServerLevel level, Player player, PortAddress at, ItemStack coil, Kind kind) {
        SpringEnd here = endAt(level, at, false, kind);
        if (here != null && !here.free()) {
            takeBack(player, here);
            return null;
        }
        Pending first = PENDING.remove(player.getUUID());
        SpringEnd start = first == null || first.dimension() != level.dimension() || first.at().equals(at) ? null : endAt(level, first.at(), true, kind);
        if (start == null || !start.free()) {
            PENDING.put(player.getUUID(), new Pending(level.dimension(), at));
            return "first";
        }
        SpringEnd a = start, b = endAt(level, at, true, kind);
        if (b == null)
            return "first";
        double length = a.worldAnchor(level).distance(b.worldAnchor(level));
        if (length > REACH)
            return "too_far";
        a.fit(b, coil, length);
        if (!player.isCreative())
            coil.shrink(1);
        return "fitted";
    }
}

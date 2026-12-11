// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.driveshaft;

import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A drive shaft between two Drive Joint voxels: use a metal rod on one voxel, then on another. Use a rod again on a voxel that
 * holds one to take it back. The shaft itself is the one between Drive Joint blocks ({@link DriveShafts}); this is the picking,
 * as {@code MicroSprings} is for springs. A voxel joint pairs with another voxel joint, not with a Drive Joint block.
 */
public final class MicroDriveShafts {

    private record Pending(GlobalPos cell, int index) {
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private MicroDriveShafts() {
    }

    public static void use(Player player, MicroCellBlockEntity cell, int index, ItemStack rod) {
        String result = pick((ServerLevel) cell.getLevel(), player, cell, index, rod);
        if (result != null)
            player.displayClientMessage(Component.translatable("message.feedback.drive_shaft." + result), true);
    }

    private static boolean joint(MicroCellBlockEntity cell, int index) {
        return cell.get(index) != null && cell.get(index).getBlock() instanceof DriveJointBlock;
    }

    private static String pick(ServerLevel level, Player player, MicroCellBlockEntity cell, int index, ItemStack rod) {
        var here = cell.springEnd(index, false);
        if (here != null && !here.free()) {
            // A used end: the rod comes back.
            ItemStack back = here.unfit();
            if (!back.isEmpty() && !player.isCreative() && !player.getInventory().add(back))
                player.drop(back, false);
            return null;
        }
        Pending first = PENDING.remove(player.getUUID());
        if (first == null || first.cell().dimension() != level.dimension() || !level.isLoaded(first.cell().pos())
                || first.cell().pos().equals(cell.getBlockPos()) && first.index() == index
                || !(level.getBlockEntity(first.cell().pos()) instanceof MicroCellBlockEntity start)
                || !joint(start, first.index()) || start.springEnd(first.index(), false) != null && !start.springEnd(first.index(), false).free()) {
            PENDING.put(player.getUUID(), new Pending(GlobalPos.of(level.dimension(), cell.getBlockPos()), index));
            return "first";
        }
        var a = start.springEnd(first.index(), true);
        var b = cell.springEnd(index, true);
        String problem = DriveShafts.problem(level, a, b, DriveShafts.REACH);
        if (problem != null)
            return problem;
        a.fit(b, rod, a.worldAnchor(level).distance(b.worldAnchor(level)));
        if (!player.isCreative())
            rod.shrink(1);
        return "fitted";
    }
}

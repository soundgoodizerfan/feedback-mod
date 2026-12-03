// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.github.soundgoodizerfan.feedback.machine.bearing.JointBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.bearing.JointPart;
import io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlockEntity;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroBearings;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.HashSet;
import java.util.Set;

/**
 * The order bearings were assembled in, remembered by each bearing (a stamp, 0 for never) so a Lift that puts a vehicle
 * back together can assemble the same joints in the same order, inner ones first. A stamp is kept when the Lift lowers a
 * vehicle, and cleared when a player puts a bearing back by hand.
 */
public final class AssemblyOrder {

    /** True while the Lift unwinds a vehicle: the bearings it puts back keep their stamps. */
    public static boolean keeping;
    private static long last;

    private AssemblyOrder() {
    }

    /** A stamp later than every one given before. */
    public static synchronized long next() {
        return last = Math.max(last + 1, System.currentTimeMillis());
    }

    /** Assembles every stamped bearing in the vehicle {@code root} is part of that is still put back, earliest first. Returns how many it assembled. */
    public static int reassemble(ServerLevel level, ServerSubLevel root) {
        Set<Long> tried = new HashSet<>();
        int made = 0;
        for (int guard = 0; guard < 256; guard++) {
            long best = Long.MAX_VALUE;
            Runnable[] go = new Runnable[1];
            String[] result = new String[1];
            for (ServerSubLevel s : Superobject.of(level, root)) {
                var box = s.getPlot().getBoundingBox();
                for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                    var be = level.getBlockEntity(p);
                    BlockPos at = p.immutable();
                    if (be instanceof MicroCellBlockEntity cell) {
                        for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++) {
                            long o = cell.order(i);
                            if (o > 0 && o < best && !tried.contains(o) && cell.bearing(i) == null && cell.get(i) != null
                                    && cell.get(i).getBlock() instanceof JointPart) {
                                best = o;
                                int index = i;
                                go[0] = () -> result[0] = MicroBearings.toggle(level, at, index);
                            }
                        }
                    } else if (be instanceof RotaryBearingBlockEntity b && b.order() > 0 && b.order() < best && !tried.contains(b.order()) && b.joint() == null) {
                        best = b.order();
                        go[0] = () -> result[0] = b.toggle(level);
                    } else if (be instanceof JointBlockEntity j && j.order() > 0 && j.order() < best && !tried.contains(j.order()) && j.joint() == null) {
                        best = j.order();
                        go[0] = () -> result[0] = j.toggle(level);
                    }
                }
            }
            if (go[0] == null)
                break;
            tried.add(best);
            go[0].run();
            if ("assembled".equals(result[0]))
                made++;
        }
        return made;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.occultism;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;

/**
 * Reads how full an Occultism storage actuator (or an accessor or stabilizer proxy that links to one) is, when Occultism is installed, and
 * reads 0 when not. It counts only: never which item is held.
 *
 * <p>Occultism's {@code IStorageController} and {@code IStorageControllerProxy} are public API (MIT code, read at {@code version/1.21.1},
 * commit {@code 1ff75fa}), but Feedback takes no compile dependency: the two method names {@code getUsedItemTypes} and
 * {@code getMaxItemTypes}, and {@code getLinkedStorageController} on a proxy, are looked up by reflection on the block entity beside the
 * Matrix Tally. The total item count is a protected field of the controller ({@code usedTotalItemCount}, {@code maxTotalItemCount}) with no
 * getter, so it is read as a field; if a version stops having it that channel reads 0. Taken: those names. Rejected: its type-count model of
 * storage as a template for the Warehouse, any code, any asset.
 */
public final class OccultismStorage {

    private OccultismStorage() {
    }

    /** Share of item types used (0 to 1) of the actuator against {@code pos}'s neighbours' storage, 0 when there is none. */
    public static float typeShare(Level level, BlockPos pos) {
        return share(controller(level, pos), "getUsedItemTypes", "getMaxItemTypes", false);
    }

    /** Share of total item capacity used (0 to 1), 0 when there is none or the version does not say. */
    public static float countShare(Level level, BlockPos pos) {
        return share(controller(level, pos), "usedTotalItemCount", "maxTotalItemCount", true);
    }

    private static Object controller(Level level, BlockPos pos) {
        if (level == null || !ModList.get().isLoaded("occultism"))
            return null;
        // The block itself first (an instrument on the actuator), then its neighbours.
        for (int i = -1; i < 6; i++) {
            BlockEntity be = level.getBlockEntity(i < 0 ? pos : pos.relative(net.minecraft.core.Direction.from3DDataValue(i)));
            if (be == null)
                continue;
            Object c = be;
            try {
                Method link = find(be.getClass(), "getLinkedStorageController");
                if (link != null)
                    c = link.invoke(be);
            } catch (ReflectiveOperationException | RuntimeException e) {
                Feedback.LOGGER.debug("occultism: no linked controller on {}", be, e);
                continue;
            }
            if (c != null && (find(c.getClass(), "getUsedItemTypes") != null))
                return c;
        }
        return null;
    }

    private static float share(Object c, String used, String max, boolean fields) {
        if (c == null)
            return 0f;
        try {
            double u = fields ? field(c, used) : ((Number) find(c.getClass(), used).invoke(c)).doubleValue();
            double m = fields ? field(c, max) : ((Number) find(c.getClass(), max).invoke(c)).doubleValue();
            return m <= 0 ? 0f : (float) Math.min(1.0, Math.max(0.0, u / m));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Feedback.LOGGER.debug("occultism: storage read failed on {}", c.getClass(), e);
            return 0f;
        }
    }

    private static Method find(Class<?> type, String name) {
        for (Class<?> k = type; k != null; k = k.getSuperclass())
            for (Method m : k.getDeclaredMethods())
                if (m.getName().equals(name) && m.getParameterCount() == 0) {
                    m.setAccessible(true);
                    return m;
                }
        return null;
    }

    private static double field(Object o, String name) throws ReflectiveOperationException {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            for (Field f : k.getDeclaredFields())
                if (f.getName().equals(name)) {
                    f.setAccessible(true);
                    return ((Number) f.get(o)).doubleValue();
                }
        throw new NoSuchFieldException(name);
    }
}

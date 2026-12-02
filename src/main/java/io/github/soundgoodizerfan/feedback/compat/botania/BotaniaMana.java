// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.botania;

import java.lang.reflect.Method;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;

/**
 * Reads and draws mana from Botania's mana pools when it is installed, and reads 0 and moves nothing when not.
 *
 * <p>Botania's {@code api.mana.ManaPool} (extends {@code ManaReceiver}) is public API, but Feedback takes no compile dependency and calls
 * no Botania class by type: the pool block entity is recognised by implementing an interface named
 * {@code org.violetmoon.botania.api.mana.ManaPool}, and {@code getCurrentMana}, {@code getMaxMana} and {@code receiveMana(int)} are found by
 * reflection on it. A negative {@code receiveMana} takes mana out (the pool clamps at zero), which is how the Amperellia draws.
 *
 * <p>Taken: those interface and method names (Botania License; API signatures read at the {@code 1.21.1-porting} commit {@code 1c06e13}).
 * Rejected: all Botania code and assets, its flower base classes, its spark entities.
 */
public final class BotaniaMana {

    private static final String POOL = "org.violetmoon.botania.api.mana.ManaPool";

    private BotaniaMana() {
    }

    public static boolean present() {
        return ModList.get().isLoaded("botania");
    }

    /** Whether {@code be} is a Botania mana pool. */
    public static boolean isPool(BlockEntity be) {
        if (be == null || !present())
            return false;
        for (Class<?> k = be.getClass(); k != null; k = k.getSuperclass())
            for (Class<?> i : k.getInterfaces())
                if (implementsPool(i))
                    return true;
        return false;
    }

    private static boolean implementsPool(Class<?> i) {
        if (i.getName().equals(POOL))
            return true;
        for (Class<?> j : i.getInterfaces())
            if (implementsPool(j))
                return true;
        return false;
    }

    /** The pool touching {@code pos}, or null. */
    public static BlockEntity adjacentPool(Level level, BlockPos pos) {
        if (level == null || !present())
            return null;
        for (Direction d : Direction.values()) {
            BlockEntity be = level.getBlockEntity(pos.relative(d));
            if (isPool(be))
                return be;
        }
        return null;
    }

    /** The nearest pool within {@code radius} blocks of {@code pos}, or null. */
    public static BlockEntity nearestPool(Level level, BlockPos pos, int radius) {
        if (level == null || !present())
            return null;
        BlockEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-radius, -radius, -radius), pos.offset(radius, radius, radius))) {
            double d = p.distSqr(pos);
            if (d >= bestD || !level.isLoaded(p))
                continue;
            BlockEntity be = level.getBlockEntity(p);
            if (isPool(be)) {
                best = be;
                bestD = d;
            }
        }
        return best;
    }

    /** Share (0 to 1) of the pool's capacity that is mana. */
    public static float fill(BlockEntity pool) {
        try {
            double max = ((Number) call(pool, "getMaxMana")).doubleValue();
            double cur = ((Number) call(pool, "getCurrentMana")).doubleValue();
            return max <= 0 ? 0f : (float) Math.min(1.0, Math.max(0.0, cur / max));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Feedback.LOGGER.debug("botania: pool read failed on {}", pool, e);
            return 0f;
        }
    }

    public static int current(BlockEntity pool) {
        try {
            return ((Number) call(pool, "getCurrentMana")).intValue();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    /** Takes up to {@code amount} mana from the pool; returns what it actually gave. */
    public static int draw(BlockEntity pool, int amount) {
        int take = Math.min(amount, current(pool));
        if (take <= 0)
            return 0;
        try {
            Method m = find(pool.getClass(), "receiveMana", int.class);
            m.invoke(pool, -take);
            return take;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Feedback.LOGGER.debug("botania: pool draw failed on {}", pool, e);
            return 0;
        }
    }

    /**
     * Takes {@code mana} from the mana items {@code player} carries, on behalf of the tool {@code tool}, and says whether it got it all.
     * False without Botania. Botania's {@code ManaItemHandler.requestManaExactForTool}, by reflection.
     */
    public static boolean spend(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack tool, int mana) {
        if (!present())
            return false;
        try {
            Class<?> handler = Class.forName("org.violetmoon.botania.api.mana.ManaItemHandler");
            Object instance = handler.getMethod("instance").invoke(null);
            Method m = handler.getMethod("requestManaExactForTool", net.minecraft.world.item.ItemStack.class,
                    net.minecraft.world.entity.player.Player.class, int.class, boolean.class);
            return (boolean) m.invoke(instance, tool, player, mana, true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Feedback.LOGGER.debug("botania: mana request failed", e);
            return false;
        }
    }

    private static Object call(Object o, String name) throws ReflectiveOperationException {
        return find(o.getClass(), name).invoke(o);
    }

    private static Method find(Class<?> type, String name, Class<?>... args) throws NoSuchMethodException {
        Method m = type.getMethod(name, args);
        m.setAccessible(true);
        return m;
    }
}

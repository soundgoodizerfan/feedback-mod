// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.solar;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The sunlight mirrors throw on blocks: for each lit block, the share of a full sun each mirror gives it. A mirror writes its own share when
 * it changes and takes it back when it turns away or unloads, so nothing here ticks or expires. Server side only; one thread.
 */
public final class SunField {

    /** Tu above ambient one full sun's worth of mirror gives. Heat has falling returns: the gain grows with the root of the sum. */
    public static final float TU_PER_ROOT_SUN = 100f;

    private static final Map<Level, Map<BlockPos, Long2FloatOpenHashMap>> LIT = new WeakHashMap<>();

    private SunField() {
    }

    /** Sets what {@code mirror} throws on {@code target}; 0 takes it away. */
    static void set(Level level, BlockPos target, BlockPos mirror, float share) {
        Map<BlockPos, Long2FloatOpenHashMap> lit = LIT.computeIfAbsent(level, l -> new HashMap<>());
        if (share > 0f) {
            lit.computeIfAbsent(target, p -> new Long2FloatOpenHashMap()).put(mirror.asLong(), share);
            return;
        }
        Long2FloatOpenHashMap shares = lit.get(target);
        if (shares == null)
            return;
        shares.remove(mirror.asLong());
        if (shares.isEmpty())
            lit.remove(target);
    }

    /** Tu above ambient the mirrors aimed at {@code pos} hold it at now, 0 for none. */
    public static float gain(Level level, BlockPos pos) {
        if (level.isClientSide || LIT.isEmpty())
            return 0f;
        Map<BlockPos, Long2FloatOpenHashMap> lit = LIT.get(level);
        Long2FloatOpenHashMap shares = lit == null ? null : lit.get(pos);
        if (shares == null)
            return 0f;
        float sum = 0f;
        for (float share : shares.values())
            sum += share;
        return TU_PER_ROOT_SUN * Mth.sqrt(sum);
    }

    /** Toward the sun: up at noon, east in the morning, below the horizon at night. */
    public static Vec3 sunward(Level level, float partialTick) {
        float angle = level.getSunAngle(partialTick);
        return new Vec3(-Mth.sin(angle), Mth.cos(angle), 0);
    }

    /** The share of a full sun that falls on open ground at {@code pos}: 1 at noon, 0 at night, in rain, under a roof or where no sun shines. */
    public static float sunAt(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling() || level.isRaining() || !level.canSeeSky(pos))
            return 0f;
        return Math.max(0f, (float) sunward(level, 1f).y);
    }
}

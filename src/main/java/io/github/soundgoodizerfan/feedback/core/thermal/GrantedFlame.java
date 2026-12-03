// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A fire something outside the block has lit on it for a while (another mod's magic): a flame of one temperature until a game time. It is
 * a fire like any other, so the block warms toward it and no further. Kept in the block entity's own data.
 */
public final class GrantedFlame {

    private static final String UNTIL = "feedback_flame_until";
    private static final String TU = "feedback_flame_tu";

    private GrantedFlame() {
    }

    /** Burns on {@code be} at {@code flame} for {@code ticks} more than it already has. */
    public static void add(BlockEntity be, int ticks, Tu flame) {
        CompoundTag data = be.getPersistentData();
        data.putLong(UNTIL, be.getLevel().getGameTime() + ticksLeft(be) + ticks);
        data.putFloat(TU, flame.value());
        be.setChanged();
    }

    public static int ticksLeft(BlockEntity be) {
        if (be.getLevel() == null)
            return 0;
        return (int) Math.max(0L, be.getPersistentData().getLong(UNTIL) - be.getLevel().getGameTime());
    }

    /** The flame burning on {@code be} now in Tu, 0 for none. */
    public static float tu(BlockEntity be) {
        return be != null && ticksLeft(be) > 0 ? be.getPersistentData().getFloat(TU) : 0f;
    }
}

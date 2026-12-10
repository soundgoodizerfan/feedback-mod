// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.entity.LivingEntity;

/**
 * How far each wearer's mantis blades are out, eased on the client: the glove only says out or in ({@code feedback:blades_out}), and the blades
 * slide the whole way in {@link #TICKS} ticks either way. One small entry per wearer seen with an exo glove, dropped with the entity.
 */
final class BladeSlide {

    /** Ticks a blade takes to slide all the way out or in. */
    private static final float TICKS = 4f;

    /** Per wearer: how far out, and the render time it was last moved at. */
    private static final Map<LivingEntity, float[]> AT = new WeakHashMap<>();

    private BladeSlide() {
    }

    /** {@code wearer}'s blades at render time {@code age} (ticks with the partial tick), moving toward out or in: 0 in, 1 all the way out. */
    static float of(LivingEntity wearer, boolean out, float age) {
        float[] s = AT.get(wearer);
        if (s == null) {
            if (!out)
                return 0f;
            s = new float[] {0f, age};
            AT.put(wearer, s);
        }
        float step = Math.max(0f, Math.min(TICKS, age - s[1])) / TICKS;
        s[0] = out ? Math.min(1f, s[0] + step) : Math.max(0f, s[0] - step);
        s[1] = age;
        return s[0];
    }
}

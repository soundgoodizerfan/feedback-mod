// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The ground Slam's crack leaves: for a few seconds a foe who steps in stumbles once and walks slowly while in it, and burns while in it if
 * the blow was hot. No block changes.
 */
final class BrokenGround {

    /** STAND-IN: how far above or below the blow the crack still runs. */
    private static final double HEIGHT = 1.5;
    /** Ticks between two burns of one body on a hot crack, and blocks between its flames. */
    private static final int BURN_EVERY = 20;
    private static final double FLAME_STEP = 1.5;

    private BrokenGround() {
    }

    /** Whether {@code e} stands on the crack that runs {@code reach} blocks from {@code start} along the flat unit vector {@code d}. */
    static boolean on(LivingEntity e, Vec3 start, Vec3 d, double reach) {
        Vec3 off = e.position().subtract(start);
        double along = off.dot(d), side = off.subtract(d.scale(along)).multiply(1, 0, 1).length();
        return Math.abs(off.y) <= HEIGHT && along >= 0 && along <= reach && side <= 1.4;
    }

    /** Lays the crack; {@code heat} is that of the blow that made it, null if it was not hot. */
    static void lay(ServerPlayer p, Vec3 start, Vec3 d, double reach, @Nullable Tu heat) {
        beat(p, p.level(), start, d, reach, AfflictTuning.BROKEN_TICKS, new HashSet<>(), heat, new HashMap<>());
    }

    private static void beat(ServerPlayer p, Level level, Vec3 start, Vec3 d, double reach, int left, Set<UUID> tripped,
            @Nullable Tu heat, Map<UUID, Long> burned) {
        if (left <= 0 || p.level() != level)
            return;
        for (LivingEntity e : Casts.near(p, start.add(d.scale(reach / 2)), reach / 2 + 0.7)) {
            if (!e.onGround() || !on(e, start, d, reach))
                continue;
            if (tripped.add(e.getUUID()) && CombatTicker.stagger(e, Disorder.lasts(p, AfflictTuning.TRIP_TICKS), ParryTuning.STAGGER_SLOW))
                Disorder.afflicted(p, e);
            if (heat != null && level.getGameTime() - burned.getOrDefault(e.getUUID(), -(long) BURN_EVERY) >= BURN_EVERY
                    && Grabbing.sear(p, e, heat))
                burned.put(e.getUUID(), level.getGameTime());
            if (!Unmoved.on(e))
                Hobble.slow(e, AfflictTuning.BROKEN_EVERY * 2, AfflictTuning.BROKEN_SLOW);
        }
        if (heat != null)
            for (double along = FLAME_STEP / 2; along < reach; along += FLAME_STEP) {
                Vec3 at = start.add(d.scale(along));
                p.serverLevel().sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.1, at.z, 1, 0.3, 0.05, 0.3, 0.005);
            }
        Casts.later(p, AfflictTuning.BROKEN_EVERY,
                () -> beat(p, level, start, d, reach, left - AfflictTuning.BROKEN_EVERY, tripped, heat, burned));
    }
}

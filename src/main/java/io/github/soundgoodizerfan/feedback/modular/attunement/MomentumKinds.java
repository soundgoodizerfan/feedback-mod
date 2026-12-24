// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Momentum and Stance twists for whoever holds or wears a part: how far they have run straight, and how long they have stood still.
 *
 * <p>The run is tracked here from per-tick positions, not read from the spear: a spear jab after a sprint counts, and
 * so does {@code BladeCharge}'s charge, because both arrive as an ordinary blow while the wielder is still running.
 * Cost is one map lookup and a few floats per player per tick; nothing is allocated.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MomentumKinds {

    /** Longest run that counts, in blocks. [OPEN] until played. */
    private static final float RUN_CAP = 16f;
    /** Ticks off the sprint (or standing) before a run is forgotten; a swing drops the sprint. [OPEN] until played. */
    private static final int RUN_GRACE = 6;
    /** Cosine of the sharpest per-tick turn that keeps a run straight. [OPEN] until played. */
    private static final double STRAIGHT_COS = 0.9;
    /** Horizontal blocks a tick under which the wielder is standing still. [OPEN] until played. */
    private static final double STILL_STEP = 0.01;
    /** Longest stand counted, in ticks. */
    private static final int STILL_CAP_TICKS = 400;

    /** Twist: the straight run in blocks, and the ticks stood still, at which a twisted word is fully met, and what it then acts at. [OPEN] until played. */
    private static final float TWIST_RUN = 16f, TWIST_STILL = 200f, TWIST_FULL = 2f;

    private static final class Track {
        boolean seen;
        double x, z, hx, hz;
        float run;
        int gap, still;
    }

    private static final Map<UUID, Track> TRACKS = new HashMap<>();

    private MomentumKinds() {
    }

    /** What a twisted word is multiplied by for {@code holder} now: 0 with the condition missing, rising to {@link #TWIST_FULL}. Only a player's run is tracked. */
    static float twist(LivingEntity holder, boolean stance) {
        Track t = holder == null ? null : TRACKS.get(holder.getUUID());
        return t == null ? 0f : TWIST_FULL * Math.min(1f, stance ? t.still / TWIST_STILL : t.run / TWIST_RUN);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        Track t = TRACKS.computeIfAbsent(p.getUUID(), k -> new Track());
        double dx = p.getX() - t.x, dz = p.getZ() - t.z;
        t.x = p.getX();
        t.z = p.getZ();
        if (!t.seen) {
            t.seen = true;
            return;
        }
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < STILL_STEP) {
            t.still = Math.min(STILL_CAP_TICKS, t.still + 1);
            if (++t.gap > RUN_GRACE)
                t.run = 0f;
            return;
        }
        t.still = 0;
        if (!p.isSprinting()) {
            if (++t.gap > RUN_GRACE)
                t.run = 0f;
            return;
        }
        double hx = dx / d, hz = dz / d;
        // shortcut: only a sharp turn within one tick breaks a run, so a wide arc still counts; tighten if it plays wrong.
        if (t.run > 0f && hx * t.hx + hz * t.hz < STRAIGHT_COS)
            t.run = 0f;
        t.hx = hx;
        t.hz = hz;
        t.gap = 0;
        t.run = (float) Math.min(RUN_CAP, t.run + d);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACKS.remove(event.getEntity().getUUID());
    }
}

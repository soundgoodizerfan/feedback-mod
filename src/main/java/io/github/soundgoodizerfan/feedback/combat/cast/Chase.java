// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;

/** Chase: a dash straight to the last body you hit, on the ground or in the air, with the combo still running. */
final class Chase {

    /** STAND-INS: ticks a hit is remembered, how far the body may have gone, blocks a tick and ticks of the dash, and how near it brings you. */
    private static final int REMEMBER = 100, TICKS = 12;
    private static final double REACH = 14, SPEED = 1.25, NEAR = 2;

    private static final Transient<LivingEntity> LAST = Transient.create(REMEMBER);

    private Chase() {
    }

    /** {@code p} landed a hit of their own on {@code t}. */
    static void hit(ServerPlayer p, LivingEntity t) {
        LAST.put(p.getUUID(), t);
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = LAST.get(p.getUUID());
        if (t == null || !t.isAlive() || t.level() != p.level() || t.distanceTo(p) > REACH * Casts.power(p) || !p.hasLineOfSight(t))
            return Casts.refuse(p, "chase");
        int ticks = Casts.span(p, TICKS);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.9, 0), CastFx.GOLD, 0.14f, ticks);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.4f);
        run(p, t, ticks);
        return true;
    }

    private static void run(ServerPlayer p, LivingEntity t, int left) {
        p.fallDistance = 0f;
        Combo.breathe(p);
        Vec3 way = t.position().subtract(p.position());
        double gap = way.length() - NEAR;
        boolean over = left <= 0 || gap <= 0 || !t.isAlive() || t.level() != p.level() || p.isPassenger();
        // at the end you keep the body's own rise or fall, so an air chase stays beside it
        p.setDeltaMovement(over ? new Vec3(0, t.getDeltaMovement().y, 0) : way.normalize().scale(Math.min(SPEED, gap + 0.2)));
        p.hurtMarked = true;
        if (!over)
            later(p, 1, () -> run(p, t, left - 1));
    }
}

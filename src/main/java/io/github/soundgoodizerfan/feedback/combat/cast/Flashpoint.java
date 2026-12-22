// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Flashpoint: a blow on something burning sets the rest of its fire off at once; it goes out, and everything near it catches. */
final class Flashpoint {

    /** STAND-INS: how near the body must be and how far the flash goes, its least and most hurt (a point a second of fire left), the share others take, and seconds they burn. */
    private static final double REACH = 4, SPREAD = 3.5;
    private static final float LEAST = 4f, MOST = 12f, OTHERS = 0.5f, BURN = 5f;

    private Flashpoint() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = StateMoves.target(p, "flashpoint", REACH);
        if (t == null)
            return false;
        float flash = Math.min(MOST, LEAST + Math.max(0, t.getRemainingFireTicks()) / 20f);
        Vec3 c = t.getBoundingBox().getCenter();
        p.swing(InteractionHand.MAIN_HAND, true);
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().playerAttack(p), Casts.blow(p) + flash);
        StateMoves.land(p, "flashpoint", t);
        t.clearFire();
        for (LivingEntity e : Casts.near(p, c, SPREAD)) {
            if (e == t)
                continue;
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), flash * OTHERS);
            e.igniteForSeconds(BURN);
            Disorder.note(p, e, Disorder.Kind.BURNING);
        }
        ServerLevel lv = p.serverLevel();
        lv.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 60, 0.3, 0.4, 0.3, 0.2);
        CastFx.pulse(lv, c, Vec3.ZERO, CastFx.EMBER, (float) SPREAD, 8);
        CastFx.shards(lv, c, CastFx.EMBER, 2f, 8);
        CastFx.sound(lv, c, FSounds.CAST_SLAM.get(), 1f, 1.3f);
        return true;
    }
}

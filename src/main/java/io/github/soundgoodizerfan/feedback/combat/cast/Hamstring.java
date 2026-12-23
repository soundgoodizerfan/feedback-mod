// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;

/** Hamstring: a low cut that takes a body's legs: no chase, no jump, no charge. */
final class Hamstring {

    /** STAND-INS: the cut's share of a full blow, ticks the legs are gone, and the share of speed they lose. */
    private static final float SHARE = 0.5f;
    static final int TICKS = 80;
    private static final double SLOW = 0.75;

    private Hamstring() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = ahead(p, 3.5, 0.3);
        if (t == null)
            return false;
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().playerAttack(p), Casts.blow(p) * SHARE);
        StateMoves.land(p, "hamstring", t);
        Hobble.pin(p, t, Casts.span(p, TICKS), SLOW);
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.clip(p, "one_handed_slash_switch_blade_right", CastFx.MAIN, 12, 3);
        ServerLevel lv = p.serverLevel();
        Vec3 low = t.position().add(0, 0.4, 0);
        CastFx.slash(lv, low, p.getLookAngle(), CastFx.CRIMSON, 1f, 7);
        CastFx.shards(lv, low, CastFx.CRIMSON, 0.6f, 5);
        CastFx.sound(lv, low, FSounds.CAST_SLASH.get(), 1f, 0.8f);
        return true;
    }
}

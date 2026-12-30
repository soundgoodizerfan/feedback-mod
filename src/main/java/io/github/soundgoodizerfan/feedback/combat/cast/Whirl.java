// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Whirl: one full turn with whatever is held, hitting everything in reach; a crowd brings the next turn sooner. */
final class Whirl {

    /** STAND-INS: reach, the share of a full blow each body takes, ticks each staggered body takes off the wait, and the most bodies that count. */
    private static final double REACH = 3.5;
    private static final float SHARE = 0.75f;
    private static final int SOONER = 20, MOST = 4;

    private Whirl() {
    }

    static boolean act(ServerPlayer p) {
        float damage = Casts.blow(p) * SHARE;
        ServerLevel level = p.serverLevel();
        int staggered = 0;
        double reach = Casts.burst(p, REACH);
        for (LivingEntity e : near(p, p.position().add(0, 0.9, 0), reach)) {
            if (e.distanceTo(p) > reach + e.getBbWidth() / 2 || !p.hasLineOfSight(e))
                continue;
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 1e-6 ? Vec3.ZERO : away.normalize();
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), damage);
            Casts.push(e, away.x * 0.5, 0.2, away.z * 0.5);
            if (stagger(p, e, new Work(damage * ParryTuning.WORK_PER_DAMAGE))) {
                StateMoves.land(p, "whirl", e);
                staggered++;
            }
        }
        int sooner = SOONER * Math.min(MOST, staggered);
        later(p, 1, () -> Rearms.sooner(p, "whirl", sooner)); // the wait starts once the act is over
        CastFx.spin(p, CastFx.STEEL, 2.4f, 12);
        // the blade is heard going round: four beats, each from where the ribbon is by then
        for (int i = 0; i < 4; i++) {
            Vec3 side = Vec3.directionFromRotation(0, p.getYRot()).yRot(-i * (float) Math.PI / 2).scale(2.4);
            later(p, i * 2, () -> CastFx.sound(level, p.position().add(side).add(0, 1, 0), FSounds.CAST_WHIRL.get(), 0.7f, 1f));
        }
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.clip(p, "two_handed_spin", CastFx.TWO, 14, 4);
        CombatCues.everyone(p, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 0.9f);
        return true;
    }
}

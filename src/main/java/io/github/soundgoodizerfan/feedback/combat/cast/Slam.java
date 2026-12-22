// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.core.unit.Work;

import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Slam: an overhead blow whose weight travels on through the ground, or drives a body out of the air. From the air it is a {@link Dive}. */
final class Slam {

    /** STAND-INS: the blow over a plain one, how far it reaches on the ground and for a body in the air, how fast that body is driven down, and how far the crack runs. */
    private static final float SHARE = 1.3f;
    private static final double REACH = 3.4, AIR_REACH = 6, DRIVE = 1.6, CRACK = 7;

    private Slam() {
    }

    /** The airborne body in front nearest the look, or null. */
    private static LivingEntity aloft(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double bestDot = 0.7;
        for (LivingEntity e : near(p, eye, AIR_REACH)) {
            double dot = e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (dot > bestDot && FightStates.has(e, FightState.AIRBORNE)) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }

    /**
     * Raise what is held, bring it down; the target takes the blow and a crack runs seven blocks on, staggering by its damage and fading with
     * distance. Bare hands on the ground need a body in the air to bring down.
     */
    static boolean act(ServerPlayer p) {
        if (Dive.airborne(p))
            return Dive.act(p);
        boolean bare = Stances.mainHand(p).isEmpty();
        LivingEntity caught = bare ? aloft(p) : null;
        if (bare && caught == null)
            return Casts.refuse(p, "slam_bare"); // a fist has no weight to bring down: it needs a body to drive into the ground
        double reach = CRACK + Stats.of(p, Stat.GROUND_REACH);
        float damage = Casts.blow(p);
        Vec3 hand = p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, 0.6, 0);
        CastFx.gather(p.serverLevel(), hand, CastFx.STEEL, 1.2f, 6);
        CastFx.sound(p.serverLevel(), hand, FSounds.CAST_WHOOSH.get(), 0.8f, 0.8f);
        CastFx.clip(p, "two_handed_slash_vertical_right", CastFx.TWO, 18, 6);
        later(p, 6, () -> {
            if (!p.isAlive())
                return;
            p.swing(InteractionHand.MAIN_HAND, true);
            ServerLevel lv = p.serverLevel();
            Vec3 look = p.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() < 1e-6)
                return;
            Vec3 d = look.normalize(), start = p.position().add(d.scale(1.5));
            LivingEntity t = bare ? caught : ahead(p, REACH, 0.5);
            if (t == null)
                t = aloft(p);
            else if (bare && (!t.isAlive() || t.distanceTo(p) > AIR_REACH + 1))
                return;
            if (t != null) {
                t.invulnerableTime = 0;
                t.hurt(p.damageSources().playerAttack(p), damage * SHARE);
                if (FightStates.has(t, FightState.AIRBORNE)) { // the fall it is thrown into is its own damage
                    t.setDeltaMovement(0, -DRIVE, 0);
                    t.hurtMarked = true;
                }
                if (stagger(p, t, new Work(damage * ParryTuning.WORK_PER_DAMAGE)))
                    StateMoves.land(p, "slam", t);
            }
            for (LivingEntity e : near(p, start.add(d.scale(reach / 2)), reach / 2 + 0.7)) {
                Vec3 off = e.position().subtract(start);
                double along = off.dot(d), side = off.subtract(d.scale(along)).multiply(1, 0, 1).length();
                if (along < 0 || along > reach || side > 1.4 || e == t)
                    continue;
                if (stagger(p, e, new Work(damage * ParryTuning.WORK_PER_DAMAGE * (float) (1 - along / (reach + 2)))))
                    StateMoves.land(p, "slam", e);
            }
            CastFx.streak(lv, start.add(0, 0.1, 0), start.add(d.scale(reach)).add(0, 0.1, 0), CastFx.EMBER, 0.06f, 6);
            CastFx.slash(lv, start.add(0, 1, 0), d, CastFx.STEEL, 2f, 8);
            CastFx.column(lv, start, CastFx.EMBER, 2f, 8);
            CastFx.pulse(lv, start.add(0, 0.1, 0), Vec3.ZERO, CastFx.EMBER, 2.5f, 8);
            CastFx.sound(lv, start, FSounds.CAST_SLAM.get(), 1f, 0.8f);
            CastFx.sound(lv, start, FSounds.CAST_SLASH.get(), 0.7f, 0.8f);
        });
        return true;
    }
}

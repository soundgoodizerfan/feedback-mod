// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Field dressing (Proficiency, grip of survival): a held cast. Stand still and bind your wounds: health comes back a
 * little each tick and stamina drains as it does, so the bar, not the cast, sets how much you get. Stepping off the
 * spot, taking any damage, full health or an empty bar ends it: it is for the lull between fights, not the fight. Refused at full health. Rearms on the clock, not on a blow: a cast that a
 * fight makes you need should not wait on one.
 *
 * <p>It used to heal six hearts at once. That was the trap a heal falls into: a lump sum on a cooldown is free health
 * in the middle of a fight. Paying for it in stamina and standing still makes it a choice against dodging and casting.
 */
final class FieldDressing {

    /** STAND-IN: a full bar (80 ticks) buys about four hearts; to be felt in play. */
    static final float HEAL_PER_TICK = 0.1f, DRAIN = 1.25f;
    /** How far the feet may drift (squared, horizontal) before it counts as moving. */
    private static final double STILL = 0.3 * 0.3;

    /** How far off a patient may be. */
    private static final double REACH = 3;

    static final Casts.Hold HOLD = new Casts.Hold(0f, FieldDressing::tick, FieldDressing::stop); // tick() pays, since the price depends on who dresses

    /** Per dresser: whose wounds, where the dresser's feet were planted, and the health both had after the last tick's dressing. */
    private record Dressing(LivingEntity patient, Vec3 at, float health, float mine) {
    }

    private static final Map<UUID, Dressing> PLANTED = new HashMap<>();

    private FieldDressing() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity patient = patient(p);
        if (patient.getHealth() >= patient.getMaxHealth() || Stamina.get(p) < price(p))
            return false;
        PLANTED.put(p.getUUID(), new Dressing(patient, p.position(), patient.getHealth(), p.getHealth()));
        CastFx.gather(p.serverLevel(), patient.position().add(0, 1, 0), 0x6BE06B, 1f, 6);
        CastFx.sound(p.serverLevel(), patient.position().add(0, 1, 0), FSounds.CAST_MEND.get(), 1f, 1.1f);
        return true;
    }

    /** The hurt body within reach under {@code p}'s crosshair that {@code p} may tend, else {@code p}. */
    private static LivingEntity patient(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(REACH));
        var hit = ProjectileUtil.getEntityHitResult(p.level(), p, eye, end, new AABB(eye, end).inflate(1),
                e -> e instanceof LivingEntity l && l.isAlive() && !l.isSpectator() && l.getHealth() < l.getMaxHealth() && Allies.tends(p, l));
        return hit != null && p.hasLineOfSight(hit.getEntity()) ? (LivingEntity) hit.getEntity() : p;
    }

    private static float price(ServerPlayer p) {
        return DRAIN * (1 - Stats.of(p, Stat.BANDAGING));
    }

    private static boolean tick(ServerPlayer p) {
        Dressing d = PLANTED.get(p.getUUID());
        // health below what the last tick left means something hurt one of you since
        if (d == null || !p.isAlive() || !d.patient().isAlive() || d.patient().getHealth() >= d.patient().getMaxHealth() || d.patient().getHealth() < d.health()
                || p.getHealth() < d.mine() || p.position().subtract(d.at()).horizontalDistanceSqr() > STILL
                || d.patient() != p && d.patient().distanceToSqr(p) > (REACH + 1) * (REACH + 1) || !Stamina.spend(p, price(p))) {
            stop(p);
            return false;
        }
        LivingEntity patient = d.patient();
        patient.heal(patient == p ? HEAL_PER_TICK : HEAL_PER_TICK * (1 + Stats.of(p, Stat.HEALING_GIVEN)));
        PLANTED.put(p.getUUID(), new Dressing(patient, d.at(), patient.getHealth(), p.getHealth()));
        if (p.level().getGameTime() % 10 == 0) {
            CastFx.pulse(p.serverLevel(), patient.position().add(0, 0.1, 0), Vec3.ZERO, 0x6BE06B, 0.8f, 8);
        }
        return true;
    }

    private static void stop(ServerPlayer p) {
        PLANTED.remove(p.getUUID());
    }
}

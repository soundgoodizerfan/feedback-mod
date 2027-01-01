// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Crossfire: for a few seconds both pistols fire by themselves, each at the nearest foe in sight, while the fighter keeps moving. */
final class Crossfire {

    private Crossfire() {
    }

    static boolean act(ServerPlayer p) {
        if (!GunItem.oneHanded(p.getMainHandItem()) || !GunItem.oneHanded(p.getOffhandItem()))
            return Casts.refuse(p, "crossfire");
        if (nearest(p) == null)
            return Casts.refuse(p, "crossfire_nobody");
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SURGE.get(), 0.7f, 1.5f);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 1, 0), CastFx.GOLD, 0.08f, ShowTuning.CROSS_TICKS);
        tick(p, 0);
        return true;
    }

    private static LivingEntity nearest(ServerPlayer p) {
        LivingEntity best = null;
        for (LivingEntity e : Casts.near(p, p.position(), ShowTuning.CROSS_REACH))
            if (p.hasLineOfSight(e) && (best == null || e.distanceToSqr(p) < best.distanceToSqr(p)))
                best = e;
        return best;
    }

    private static void tick(ServerPlayer p, int age) {
        if (age >= ShowTuning.CROSS_TICKS
                || age >= ShowTuning.CROSS_START && p.onGround() && p.getKnownMovement().horizontalDistance() < ShowTuning.CROSS_MOVING)
            return;
        LivingEntity t = nearest(p);
        if (t != null) {
            shoot(p, t, InteractionHand.MAIN_HAND);
            shoot(p, t, InteractionHand.OFF_HAND);
        }
        Casts.later(p, 1, () -> tick(p, age + 1));
    }

    /** One pull; the gun's own cycle and what it holds decide whether anything leaves it. */
    private static void shoot(ServerPlayer p, LivingEntity t, InteractionHand hand) {
        var gun = p.getItemInHand(hand);
        if (!GunItem.oneHanded(gun))
            return;
        Vec3 to = t.getBoundingBox().getCenter().subtract(GunShots.origin(p));
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90f, pitch = (float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG);
        if (GunShots.triggerTurned(p.serverLevel(), p, gun, yaw, pitch, System.currentTimeMillis(), false, hand)) {
            p.swing(hand, true);
            StateMoves.land(p, SkillKey.CROSSFIRE, t);
            Feedback.LOGGER.info("[crossfire] {} fires at {}", p.getScoreboardName(), t.getName().getString());
        }
    }
}

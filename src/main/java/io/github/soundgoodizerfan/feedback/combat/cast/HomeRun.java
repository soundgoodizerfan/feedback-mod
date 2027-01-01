// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.kick.Launches;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.hit.Wielding;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Home Run (cast): bats an airborne body away along the look. {@link Launches} hurts it by what it meets, and what it meets with it. */
final class HomeRun {

    private HomeRun() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = StateMoves.target(p, "home_run", HeavyTuning.HOME_REACH);
        if (t == null)
            return false;
        Casts.fling(t, 0, HeavyTuning.HOME_HANG, 0); // it hangs for the swing
        CastFx.clip(p, "two_handed_slash_horizontal_right", CastFx.TWO, 16, HeavyTuning.HOME_WINDUP);
        Casts.later(p, HeavyTuning.HOME_WINDUP, () -> swing(p, t));
        return true;
    }

    /** The speed {@code p}'s Home Run sends {@code t} off at, in blocks a tick. */
    static double speed(ServerPlayer p, LivingEntity t) {
        float heavy = p.getMainHandItem().isEmpty() ? 0f : Wielding.heaviness(p.getMainHandItem());
        return Math.min(HeavyTuning.HOME_TOP, Mth.clamp(HeavyTuning.HOME_SPEED * (0.8 + 0.4 * heavy) * BodyMass.of(p) / BodyMass.of(t) * BodyMass.drag(t),
                HeavyTuning.HOME_MIN, HeavyTuning.HOME_MAX) * (1f + Stats.of(p, Stat.THROW_POWER)) * Casts.power(p));
    }

    private static void swing(ServerPlayer p, LivingEntity t) {
        ServerLevel lv = p.serverLevel();
        p.swing(InteractionHand.MAIN_HAND, true);
        Vec3 c = t.getBoundingBox().getCenter();
        if (!t.isAlive() || t.level() != lv || t.getBoundingBox().distanceToSqr(p.getEyePosition()) > (HeavyTuning.HOME_REACH + 1.5) * (HeavyTuning.HOME_REACH + 1.5)) {
            CastFx.sound(lv, p.position(), FSounds.CAST_WHOOSH.get(), 0.8f, 1.1f);
            CombatTicker.hold(p, HeavyTuning.HOME_MISS, ParryTuning.STAGGER_SLOW);
            DoubleDown.missed(p);
            return;
        }
        if (!Casts.commit(p, t, Casts.blow(p) * HeavyTuning.HOME_SHARE) || !t.isAlive())
            return;
        double speed = speed(p, t);
        Vec3 v = p.getLookAngle().scale(speed);
        Casts.fling(t, v.x, Mth.clamp(v.y, Math.min(HeavyTuning.HOME_LIFT, speed * HeavyTuning.HOME_LIFT_SHARE), HeavyTuning.HOME_LIFT_MAX), v.z);
        t.setOnGround(false);
        t.setLastHurtByPlayer(p);
        StateMoves.land(p, "home_run", t);
        Launches.launchThrown(p, t, true);
        CastFx.streak(lv, c, c.add(v.normalize().scale(3)), 0xFFFFFF, 0.05f, 6);
        CastFx.shards(lv, c, CastFx.GOLD, 1.4f, 7);
        CastFx.sound(lv, c, FSounds.CAST_PUNCH.get(), 1f, 0.7f);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.kick.Launches;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Long Ball: a Fastball under thrust, as far as a Home Run sends a body. The ally takes no hurt from the fall, and sneaks to come down at once. */
final class LongBall {

    private LongBall() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity ally = Casts.friend(p, RallyTuning.BALL_REACH, e -> Allies.of(p, e) && !e.isPassenger());
        if (ally == null)
            return Casts.refuse(p, "no_ally");
        if (ally instanceof Player && ally.isShiftKeyDown() || Unmoved.on(ally))
            return Casts.refuse(p, "fastball");
        if (SuitServer.blast(p, TeamTuning.LONG_BLAST) <= 0f)
            return Casts.refuse(p, "thrust");
        double speed = HomeRun.speed(p, ally);
        Vec3 v = p.getLookAngle().scale(speed);
        Casts.fling(ally, v.x, Mth.clamp(v.y, Math.min(HeavyTuning.HOME_LIFT, speed * HeavyTuning.HOME_LIFT_SHARE), HeavyTuning.HOME_LIFT_MAX), v.z);
        ally.setOnGround(false); // else ground friction eats nearly half the speed on the first tick
        Launches.launchAlly(p, ally);
        TeamFlight.fly(ally);
        watch(ally, 0);
        CastFx.trail(p.serverLevel(), ally, new Vec3(0, 0.9, 0), CastFx.EMBER, 0.25f, 30);
        CastFx.sound(p.serverLevel(), ally.position(), FSounds.CAST_PUNCH.get(), 1f, 0.7f);
        CastFx.sound(p.serverLevel(), ally.position(), FSounds.CAST_SURGE.get(), 1f, 1.2f);
        Feedback.LOGGER.info("[long_ball] {} sends {} at {}", p.getScoreboardName(), ally.getScoreboardName(), speed);
        return true;
    }

    /** Through the flight: sneaking drops the ally where they are. */
    private static void watch(LivingEntity ally, int ticks) {
        if (ticks >= TeamTuning.FLIGHT_TICKS || !ally.isAlive() || !TeamFlight.flying(ally))
            return;
        if (ticks > 2 && ally.isShiftKeyDown()) {
            Casts.fling(ally, 0, -TeamTuning.LONG_DROP, 0);
            return;
        }
        io.github.soundgoodizerfan.feedback.core.Later.in(1, () -> watch(ally, ticks + 1));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.grab.GrabTuning;
import io.github.soundgoodizerfan.feedback.combat.kick.Launches;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Fastball: throws the ally looked at along the look. What they fly into is hurt by their mass, armour included, and they are not. A crouching player will not be thrown. */
final class Fastball {

    private Fastball() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity ally = Casts.friend(p, RallyTuning.BALL_REACH, e -> Allies.of(p, e) && !e.isPassenger());
        if (ally == null)
            return Casts.refuse(p, "no_ally");
        if (ally instanceof Player && ally.isShiftKeyDown() || Unmoved.on(ally))
            return Casts.refuse(p, "fastball");
        float mass = BodyMass.of(ally) + BodyMass.worn(ally);
        double speed = Mth.clamp(GrabTuning.THROW_SPEED * BodyMass.of(p) / mass, GrabTuning.THROW_MIN, GrabTuning.THROW_MAX)
                * (1f + Stats.of(p, Stat.THROW_POWER)) * Casts.power(p);
        Vec3 v = p.getLookAngle().scale(speed);
        Casts.fling(ally, v.x, Mth.clamp(v.y, GrabTuning.THROW_UP, GrabTuning.THROW_UP_MAX), v.z);
        ally.setOnGround(false); // else ground friction eats nearly half the speed on the first tick
        Launches.launchAlly(p, ally);
        carry(p, ally, 0);
        CastFx.trail(p.serverLevel(), ally, new Vec3(0, 0.9, 0), CastFx.GOLD, 0.2f, 16);
        CombatCues.everyone(p, FSounds.FEEL_HEAVY.get(), FeelTuning.HEAVY_VOLUME, 1.2f);
        return true;
    }

    /** STAND-IN: the longest a thrown ally is kept from the hurt of the fall, in ticks. */
    private static final int LONGEST = 100;

    /** The throw's own fall does not hurt, however steep or long: until they land, however the flight itself ends. */
    private static void carry(ServerPlayer p, LivingEntity ally, int ticks) {
        ally.resetFallDistance();
        if (ticks < LONGEST && ally.isAlive() && (ticks < 4 || !ally.onGround() && !ally.isInWater()))
            Casts.later(p, 1, () -> carry(p, ally, ticks + 1));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.grab;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.cast.Bowling;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.Cauterize;
import io.github.soundgoodizerfan.feedback.combat.cast.StateMoves;
import io.github.soundgoodizerfan.feedback.combat.cast.Touch;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.kick.Launches;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Throw (cast): a body in reach that is held, staggered or airborne is hurled along the look, fast or slow by
 * thrower mass over its own ({@link BodyMass}) so a goat flies and a golem barely stumbles; looking up lobs it.
 * No damage is dealt here: {@link Launches} hurts the body by what it meets, as it does a kicked one, and a drop
 * does the rest. The price is position: the thrower is left in reach, recovering as after a missed parry.
 * With the {@code bowling} node the flight is a ball: {@link Bowling} strikes the creatures it meets instead.
 * The hands leave their heat, stick and spring on what they throw, and sticky ones are slow to let a held body go.
 */
public final class Throwing {

    private Throwing() {
    }

    /** Throws the held body, else the one in front that its node's needs allow. */
    public static boolean act(ServerPlayer p) {
        LivingEntity held = Grabbing.held(p);
        LivingEntity target = held != null ? held : StateMoves.target(p, "throw", GrabTuning.THROW_REACH);
        if (target == null)
            return false;
        float power = Casts.power(p);
        if (held != null && Grabbing.sticky(p))
            return Grabbing.slow(p, () -> hurl(p, held, power));
        hurl(p, target, power);
        return true;
    }

    private static void hurl(ServerPlayer p, LivingEntity target, float power) {
        StateMoves.land(p, "throw", target);
        if (Grabbing.held(p) == target)
            Grabbing.drop(p);
        double speed = Mth.clamp(GrabTuning.THROW_SPEED * BodyMass.of(p) / BodyMass.of(target) * BodyMass.drag(target),
                GrabTuning.THROW_MIN, GrabTuning.THROW_MAX) * (1f + Stats.of(p, Stat.THROW_POWER)) * power;
        Vec3 v = p.getLookAngle().scale(speed);
        Casts.fling(target, v.x, Mth.clamp(v.y, GrabTuning.THROW_UP, GrabTuning.THROW_UP_MAX), v.z);
        // Else ground friction eats nearly half the speed on the first tick.
        target.setOnGround(false);
        // What it dies of on the way is the thrower's kill.
        target.setLastHurtByPlayer(p);
        Touch hands = Touch.hands(p);
        boolean ally = Allies.of(p, target), sticky = !ally && hands.sticky(), springy = !ally && hands.springy();
        boolean bowling = Skills.unlocked(p, SkillKey.BOWLING);
        Launches.launchThrown(p, target, !bowling, sticky, springy);
        if (bowling)
            Bowling.launch(p, target, power, springy);
        if (sticky || springy)
            hands.spend(p);
        hot(p, hands, target);
        CombatState s = CombatState.of(p);
        CombatState.set(p, new CombatState(CombatPhase.PARRY_RECOVERY, GrabTuning.THROW_RECOVERY, 0, s.iFrames()));
        CombatCues.everyone(p, FSounds.FEEL_HEAVY.get(), FeelTuning.HEAVY_VOLUME, 1.1f);
        FeelTuning.HEAVY.fire(p, target.getBoundingBox().getCenter());
    }

    /** Hot hands burn what they throw, and from a burn up it leaves them alight. */
    private static void hot(ServerPlayer p, Touch hands, LivingEntity body) {
        HotContact.Band band = hands.band(p.level());
        if (band == HotContact.Band.NONE || !Grabbing.sear(p, body, hands.heat(p.level())))
            return;
        if (band != HotContact.Band.SCALD)
            body.igniteForSeconds(Math.max(GrabTuning.LIGHT_SECONDS, band.igniteSeconds));
        hands.cool(p.level(), Cauterize.SPENT);
    }
}

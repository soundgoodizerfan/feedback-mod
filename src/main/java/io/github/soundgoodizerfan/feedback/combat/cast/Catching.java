// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.kick.KickTuning;
import io.github.soundgoodizerfan.feedback.combat.kick.Launches;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.DamageResolver;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.parry.Parrying;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Catch: crouched and facing it, you stop a charging or thrown body dead, and are holding it; springy hands send it back the way it came
 * instead. {@code Barge} and {@code Launches} ask for the bodies they move themselves.
 */
public final class Catching {

    /** What nobody stops by hand, whatever it weighs. */
    private static final TagKey<EntityType<?>> TOO_MUCH = TagKey.create(Registries.ENTITY_TYPE, Feedback.id("cannot_be_caught"));

    private Catching() {
    }

    /** Run by {@code DamageResolver}, in its phase: the blow of a creature that was coming at speed. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getSource().getDirectEntity() instanceof LivingEntity foe && !(foe instanceof Player)
                && !DamageResolver.bullet() && Parrying.parryable(event.getSource()) && speed(foe) >= DefenceTuning.CATCH_SPEED
                && take(p, foe, foe.getDeltaMovement().scale(1 / keep(foe))))
            event.setCanceled(true);
    }

    /** Blocks a tick {@code foe} covers now: its velocity is what drag left of that. */
    private static double speed(LivingEntity foe) {
        return foe.getDeltaMovement().horizontalDistance() / keep(foe);
    }

    private static double keep(LivingEntity foe) {
        return foe.onGround() ? DefenceTuning.GROUND_KEEP : DefenceTuning.AIR_KEEP;
    }

    /** {@code p} catches {@code body}, which is flying or charging into them, if they are set for it. @return whether they did. */
    public static boolean take(ServerPlayer p, LivingEntity body) {
        return take(p, body, body.getDeltaMovement());
    }

    /** {@link #take(ServerPlayer, LivingEntity)} for a body whose caller knows better than it what {@code velocity} it came at. */
    public static boolean take(ServerPlayer p, LivingEntity body, Vec3 velocity) {
        if (!p.isShiftKeyDown() || !Skills.unlocked(p, SkillKey.CATCH) || !Rearms.ready(p, SkillKey.CATCH) || p.isPassenger() || p.isSpectator()
                || CombatState.of(p).phase() == CombatPhase.STAGGER || Grabbing.holding(p) || !body.isAlive() || body.isPassenger() || Unmoved.on(body) || body.getType().is(TOO_MUCH)
                || Allies.of(p, body) || body instanceof Player foe && !p.canHarmPlayer(foe) || !Parrying.inCone(p, body.position(), DefenceTuning.CATCH_CONE)
                || !Grabbing.canLift(p, body, DefenceTuning.CATCH_MASS))
            return false;
        Rearms.spendFor(p, SkillKey.CATCH, DefenceTuning.CATCH_EVERY);
        body.fallDistance = 0f;
        Touch hands = Touch.hands(p);
        Vec3 came = velocity.multiply(1, 0, 1);
        double speed = came.length();
        if (Launches.bounces(hands.sticky(), hands.springy(), speed)) {
            sendBack(p, body, came, speed);
            hands.spend(p);
        } else {
            body.setDeltaMovement(Vec3.ZERO);
            body.hurtMarked = true;
            Grabbing.hold(p, body, SkillKey.CATCH);
        }
        Vec3 c = body.getBoundingBox().getCenter();
        CastFx.pulse(p.serverLevel(), c, p.getLookAngle(), CastFx.STEEL, 1.5f, 8);
        CastFx.shards(p.serverLevel(), c, 0xFFFFFF, 1.1f, 6);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_GUARD.get(), 1f, 0.7f);
        return true;
    }

    private static void sendBack(ServerPlayer p, LivingEntity body, Vec3 came, double speed) {
        Vec3 back = speed > 1e-3 ? came.scale(-1 / speed) : body.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        double v = speed * DefenceTuning.CATCH_BACK;
        Casts.fling(body, back.x * v, KickTuning.BODY_POP, back.z * v);
        body.setOnGround(false);
        body.setLastHurtByPlayer(p);
        StateMoves.land(p, SkillKey.CATCH, body);
        // Nobody is holding it.
        io.github.soundgoodizerfan.feedback.combat.state.FightStates.put(body, io.github.soundgoodizerfan.feedback.combat.state.FightState.PINNED, 0, null);
        Launches.launchBack(p, body);
    }
}

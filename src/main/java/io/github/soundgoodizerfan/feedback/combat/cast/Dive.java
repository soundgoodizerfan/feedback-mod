// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.FTuning;

/**
 * Slam from the air, and the rise that sets it up. A crouched Uppercut carries its fighter up with the body ({@link #rise}); a Slam cast in the
 * air is a dive: at an airborne body in reach if there is one, else forward and down. The first body met is carried under the diver into the
 * ground, and the landing strikes everything near, harder the further it fell. A body too heavy to carry bounces the diver off. The whole dive
 * runs as beats of its cast ({@link Casts#later}), so it keeps the cast's power and ends with its fighter.
 */
final class Dive {

    /** STAND-INS: how far an airborne body is dived at, the speed and the ticks spent getting to it, and the speed of the dive itself (blocks a tick). */
    private static final double SEEK = 7, SEEK_SPEED = 1.3, FORWARD = 0.9, DOWN = 1.2;
    private static final int SEEK_TICKS = 8, MAX_TICKS = 80;
    /** How many times the diver's mass can be carried, and the speed a heavier body throws them back at. */
    private static final float CARRY_MASS = 2f;
    private static final double REBOUND = 0.45;
    /** Blocks around the landing that are struck, the share of the landing they take and of a full blow the carried body takes, the damage a block of fall adds and the most it adds. */
    private static final double RADIUS = 3;
    private static final float NEAR_SHARE = 0.5f, CARRIED_SHARE = 1.3f, PER_BLOCK = 1f, FALL_MAX = 20f;

    private final ServerPlayer p;
    private LivingEntity goal, carried;
    private double top;
    private int ticks;
    private boolean bounced, pile, rose;

    private Dive(ServerPlayer p) {
        this.p = p;
        this.top = p.getY();
    }

    /** Whether a Slam now is a dive: a clear block under a fighter falling on their own weight, so a stair or a ledge is still the ground. */
    static boolean airborne(ServerPlayer p) {
        return !p.onGround() && p.level().noCollision(p, p.getBoundingBox().move(0, -1, 0)) && !p.isInWater() && !p.isInLava() && !p.onClimbable() && !p.getAbilities().flying && !p.isFallFlying();
    }

    /** Throws {@code p} up at {@code speed} beside the body they struck; that fall, however it ends, does not hurt them. */
    static void rise(ServerPlayer p, double speed) {
        p.setDeltaMovement(p.getDeltaMovement().x, speed, p.getDeltaMovement().z);
        p.hurtMarked = true;
        FightStates.put(p, FightState.AIRBORNE, FightStates.DEFAULT_TICKS, p);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.4, 0), CastFx.STEEL, 0.14f, 12);
        soften(p, 0);
    }

    private static void soften(ServerPlayer p, int ticks) {
        p.fallDistance = 0f;
        if (ticks < MAX_TICKS && (ticks < 4 || !p.onGround()))
            Casts.later(p, 1, () -> soften(p, ticks + 1));
    }

    static boolean act(ServerPlayer p) {
        Dive d = new Dive(p);
        if (Casts.ahead(p, SEEK, 0.3) instanceof LivingEntity t && FightStates.has(t, FightState.AIRBORNE))
            d.goal = t;
        d.steer();
        ServerLevel lv = p.serverLevel();
        CastFx.clip(p, "two_handed_slash_vertical_right", CastFx.TWO, 18, 6);
        CastFx.shards(lv, p.position().add(0, 1, 0), 0xFFFFFF, 1.4f, 6);
        CastFx.trail(lv, p, new Vec3(0, 0.9, 0), CastFx.EMBER, 0.16f, 22);
        CastFx.sound(lv, p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.75f);
        CombatCues.everyone(p, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 0.8f);
        Casts.later(p, 1, d::tick);
        return true;
    }

    /** Pile Driver: a staggered or airborne body is taken up with the fighter and landed on headfirst. */
    static boolean pile(ServerPlayer p) {
        LivingEntity t = StateMoves.target(p, "pile_driver", HeavyTuning.PILE_REACH);
        if (t == null)
            return false;
        if (Unmoved.on(t) || BodyMass.of(t) + BodyMass.worn(t) > (BodyMass.of(p) + BodyMass.worn(p)) * HeavyTuning.PILE_CARRY)
            return Casts.refuse(p, "pile_driver");
        Dive d = new Dive(p);
        d.pile = true;
        d.carried = t;
        Vec3 f = d.forward().scale(0.25);
        p.setDeltaMovement(f.x, HeavyTuning.PILE_LEAP, f.z);
        p.hurtMarked = true;
        p.setOnGround(false);
        t.setOnGround(false);
        StateMoves.land(p, "pile_driver", t);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.9, 0), CastFx.EMBER, 0.16f, 22);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.7f);
        Casts.later(p, 1, d::tick);
        return true;
    }

    private Vec3 forward() {
        Vec3 f = p.getLookAngle().multiply(1, 0, 1);
        return f.lengthSqr() < 1e-6 ? Vec3.ZERO : f.normalize();
    }

    /** Points the diver at the body they are after, or down and forward. */
    private void steer() {
        Vec3 v = goal != null ? goal.position().subtract(p.position()).normalize().scale(SEEK_SPEED) : forward().scale(FORWARD).add(0, -DOWN, 0);
        p.setDeltaMovement(v);
        p.hurtMarked = true;
    }

    private void tick() {
        ticks++;
        p.fallDistance = 0f;
        top = Math.max(top, p.getY());
        rose |= !p.onGround();
        // a leap from the ground takes a round trip to start on a slow connection
        if (p.onGround() && ticks > 2 && (rose || !pile || ticks > HeavyTuning.PILE_RISE)) {
            land();
            return;
        }
        if (ticks > MAX_TICKS || p.isPassenger() || p.isInWater() || p.getAbilities().flying) {
            drop();
            return;
        }
        if (pile && ticks == HeavyTuning.PILE_RISE)
            steer();
        if (carried == null && !bounced && !pile)
            meet();
        if (goal != null) {
            if (carried != null || bounced || ticks >= SEEK_TICKS || !goal.isAlive())
                goal = null;
            if (!bounced)
                steer();
        }
        carry();
        Casts.later(p, 1, this::tick);
    }

    /** The first body touched is taken along, or throws the diver back if it is too heavy. */
    private void meet() {
        for (LivingEntity e : Casts.near(p, p.getBoundingBox().getCenter(), 1.5)) {
            if (!e.getBoundingBox().intersects(p.getBoundingBox().inflate(0.6)))
                continue;
            CombatCues.everyone(p, FSounds.FEEL_HEAVY.get(), FeelTuning.HEAVY_VOLUME, 1.1f);
            if (BodyMass.of(e) + BodyMass.worn(e) > (BodyMass.of(p) + BodyMass.worn(p)) * CARRY_MASS || Unmoved.on(e)) {
                bounced = true;
                p.setDeltaMovement(forward().scale(-REBOUND).add(0, 0.3, 0));
                p.hurtMarked = true;
            } else {
                carried = e;
                goal = null;
                steer();
            }
            return;
        }
    }

    /** Keeps the carried body just ahead of and under the diver, by velocity, so walls and the ground still stop it. */
    private void carry() {
        if (carried == null)
            return;
        Vec3 pull = p.position().add(forward().scale((p.getBbWidth() + carried.getBbWidth()) / 2)).add(0, -0.4, 0).subtract(carried.position());
        if (!carried.isAlive() || pull.length() > (pile ? HeavyTuning.PILE_GATHER : 4) || Unmoved.on(carried)) {
            carried = null;
            return;
        }
        carried.setDeltaMovement(pull.length() > 1.5 ? pull.normalize().scale(1.5) : pull);
        carried.hurtMarked = true;
        carried.fallDistance = 0f;
        CombatTicker.hold(carried, 3, ParryTuning.STAGGER_SLOW);
    }

    private void drop() {
        DoubleDown.missed(p);
        if (carried != null && carried.isAlive())
            CombatTicker.stagger(carried, 20, ParryTuning.STAGGER_SLOW);
    }

    /** The end of a Pile Driver: the body's own mass, armour and all, comes down on its head. */
    private void drive(float fall) {
        if (carried == null) {
            DoubleDown.missed(p); // it got loose on the way
            return;
        }
        float mass = BodyMass.of(carried) + BodyMass.worn(carried);
        Casts.ownWeight(p, carried, Math.min(HeavyTuning.PILE_MAX, mass * HeavyTuning.PILE_PER_MU + fall));
        if (carried.isAlive())
            Casts.stagger(p, carried, new Work(mass * FTuning.GRAVITY_BLOCKS_PER_S2 * 3f));
    }

    private void land() {
        float fell = (float) Math.max(0, top - p.getY()), blow = Casts.blow(p), fall = Math.min(FALL_MAX, fell * PER_BLOCK);
        Work work = new Work((BodyMass.of(p) + BodyMass.worn(p)) * FTuning.GRAVITY_BLOCKS_PER_S2 * Math.max(3f, fell));
        double radius = pile ? 1.5 : Casts.burst(p, RADIUS) + Stats.of(p, Stat.GROUND_REACH);
        if (pile)
            drive(fall);
        boolean hit = false;
        for (LivingEntity e : pile ? List.<LivingEntity>of() : Casts.near(p, p.position(), radius)) {
            if (e == carried)
                Casts.ownWeight(p, e, BodyMass.worn(e) * HeavyTuning.OWN_PER_MU);
            e.invulnerableTime = 0;
            hit |= e.hurt(p.damageSources().playerAttack(p), e == carried ? blow * CARRIED_SHARE + fall : (blow + fall) * NEAR_SHARE) || !e.isAlive(); // its own weight may have killed it
            if (Casts.stagger(p, e, work))
                StateMoves.land(p, "slam", e);
        }
        if (!pile && !hit)
            DoubleDown.missed(p); // nobody there, or every blow was guarded
        ServerLevel lv = p.serverLevel();
        Vec3 at = p.position().add(0, 0.2, 0);
        CastFx.smash(lv, at, 500, fell > 5);
        CastFx.pulse(lv, at, Vec3.ZERO, CastFx.EMBER, (float) radius, 8);
        CastFx.pulse(lv, at, Vec3.ZERO, 0xFFFFFF, 1.8f, 6);
        CastFx.shards(lv, at, CastFx.EMBER, 2.4f, 9);
        CastFx.sound(lv, at, FSounds.CAST_SLAM.get(), 1f, 1f);
        CombatCues.everyone(p, FSounds.FEEL_HEAVY.get(), FeelTuning.HEAVY_VOLUME, 0.9f);
    }
}

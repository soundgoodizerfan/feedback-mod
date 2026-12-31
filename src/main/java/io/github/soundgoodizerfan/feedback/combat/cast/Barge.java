// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Barge: a shoulder charge that stops on the first body it meets; with somebody in your hands they are the ram, and it goes through everyone. */
public final class Barge {

    /** STAND-INS: ticks and blocks a tick of the charge, how far off a body is met, the speed (m/s) a body flies per unit of your mass over its, the most, and the ram's hurt. */
    private static final int TICKS = 9;
    private static final double SPEED = 0.8;
    static final double REACH = 1.5;
    private static final float SPEED_PER_RATIO = 16f, MAX_SPEED = 32f, RAM_DAMAGE = 4f;
    /** Who is charging with somebody held: the grab leaves the held body's movement to the charge. */
    private static final Transient<Boolean> RAMMING = Transient.create(3);

    private Barge() {
    }

    public static boolean ramming(ServerPlayer p) {
        return RAMMING.size() > 0 && RAMMING.get(p.getUUID()) != null;
    }

    /** {@code p} moves the body they hold, this tick and the next few. */
    static void ram(ServerPlayer p) {
        RAMMING.put(p.getUUID(), true);
    }

    static boolean act(ServerPlayer p) {
        Vec3 way = p.getLookAngle().multiply(1, 0, 1);
        way = way.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0, p.getYRot()) : way.normalize();
        ServerLevel lv = p.serverLevel();
        int ticks = Casts.span(p, TICKS);
        CastFx.trail(lv, p, new Vec3(0, 1, 0), CastFx.STEEL, 0.15f, ticks);
        CastFx.sound(lv, p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.7f);
        run(p, way, Grabbing.held(p), new HashSet<>(), ticks, true);
        return true;
    }

    private static void run(ServerPlayer p, Vec3 way, LivingEntity held, Set<UUID> met, int left, boolean first) {
        if (left <= 0 || p.isPassenger() || !first && p.horizontalCollision)
            return;
        boolean ram = held != null && Grabbing.held(p) == held;
        p.setDeltaMovement(way.x * SPEED, p.getDeltaMovement().y, way.z * SPEED);
        p.hurtMarked = true;
        Vec3 front = p.position().add(way).add(0, 0.9, 0);
        if (ram) {
            ram(p);
            Vec3 to = p.position().add(way.scale(1.2)).subtract(held.position());
            held.setDeltaMovement(way.x * SPEED + to.x * 0.5, held.getDeltaMovement().y, way.z * SPEED + to.z * 0.5);
            held.hurtMarked = true;
            front = front.add(way);
        }
        for (LivingEntity e : near(p, front, REACH)) {
            if (e == held && ram || !met.add(e.getUUID()))
                continue;
            if (!ram && e instanceof ServerPlayer catcher && Catching.take(catcher, p, way.scale(SPEED)))
                return;
            strike(p, e, ram ? held : null, way);
            if (!ram)
                return;
        }
        later(p, 1, () -> run(p, way, held, met, left - 1, false));
    }

    /** A hot shield or chestplate burns the body it meets. */
    private static void shoulder(ServerPlayer p, LivingEntity t) {
        Touch body = Touch.body(p);
        if (body.band(p.level()) != HotContact.Band.NONE && Grabbing.sear(p, t, body.heat(p.level())))
            body.cool(p.level(), Cauterize.SPENT);
    }

    /** The charge meets {@code t}, with {@code ram} in hand or null. */
    static void strike(ServerPlayer p, LivingEntity t, LivingEntity ram, Vec3 way) {
        float mine = BodyMass.of(p) + BodyMass.worn(p), theirs = BodyMass.of(t) + BodyMass.worn(t);
        if (ram != null) {
            mine += BodyMass.of(ram) + BodyMass.worn(ram);
            ram.invulnerableTime = 0;
            ram.hurt(p.damageSources().playerAttack(p), RAM_DAMAGE);
            t.invulnerableTime = 0;
            t.hurt(p.damageSources().playerAttack(p), RAM_DAMAGE);
        }
        if (stagger(p, t, new Work(mine * FTuning.GRAVITY_BLOCKS_PER_S2)))
            StateMoves.land(p, "barge", t);
        if (ram == null)
            shoulder(p, t);
        double v = Mth.clamp(mine / Math.max(1f, theirs) * SPEED_PER_RATIO, 1f, MAX_SPEED) / FTuning.TICKS_PER_SECOND * Casts.power(p);
        Casts.fling(t, way.x * v, Math.min(0.5, v * 0.5), way.z * v);
        ServerLevel lv = p.serverLevel();
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.pulse(lv, c, way, CastFx.STEEL, 1.4f, 7);
        CastFx.shards(lv, c, CastFx.STEEL, 1f, 6);
        CastFx.sound(lv, c, FSounds.CAST_PUNCH.get(), 1f, 0.7f);
    }
}

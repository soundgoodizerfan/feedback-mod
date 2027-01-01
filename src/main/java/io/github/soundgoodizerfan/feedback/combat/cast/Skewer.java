// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Skewer: a charge with the point out. The first body met is carried along on it; a wall pins it there, hurt by the speed it came at. A body too
 * heavy to carry stops the fighter and takes the blow.
 */
final class Skewer {

    private final ServerPlayer p;
    private final Vec3 way, from;
    private LivingEntity carried;
    private int ticks, held;

    private Skewer(ServerPlayer p, Vec3 way) {
        this.p = p;
        this.way = way;
        this.from = p.position();
    }

    static boolean act(ServerPlayer p) {
        Vec3 way = p.getLookAngle().multiply(1, 0, 1);
        way = way.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0, p.getYRot()) : way.normalize();
        Skewer s = new Skewer(p, way);
        ServerLevel lv = p.serverLevel();
        CastFx.trail(lv, p, new Vec3(0, 1, 0), CastFx.STEEL, 0.12f, ShowTuning.SKEWER_TICKS);
        CastFx.sound(lv, p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.8f);
        s.tick();
        return true;
    }

    private void tick() {
        double gone = p.position().subtract(from).horizontalDistance();
        if (carried != null && (!carried.isAlive() || carried.level() != p.level() || Unmoved.on(carried) || carried.distanceTo(p) > 4))
            carried = null;
        // a wall ahead of the body on the point, or of the fighter with nothing on it
        if (carried != null && (held > 1 && !p.level().noCollision(carried, carried.getBoundingBox().move(way.scale(0.4)).deflate(0, 0.1, 0))
                || held > 1 && p.horizontalCollision)) {
            pin();
            return;
        }
        if (ticks >= ShowTuning.SKEWER_TICKS || gone >= ShowTuning.SKEWER_BLOCKS || p.isPassenger() || carried == null && ticks > 1 && p.horizontalCollision
                || carried instanceof Player && held >= ShowTuning.SKEWER_PIN_PLAYER) {
            stop();
            return;
        }
        ticks++;
        p.setDeltaMovement(way.x * ShowTuning.SKEWER_SPEED, p.getDeltaMovement().y, way.z * ShowTuning.SKEWER_SPEED);
        p.hurtMarked = true;
        if (carried == null && !meet())
            return;
        if (carried != null) {
            held++;
            Vec3 to = p.position().add(way.scale(1.3)).subtract(carried.position());
            carried.setDeltaMovement(way.x * ShowTuning.SKEWER_SPEED + to.x * 0.5, carried.getDeltaMovement().y, way.z * ShowTuning.SKEWER_SPEED + to.z * 0.5);
            carried.hurtMarked = true;
            carried.fallDistance = 0f;
            CombatTicker.hold(carried, 3, ParryTuning.STAGGER_SLOW);
        }
        Casts.later(p, 1, this::tick);
    }

    /** Takes up the first body in front. @return false when the charge stops on it */
    private boolean meet() {
        for (LivingEntity e : Casts.near(p, p.position().add(way).add(0, 0.9, 0), ShowTuning.SKEWER_NEAR)) {
            if (Unmoved.on(e) || e.isPassenger() || e.isVehicle()
                    || BodyMass.of(e) + BodyMass.worn(e) > (BodyMass.of(p) + BodyMass.worn(p)) * ShowTuning.SKEWER_CARRY) {
                blow(e);
                stop();
                return false;
            }
            carried = e;
            CastFx.sound(p.serverLevel(), e.position(), FSounds.CAST_PUNCH.get(), 1f, 0.9f);
            return true;
        }
        return true;
    }

    private void blow(LivingEntity e) {
        float dmg = (float) (Casts.blow(p) + ShowTuning.SKEWER_SPEED * ShowTuning.SKEWER_WALL);
        p.swing(InteractionHand.MAIN_HAND, true);
        if (Casts.commit(p, e, dmg))
            Casts.stagger(p, e, new Work(dmg * ParryTuning.WORK_PER_DAMAGE));
        Vec3 c = e.getBoundingBox().getCenter();
        CastFx.shards(p.serverLevel(), c, CastFx.STEEL, 1.4f, 7);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_PUNCH.get(), 1f, 0.7f);
        Feedback.LOGGER.info("[skewer] {} takes {}", e.getName().getString(), dmg);
    }

    private void pin() {
        LivingEntity t = carried;
        blow(t);
        if (t.isAlive() && !Unmoved.on(t)) {
            // a player is carried and held a second in all, whatever the fighter's stats
            int n = t instanceof Player ? Math.max(1, ShowTuning.SKEWER_PIN_PLAYER - held) : Disorder.lasts(p, ShowTuning.SKEWER_PIN);
            Casts.fling(t, 0, 0, 0);
            Hobble.put(t, n, 1);
            StateMoves.land(p, SkillKey.SKEWER, t);
            FightStates.put(t, FightState.PINNED, n, p);
        }
        stop();
    }

    private void stop() {
        p.setDeltaMovement(0, p.getDeltaMovement().y, 0);
        p.hurtMarked = true;
    }
}

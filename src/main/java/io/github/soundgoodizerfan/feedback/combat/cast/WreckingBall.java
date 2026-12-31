// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.grab.GrabTuning;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.kick.Launches;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Wrecking Ball, held: the body in the fighter's hands goes out on the line and round them, faster and faster, into everyone near, and flies along the look when let go. */
final class WreckingBall {

    static final Casts.Hold HOLD = new Casts.Hold(LineTuning.BALL_DRAIN, p -> Lines.of(p) instanceof Ball, WreckingBall::letGo);

    private WreckingBall() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = Grabbing.held(p);
        if (t == null || Allies.of(p, t) || t instanceof Player other && !p.canHarmPlayer(other))
            return Casts.refuse(p, "wrecking_ball");
        WinchDrive w = Lines.drive(p, SkillKey.WRECKING_BALL);
        if (w == null)
            return false;
        int left = t instanceof Player ? GrabTuning.PLAYER_TICKS - Grabbing.heldFor(p) : LineTuning.BALL_TICKS;
        Grabbing.drop(p);
        double top = LineTuning.BALL_SPEED * Math.min(1, Lines.rate(w, t) / LineTuning.BALL_WINDS);
        Lines.out(new Ball(p, t, top, left), new Tether.Anchor.OnEntity(p.getId()), LineTuning.BALL_FAR);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHIRL.get(), 1f, 0.6f);
        return true;
    }

    private static void letGo(ServerPlayer p) {
        if (Lines.of(p) instanceof Ball b) {
            Lines.cut(p);
            if (p.isAlive() && !p.hasDisconnected() && !Lines.busy(p)) // else the line only drops it
                b.hurl();
        }
    }

    private static final class Ball extends Lines.Line {
        private final double top;
        private final int left;
        private final Map<UUID, Integer> met = new HashMap<>();
        private double angle, speed;

        Ball(ServerPlayer p, LivingEntity t, double top, int left) {
            super(p, t);
            this.top = top;
            this.left = left;
            this.angle = Math.atan2(t.getZ() - p.getZ(), t.getX() - p.getX());
        }

        @Override
        boolean tick() {
            if (Lines.busy(by) || Unmoved.on(body) || !WinchDrive.run(by, 1))
                return false;
            if (ticks >= left) {
                if (!(body instanceof Player)) // a player has slipped free
                    hurl();
                return false;
            }
            double share = Math.min(1, ticks / (double) LineTuning.BALL_TICKS);
            double arm = Mth.lerp(Math.min(1, share * 3), LineTuning.BALL_NEAR, LineTuning.BALL_FAR) + body.getBbWidth() / 2;
            speed = top * Mth.lerp(share, 0.35, 1);
            angle += speed / arm;
            Vec3 v = by.position().add(Math.cos(angle) * arm, LineTuning.BALL_UP, Math.sin(angle) * arm).subtract(body.position());
            double most = speed * 1.6 + 0.2, k = v.length() > most ? most / v.length() : 1;
            if (ticks > 2 && !body.level().noBlockCollision(body, body.getBoundingBox().inflate(-0.05).move(v.scale(k)))) {
                wall();
                return false;
            }
            Casts.fling(body, v.x * k, v.y * k, v.z * k);
            body.setOnGround(false);
            body.resetFallDistance();
            CombatTicker.hold(body, 2, ParryTuning.STAGGER_SLOW);
            if (ticks % 10 == 0)
                Hobble.slow(by, 12, LineTuning.BALL_SLOW);
            strike();
            if (ticks % 12 == 0)
                CastFx.sound(by.serverLevel(), body.position(), FSounds.CAST_WHOOSH.get(), 0.6f, (float) (0.6 + 0.4 * share));
            return true;
        }

        private void strike() {
            Vec3 way = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
            for (LivingEntity e : Casts.near(by, body.getBoundingBox().getCenter(), body.getBbWidth() + 2)) {
                if (e == body || !body.hasLineOfSight(e) || !e.getBoundingBox().intersects(body.getBoundingBox().inflate(LineTuning.BALL_STRIKE)) || ticks < met.getOrDefault(e.getUUID(), 0))
                    continue;
                met.put(e.getUUID(), ticks + LineTuning.BALL_AGAIN);
                float hurt = (float) Math.min(LineTuning.BALL_MOST, LineTuning.BALL_HURT * speed * Lines.mass(body) / 100);
                Casts.ownWeight(by, e, hurt);
                Casts.stagger(by, e, new Work(Lines.mass(body) * (float) speed * FTuning.GRAVITY_BLOCKS_PER_S2));
                double off = Math.min(1.2, speed * Lines.mass(body) / Lines.mass(e));
                Casts.fling(e, way.x * off, 0.3, way.z * off);
                CastFx.pulse(by.serverLevel(), e.getBoundingBox().getCenter(), way, CastFx.STEEL, 1.4f, 7);
                CastFx.sound(by.serverLevel(), e.position(), FSounds.CAST_PUNCH.get(), 0.9f, 0.8f);
            }
        }

        private void wall() {
            Casts.fling(body, 0, 0, 0);
            Casts.stagger(by, body, new Work(Lines.mass(body) * (float) speed * FTuning.GRAVITY_BLOCKS_PER_S2));
            Casts.ownWeight(by, body, (float) (speed * LineTuning.BALL_WALL));
            CastFx.debris(by.serverLevel(), body.getBoundingBox().getCenter(), 10, 0.5);
            CastFx.sound(by.serverLevel(), body.position(), FSounds.CAST_PUNCH.get(), 1f, 0.5f);
        }

        /** Along the look, as fast as it was going round and more. */
        void hurl() {
            Vec3 v = by.getLookAngle().scale(Math.max(GrabTuning.THROW_MIN, speed * LineTuning.BALL_THROW * Casts.power(by)));
            Casts.fling(body, v.x, Mth.clamp(v.y, 0.3, GrabTuning.THROW_UP_MAX), v.z);
            body.setOnGround(false);
            body.setLastHurtByPlayer(by);
            StateMoves.land(by, SkillKey.WRECKING_BALL, body);
            Launches.launchThrown(by, body, true);
        }

        @Override
        void end() {
            Grabbing.markLetGo(body);
            CombatTicker.steady(body);
        }
    }
}

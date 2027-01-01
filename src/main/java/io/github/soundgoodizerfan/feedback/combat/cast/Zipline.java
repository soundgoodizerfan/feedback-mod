// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Zipline: the winch's line strung from where the fighter stands to a far block, ridden toward that end by them and any ally who jumps to it. */
final class Zipline {

    private Zipline() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p))
            return Casts.refuse(p, "move_barred");
        WinchDrive w = Lines.drive(p, SkillKey.ZIPLINE);
        if (w == null)
            return false;
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(MoveTuning.ZIP_REACH * w.line()));
        BlockHitResult hit = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 from = p.position().add(0, MoveTuning.ZIP_HIGH, 0), to = hit.getLocation();
        if (hit.getType() == HitResult.Type.MISS || from.distanceTo(to) < MoveTuning.ZIP_LEAST || !WinchDrive.run(p, 1))
            return Casts.refuse(p, "zipline_block");
        Strung s = new Strung(p, from, to);
        Lines.out(s, new Tether.Anchor.Span(from, to), from.distanceTo(to));
        if (!p.isShiftKeyDown())
            s.board(p);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.5f);
        CastFx.sound(p.serverLevel(), to, FSounds.CAST_LOCK.get(), 1f, 1.2f);
        Feedback.LOGGER.info("[zipline] {} strings {} blocks", p.getScoreboardName(), Math.round(from.distanceTo(to)));
        return true;
    }

    private static final class Strung extends Lines.Line {
        private final Vec3 from, way;
        private final double length;
        /** Who rides, at what speed; and who has left it, and when. */
        private final Map<LivingEntity, Double> riders = new HashMap<>();
        private final Map<LivingEntity, Integer> left = new HashMap<>();

        Strung(ServerPlayer p, Vec3 from, Vec3 to) {
            super(p, p);
            this.from = from;
            this.length = from.distanceTo(to);
            this.way = to.subtract(from).normalize();
        }

        private void board(LivingEntity e) {
            riders.put(e, Mth.clamp(e.getKnownMovement().dot(way), MoveTuning.ZIP_SPEED, MoveTuning.ZIP_TOP));
        }

        @Override
        boolean tick() {
            if (ticks >= MoveTuning.ZIP_TICKS || !WinchDrive.run(by, 1))
                return false;
            Vec3 to = from.add(way.scale(length));
            for (LivingEntity e : by.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1),
                    e -> e.isAlive() && !e.isSpectator() && (e == by || !e.onGround() && Allies.of(by, e))))
                if (!riders.containsKey(e) && !e.isShiftKeyDown() && !e.isPassenger() && ticks - left.getOrDefault(e, -MoveTuning.ZIP_AGAIN) >= MoveTuning.ZIP_AGAIN
                        && touches(e, to)) {
                    board(e);
                    CastFx.sound(by.serverLevel(), e.position(), FSounds.CAST_WHOOSH.get(), 0.6f, 1.6f);
                }
            for (Iterator<Map.Entry<LivingEntity, Double>> it = riders.entrySet().iterator(); it.hasNext(); ) {
                var r = it.next();
                if (!ride(r)) {
                    left.put(r.getKey(), ticks);
                    it.remove();
                }
            }
            return true;
        }

        private boolean touches(LivingEntity e, Vec3 to) {
            AABB box = e.getBoundingBox().inflate(0.3);
            return box.contains(from) || box.clip(from, to).isPresent();
        }

        /** Carries one rider a tick along. @return whether they stay on. */
        private boolean ride(Map.Entry<LivingEntity, Double> r) {
            LivingEntity e = r.getKey();
            if (!e.isAlive() || e.isRemoved() || e.level() != by.level() || e.isShiftKeyDown() || e.isPassenger()
                    || CombatState.of(e).phase() == CombatPhase.STAGGER)
                return false;
            Vec3 hang = new Vec3(0, MoveTuning.ZIP_HANG, 0);
            double t = Mth.clamp(e.position().add(hang).subtract(from).dot(way), 0, length);
            if (t >= length - MoveTuning.ZIP_END)
                return false;
            double speed = Mth.clamp(r.getValue() - way.y * MoveTuning.ZIP_FALL, MoveTuning.ZIP_SPEED, MoveTuning.ZIP_TOP);
            r.setValue(speed);
            Vec3 v = way.scale(speed).add(from.add(way.scale(t)).subtract(hang).subtract(e.position()).scale(0.3));
            if (!e.level().noBlockCollision(e, e.getBoundingBox().deflate(0.05).move(v)) && t > 1)
                return false;
            if (e instanceof ServerPlayer rider)
                Moves.go(rider, v);
            else {
                Casts.fling(e, v.x, v.y, v.z);
                e.resetFallDistance();
            }
            return true;
        }
    }
}

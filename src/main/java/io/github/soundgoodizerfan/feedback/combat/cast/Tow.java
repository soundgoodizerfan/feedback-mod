// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Tow: a line to an ally, who takes it by jumping, or by looking at you and moving, and is then drawn along behind you. Sneaking lets go. */
final class Tow {

    private Tow() {
    }

    static boolean act(ServerPlayer p) {
        WinchDrive w = Lines.drive(p, SkillKey.TOW);
        if (w == null)
            return false;
        LivingEntity t = Casts.friend(p, LineTuning.REACH * w.line(), e -> Allies.of(p, e) && !e.isPassenger());
        if (t == null || Unmoved.on(t))
            return Casts.refuse(p, "no_ally");
        Lines.out(new Towline(p, t, LineTuning.REACH * w.line(), Casts.span(p, TeamTuning.TOW_TICKS)), new Tether.Anchor.OnEntity(p.getId()), p.distanceTo(t));
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_LOCK.get(), 0.8f, 1.2f);
        Feedback.LOGGER.info("[tow] {} offers {} the line", p.getScoreboardName(), t.getScoreboardName());
        return true;
    }

    private static final class Towline extends Lines.Line {
        private final double reach;
        private final int lasts;
        /** The line's tick it was taken at, -1 while it is only offered. */
        private int taken = -1;
        private boolean grounded;

        Towline(ServerPlayer p, LivingEntity t, double reach, int lasts) {
            super(p, t);
            this.reach = reach;
            this.lasts = lasts;
            grounded = t.onGround();
        }

        @Override
        float kind() {
            return Tether.CARRY;
        }

        @Override
        boolean tick() {
            if (!Allies.of(by, body) || body.isShiftKeyDown() || body.isPassenger() || Unmoved.on(body) || Lines.busy(by) || by.isFallFlying()
                    || by.getAbilities().flying || body.distanceTo(by) > reach * 1.5 || !WinchDrive.run(by, 1))
                return false;
            if (taken < 0) {
                Vec3 moved = body.getKnownMovement(), to = by.getEyePosition().subtract(body.getEyePosition()).normalize();
                boolean jumped = grounded && !body.onGround() && moved.y > 0.1;
                boolean comes = body.getLookAngle().dot(to) > TeamTuning.TOW_LOOKING && moved.horizontalDistance() > TeamTuning.TOW_MOVING;
                grounded = body.onGround();
                if (!jumped && !comes)
                    return ticks < TeamTuning.TOW_OFFER;
                taken = ticks;
                Feedback.LOGGER.info("[tow] {} takes {}'s line", body.getScoreboardName(), by.getScoreboardName());
            }
            if (ticks - taken >= lasts)
                return false;
            Vec3 gap = by.position().subtract(body.position());
            double far = gap.horizontalDistance();
            if (far <= TeamTuning.TOW_LENGTH)
                return true;
            double speed = Math.min(LineTuning.TOP, by.getKnownMovement().horizontalDistance() + (far - TeamTuning.TOW_LENGTH) * TeamTuning.TOW_CLOSE);
            // a hop over a step they are dragged into; else their own rise and fall
            double up = body.onGround() && (body.horizontalCollision || gap.y > 0.6) ? 0.42 : body.getKnownMovement().y;
            Casts.fling(body, gap.x / far * speed, up, gap.z / far * speed);
            return true;
        }
    }
}

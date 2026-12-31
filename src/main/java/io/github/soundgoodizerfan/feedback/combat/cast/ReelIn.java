// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Reel In and Rescue Line: the winch snaps a line to the body looked at and draws the lighter of the two to the other. Reel In ends with a foe in
 * the fighter's hands, or the fighter at the feet of one heavier; Rescue Line sets an ally down beside the fighter, unhurt by the fall.
 */
final class ReelIn {

    private ReelIn() {
    }

    static boolean act(ServerPlayer p) {
        if (Grabbing.holding(p))
            return Casts.refuse(p, "reel_in_hands");
        WinchDrive w = Lines.drive(p, SkillKey.REEL_IN);
        if (w == null)
            return false;
        LivingEntity t = Casts.ahead(p, LineTuning.REACH * w.line(), LineTuning.AIM);
        if (t == null || !p.hasLineOfSight(t))
            return Casts.refuse(p, "winch_nobody");
        if (Unmoved.on(t))
            return Casts.refuse(p, "grab_unmoved");
        snap(p, t, w, false);
        return true;
    }

    static boolean rescue(ServerPlayer p) {
        WinchDrive w = Lines.drive(p, SkillKey.RESCUE_LINE);
        if (w == null)
            return false;
        LivingEntity t = Casts.friend(p, LineTuning.REACH * w.line(), e -> Allies.tends(p, e) && !e.isPassenger());
        if (t == null || Unmoved.on(t))
            return Casts.refuse(p, "no_ally");
        snap(p, t, w, true);
        return true;
    }

    private static void snap(ServerPlayer p, LivingEntity t, WinchDrive w, boolean friend) {
        boolean mine = Lines.mass(t) > Lines.mass(p) || t.isPassenger() || t.isVehicle();
        LivingEntity body = mine ? p : t, end = mine ? t : p;
        Lines.out(new Draw(p, body, end, Lines.rate(w, body), friend), new Tether.Anchor.OnEntity(end.getId()), p.distanceTo(t));
        CastFx.streak(p.serverLevel(), p.position().add(0, 1.1, 0), t.getBoundingBox().getCenter(), friend ? CastFx.GOLD : CastFx.STEEL, 0.06f, 6);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.5f);
    }

    private static final class Draw extends Lines.Line {
        private final LivingEntity end;
        private final double speed;
        private final boolean friend;
        private double gap = Double.MAX_VALUE;
        private int stuck;

        Draw(ServerPlayer p, LivingEntity body, LivingEntity end, double speed, boolean friend) {
            super(p, body);
            this.end = end;
            this.speed = speed;
            this.friend = friend;
        }

        @Override
        boolean tick() {
            if (!end.isAlive() || end.isRemoved() || end.level() != body.level() || Lines.busy(by) || Unmoved.on(body)
                    || ticks > LineTuning.DRAW_TICKS || !WinchDrive.run(by, 1))
                return false;
            double now = body.distanceTo(end);
            double near = friend || body == by ? LineTuning.BESIDE + end.getBbWidth() / 2 : LineTuning.HANDS;
            if (now <= near) {
                arrive();
                return false;
            }
            stuck = now > gap - 0.02 ? stuck + 1 : 0;
            gap = Math.min(gap, now);
            if (stuck > LineTuning.STUCK_TICKS)
                return false;
            Vec3 way = body.position().subtract(end.position());
            Lines.draw(body, end.position().add(way.scale((near - 0.3) / way.length())), speed);
            return true;
        }

        @Override
        float kind() {
            return friend || body == by ? Tether.CARRY : 0f;
        }

        private void arrive() {
            Casts.fling(body, 0, 0, 0);
            if (friend || body == by || Grabbing.holding(by) || Grabbing.justLetGo(body) || !Grabbing.canLift(by, body))
                return;
            Grabbing.hold(by, body, SkillKey.REEL_IN);
            CastFx.sound(by.serverLevel(), body.position(), FSounds.CAST_PUNCH.get(), 0.7f, 1.1f);
        }

        @Override
        void end() {
            Fastball.carry(by, body, 0); // what the line lifted it does not drop
        }
    }
}

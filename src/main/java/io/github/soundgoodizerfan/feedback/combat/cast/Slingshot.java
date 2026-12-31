// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Slingshot: the line hooks a body and the fighter swings half round it, wound in as they go, and leaves with the speed they came with. */
final class Slingshot {

    private Slingshot() {
    }

    static boolean act(ServerPlayer p) {
        WinchDrive w = Lines.drive(p, SkillKey.SLINGSHOT);
        if (w == null)
            return false;
        LivingEntity t = Casts.ahead(p, LineTuning.SLING_REACH * w.line(), 0.8);
        if (t == null || !p.hasLineOfSight(t))
            return Casts.refuse(p, "winch_nobody");
        Vec3 out = p.position().subtract(t.position()).multiply(1, 0, 1);
        if (out.lengthSqr() < 1e-3 || Unmoved.on(p))
            return Casts.refuse(p, "winch_nobody");
        Vec3 going = p.getKnownMovement().multiply(1, 0, 1), look = p.getLookAngle().multiply(1, 0, 1);
        double speed = Mth.clamp(going.length(), LineTuning.SLING_LEAST, LineTuning.SLING_MOST);
        // Round the side they already lean to: by their movement, else by where they look past the body.
        Vec3 lean = going.length() > 0.05 ? going : look;
        double side = out.x * lean.z - out.z * lean.x >= 0 ? 1 : -1;
        Lines.out(new Swing(p, t, Math.atan2(out.z, out.x), out.length(), speed, side, Lines.rate(w, p)), new Tether.Anchor.OnEntity(t.getId()), out.length());
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.6, 0), CastFx.SHADOW, 0.16f, 20);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.3f);
        return true;
    }

    private static final class Swing extends Lines.Line {
        private final LivingEntity hub;
        private final double speed, side, wind;
        private double angle, arm, turned;

        Swing(ServerPlayer p, LivingEntity hub, double angle, double arm, double speed, double side, double wind) {
            super(p, p);
            this.hub = hub;
            this.angle = angle;
            this.arm = arm;
            this.speed = speed;
            this.side = side;
            this.wind = wind;
        }

        @Override
        boolean tick() {
            if (!hub.isAlive() || hub.isRemoved() || hub.level() != by.level() || Lines.busy(by) || ticks > LineTuning.SLING_TICKS
                    || !WinchDrive.run(by, 1))
                return false;
            // Steered from where they are, not from where they should be: a player's own client moves them, a few ticks behind.
            Vec3 out = by.position().subtract(hub.position()).multiply(1, 0, 1);
            double now = Math.atan2(out.z, out.x), gone = Mth.wrapDegrees(Math.toDegrees(now - angle)) * side;
            turned += Math.toRadians(gone);
            angle = now;
            Vec3 along = new Vec3(-Math.sin(angle) * side, 0, Math.cos(angle) * side);
            if (turned >= LineTuning.SLING_TURN) {
                by.setDeltaMovement(along.x * speed, LineTuning.SLING_HOP, along.z * speed);
                by.hurtMarked = true;
                return false;
            }
            // Looked for ahead: the server never sees a player run into a wall, only stop.
            if (!by.level().noBlockCollision(by, by.getBoundingBox().inflate(-0.05).move(along.scale(speed))))
                return false;
            double near = LineTuning.SLING_NEAR + hub.getBbWidth() / 2;
            arm = arm > near ? Math.max(near, arm - Math.min(wind, speed) * 0.7) : arm;
            // The pull that bends a straight run into the circle, and what brings them onto it.
            double in = speed * speed / Math.max(near, arm) + Mth.clamp((out.length() - arm) * LineTuning.SLING_HOLD, -speed, speed);
            by.setDeltaMovement(along.x * speed - Math.cos(angle) * in, Mth.clamp((hub.getY() + 0.5 - by.getY()) * 0.25, -0.4, 0.4),
                    along.z * speed - Math.sin(angle) * in);
            by.hurtMarked = true;
            by.resetFallDistance();
            return true;
        }
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.UUID;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.combat.tether.Tethers;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The winch module's line, the same from the suit's chest and from the exo bracer: finds what the wearer aims at (a body within range,
 * else a block) and puts a tether on it. A body lighter than the wearer comes to them, a heavier one (or a block) brings the wearer to it;
 * the speed is the drum's, the pull the drive against the mass moved.
 */
final class Winch {

    private Winch() {
    }

    /** A line that is out: the tether's source and the entity id of the body carrying it. */
    record Line(UUID src, int body) {
    }

    /** Puts a line on what the wearer aims at, with the winch figures of module array {@code m}; null when there is nothing to catch. */
    @Nullable
    static Line start(ServerPlayer p, float[] m) {
        float power = m[SuitModules.REEL], drum = SuitModules.arg(m, SuitModules.REEL), line = Math.max(0.1f, SuitModules.extra(m, SuitModules.REEL));
        double range = SuitTuning.REEL_RANGE * Math.min(1.5f, line);
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity target = null;
        double best = range * range;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye.add(look.scale(range))).inflate(2),
                e -> e != p && e.isAlive() && !e.isSpectator())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.lengthSqr();
            if (d < best && to.normalize().dot(look) > 0.97) {
                best = d;
                target = e;
            }
        }
        float speed = SuitTuning.REEL_SPEED * power * (0.3f + drum), force = SuitTuning.REEL_PULL * power * (1.2f - drum);
        UUID src = p.getUUID();
        int maxTicks = 20 * 20;
        if (target != null) {
            float mt = BodyMass.of(target) + BodyMass.worn(target);
            float mp = BodyMass.of(p) + BodyMass.worn(p);
            float dist = (float) Math.sqrt(best);
            LivingEntity body = mt < mp ? target : p;
            LivingEntity anchor = body == p ? target : p;
            float rate = Math.min(speed, force / Math.max(1f, Math.min(mt, mp)));
            Tethers.add(body, new Tether(src, new Tether.Anchor.OnEntity(anchor.getId()), dist + 2f, rate, 1f, new Tether.Release(1.8, maxTicks)));
            return new Line(src, body.getId());
        }
        var hit = p.pick(range, 1f, false);
        if (!(hit instanceof BlockHitResult bh) || bh.getType() == HitResult.Type.MISS)
            return null;
        float mp = BodyMass.of(p) + BodyMass.worn(p);
        Tethers.add(p, new Tether(src, new Tether.Anchor.OnBlock(bh.getBlockPos()), (float) eye.distanceTo(bh.getLocation()) + 2f,
                Math.min(speed, force / Math.max(1f, mp)), 1f, new Tether.Release(1.8, maxTicks)));
        return new Line(src, p.getId());
    }

    /** Lets a line go; nothing for a null one. */
    static void stop(ServerPlayer p, @Nullable Line line) {
        if (line != null && p.level().getEntity(line.body()) instanceof LivingEntity body)
            Tethers.remove(body, line.src());
    }
}

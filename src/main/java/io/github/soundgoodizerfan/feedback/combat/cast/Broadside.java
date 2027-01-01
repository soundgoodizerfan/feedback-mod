// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Broadside: every mounted gun at once where you look; unless you stand Planted, their recoil throws you back. */
final class Broadside {

    private Broadside() {
    }

    static boolean act(ServerPlayer p) {
        if (!SuitServer.live(p))
            return Casts.refuse(p, "power");
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), far = eye.add(look.scale(FightTuning.BROADSIDE_AIM));
        HitResult block = p.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        var body = Casts.ahead(p, FightTuning.BROADSIDE_AIM, 0.995);
        Vec3 aim = body != null && p.hasLineOfSight(body) ? body.getBoundingBox().getCenter()
                : block.getType() == HitResult.Type.MISS ? far : block.getLocation();
        boolean planted = Planted.holds(p);
        float impulse = SuitMounts.salvo(p, i -> aim);
        if (impulse < 0)
            return Casts.refuse(p, "mounts");
        double speed = planted ? 0 : Math.min(FightTuning.RECOIL_MOST,
                impulse / (BodyMass.of(p) + BodyMass.worn(p)) * FightTuning.RECOIL_GAIN / FTuning.TICKS_PER_SECOND);
        if (speed > 0) {
            p.setDeltaMovement(look.scale(-speed).add(0, speed / 3, 0));
            p.hurtMarked = true;
            p.fallDistance = 0f;
        }
        Feedback.LOGGER.info("[broadside] {} impulse={} leap={}", p.getScoreboardName(), impulse, speed);
        return true;
    }
}

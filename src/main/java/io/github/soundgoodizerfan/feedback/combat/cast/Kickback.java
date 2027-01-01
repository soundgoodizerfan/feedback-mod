// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Kickback: a shot fired in the air, whose recoil throws the fighter the other way. */
final class Kickback {

    private Kickback() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p))
            return Casts.refuse(p, "move_barred");
        if (p.onGround() || p.isInWater())
            return Casts.refuse(p, "kickback_ground");
        ItemStack gun = p.getMainHandItem();
        GunFigures f = GunItem.figures(gun);
        if (f == null)
            return false;
        double momentum = f.impulse();
        Vec3 moving = p.getKnownMovement(), look = p.getLookAngle();
        if (!GunShots.triggerHeard(p.serverLevel(), p, gun, p.getYRot(), p.getXRot(), System.currentTimeMillis(), false, InteractionHand.MAIN_HAND))
            return Casts.refuse(p, "kickback_shot");
        double speed = Mth.clamp(momentum / (BodyMass.of(p) + BodyMass.worn(p)) / 20, MoveTuning.KICK_LEAST, MoveTuning.KICK_MOST);
        Vec3 v = moving.scale(0.5).add(look.scale(-speed));
        Moves.forgive(p);
        Moves.go(p, v);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.9, 0), CastFx.EMBER, 0.12f, 8);
        Feedback.LOGGER.info("[kickback] {} thrown at {}", p.getScoreboardName(), speed);
        return true;
    }
}

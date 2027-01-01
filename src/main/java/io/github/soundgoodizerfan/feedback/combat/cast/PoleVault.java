// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.MoveGear;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Pole Vault: a long weapon planted at a run, and the fighter goes up its length and over with their speed. */
final class PoleVault {

    private PoleVault() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p) || p.isInWater())
            return Casts.refuse(p, "move_barred");
        if (!p.onGround() || Moves.speed(p) < MoveTuning.WALK && !p.isSprinting())
            return Casts.refuse(p, "pole_vault_run");
        double height = MoveTuning.VAULT_BASE + MoveTuning.VAULT_PER_HAFT * MoveGear.haft(p.getMainHandItem());
        // the take-off speed that reaches that height under the game's fall
        double up = Math.sqrt(0.17 * height) + 0.03, speed = Math.max(MoveTuning.VAULT_LEAST, Moves.speed(p));
        Vec3 way = Moves.way(p);
        Moves.forgive(p);
        Moves.go(p, new Vec3(way.x * speed, up, way.z * speed));
        CastFx.clip(p, "two_handed_slam", CastFx.TWO, 10, 4);
        CastFx.debris(p.serverLevel(), p.position().add(way), 10, 0.2);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.8f);
        Feedback.LOGGER.info("[pole_vault] {} up {} blocks", p.getScoreboardName(), height);
        return true;
    }
}

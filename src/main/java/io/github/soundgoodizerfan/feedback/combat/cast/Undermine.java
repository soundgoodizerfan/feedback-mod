// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Undermine: the ground under a body and all who stand near it gives, and holds their legs. No block changes. */
final class Undermine {

    private Undermine() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = Casts.ahead(p, AfflictTuning.SINK_RANGE, 0.8);
        if (t == null || !t.onGround() || !p.hasLineOfSight(t))
            return Casts.refuse(p, "undermine");
        Vec3 c = t.position();
        double reach = Casts.reach(p, AfflictTuning.SINK_REACH);
        for (LivingEntity e : Casts.near(p, c, reach)) {
            if (!e.onGround() || e.distanceToSqr(c) > reach * reach
                    || Hobble.pin(p, e, Casts.span(p, AfflictTuning.SINK_TICKS), AfflictTuning.SINK_SLOW) == null)
                continue;
            e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
            e.hurtMarked = true;
            Disorder.afflicted(p, e);
            StateMoves.land(p, "undermine", e);
            CastFx.debris(p.serverLevel(), e.position(), 10, 0.4);
        }
        ServerLevel lv = p.serverLevel();
        CastFx.crack(lv, c.add(0, 0.1, 0), Vec3.ZERO, CastFx.EMBER, (float) reach, AfflictTuning.SINK_TICKS);
        CastFx.sound(lv, c, FSounds.CAST_ROOT.get(), 1f, 0.8f);
        CastFx.sound(lv, c, FSounds.CAST_CRACK.get(), 0.8f, 0.7f);
        return true;
    }
}

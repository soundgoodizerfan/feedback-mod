// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** Split Fire: each mounted gun takes its own marked body in sight, and shares when there are more guns than marks. No mark is spent. */
final class SplitFire {

    private SplitFire() {
    }

    static boolean act(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        List<LivingEntity> marked = Casts.near(p, p.position(), FightTuning.SPLIT_RANGE).stream()
                .filter(e -> FightStates.source(e, FightState.MARKED).filter(p.getUUID()::equals).isPresent() && p.hasLineOfSight(e))
                .sorted(Comparator.comparingDouble(e -> -e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look)))
                .toList();
        if (marked.isEmpty())
            return Casts.refuse(p, "no_marks");
        if (!SuitServer.live(p))
            return Casts.refuse(p, "power");
        if (SuitMounts.salvo(p, i -> marked.get(i % marked.size()).getBoundingBox().getCenter()) < 0)
            return Casts.refuse(p, "mounts");
        Feedback.LOGGER.info("[split_fire] {} across {} marks", p.getScoreboardName(), marked.size());
        return true;
    }
}

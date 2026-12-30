// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Drag In: everyone near is pulled off balance toward the fighter; a heavier body comes less far. */
final class DragIn {

    private DragIn() {
    }

    static boolean act(ServerPlayer p) {
        double reach = Casts.burst(p, AfflictTuning.DRAG_REACH);
        List<LivingEntity> all = Casts.near(p, p.position().add(0, 1, 0), reach);
        all.removeIf(e -> e.distanceTo(p) > reach + e.getBbWidth() / 2 || !p.hasLineOfSight(e));
        if (all.isEmpty())
            return Casts.refuse(p, "nobody_near");
        float mine = BodyMass.of(p) + BodyMass.worn(p);
        for (LivingEntity e : all) {
            Vec3 to = p.position().subtract(e.position()).multiply(1, 0, 1);
            double gap = Math.max(0, to.length() - 1.5);
            double speed = Math.min(AfflictTuning.DRAG_MAX, gap * AfflictTuning.DRAG_PER_BLOCK) * Math.min(1f, mine / (BodyMass.of(e) + BodyMass.worn(e))) * Casts.power(p);
            Vec3 v = to.lengthSqr() < 1e-6 ? Vec3.ZERO : to.normalize().scale(speed);
            Casts.fling(e, v.x, 0.2, v.z);
            if (CombatTicker.stagger(e, Disorder.lasts(p, AfflictTuning.DRAG_TICKS), ParryTuning.STAGGER_SLOW)) {
                Disorder.afflicted(p, e);
                StateMoves.land(p, "drag_in", e);
            }
            CastFx.streak(p.serverLevel(), e.getBoundingBox().getCenter(), p.position().add(0, 1, 0), CastFx.SHADOW, 0.1f, 8);
        }
        CastFx.gather(p.serverLevel(), p.position().add(0, 1, 0), CastFx.SHADOW, (float) reach, 8);
        CastFx.sound(p.serverLevel(), p.position().add(0, 1, 0), FSounds.CAST_WHIRL.get(), 1f, 0.7f);
        return true;
    }
}

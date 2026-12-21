// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import io.github.soundgoodizerfan.feedback.core.FTuning;

import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Stomp: the whole of your weight on something already knocked off its feet. */
final class Stomp {

    private Stomp() {
    }

    /** Stomp: on the pinned thing within reach, your mass comes down as damage, half again over the plain fall (the weight set on a body that cannot move). Nothing that is free will take it. */
    static boolean act(ServerPlayer p) {
        LivingEntity t = Combo.target(p, "stomp", 3);
        if (t == null)
            return false;
        float mass = BodyMass.of(p) + BodyMass.worn(p);
        float damage = (3f + mass / 10f) * 1.5f;
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().playerAttack(p), damage);
        Combo.land(p, "stomp", t);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        ServerLevel lv = p.serverLevel();
        Vec3 at = t.position().add(0, 0.2, 0);
        CastFx.smash(lv, at, 400, false);
        CastFx.sound(lv, at, io.github.soundgoodizerfan.feedback.registry.FSounds.CAST_SLAM.get(), 1f, 1.1f);
        CastFx.pulse(lv, at, Vec3.ZERO, CastFx.STEEL, 1.8f, 7);
        CastFx.shards(lv, at, 0xFFFFFF, 1.2f, 6);
        return true;
    }
}

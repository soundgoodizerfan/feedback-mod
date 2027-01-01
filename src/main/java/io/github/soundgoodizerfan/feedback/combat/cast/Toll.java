// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/** Toll: the parried blow held in a ringing guard leaves as sound, all round, past walls and corners. It spends the blow Discharge would. */
final class Toll {

    private Toll() {
    }

    static boolean act(ServerPlayer p) {
        float held = Reckoning.held(p);
        if (held <= 0)
            return Casts.refuse(p, "toll");
        Reckoning.spend(p);
        double radius = Casts.burst(p, FightTuning.TOLL_REACH);
        int rung = 0;
        for (LivingEntity e : Casts.near(p, p.position(), radius)) {
            double d = e.distanceTo(p);
            if (d > radius)
                continue;
            float left = 1f - FightTuning.TOLL_FADE * (float) (d / radius);
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), held * CastTuning.DISCHARGE_SHARE * left / 3f);
            // a third of Discharge's stagger
            if (Casts.stagger(p, e, new Work(held * ParryTuning.WORK_PER_DAMAGE * 2f / 3f * left)))
                StateMoves.land(p, SkillKey.TOLL, e);
            rung++;
        }
        ServerLevel lv = p.serverLevel();
        Vec3 at = p.position().add(0, 1, 0);
        lv.gameEvent(p, GameEvent.INSTRUMENT_PLAY, at);
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.pulse(lv, at, Vec3.ZERO, CastFx.GOLD, (float) radius, 14);
        CastFx.pulse(lv, at, Vec3.ZERO, CastFx.STEEL, (float) radius / 2, 9);
        CastFx.sound(lv, at, SoundEvents.BELL_BLOCK, 1f, 0.8f);
        CastFx.sound(lv, at, SoundEvents.BELL_RESONATE, 1f, 1f);
        Feedback.LOGGER.info("[toll] {} rings {} with {} held", p.getScoreboardName(), rung, held);
        return true;
    }
}

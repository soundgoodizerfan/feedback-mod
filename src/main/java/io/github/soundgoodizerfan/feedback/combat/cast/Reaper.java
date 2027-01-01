// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.roll.Sliding;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitBlades;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Reaper: a slide with the blades out at ankle height. Everything passed is cut once and its legs hobbled. */
final class Reaper {

    private Reaper() {
    }

    static boolean act(ServerPlayer p) {
        if (!SuitServer.live(p))
            return Casts.refuse(p, "power");
        if (!Sliding.begin(p))
            return Casts.refuse(p, "reaper");
        SuitServer.draw(p, FightTuning.BLADE_EU);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SLASH.get(), 1f, 0.8f);
        run(p, new HashSet<>());
        return true;
    }

    private static void run(ServerPlayer p, Set<Integer> cut) {
        ItemStack glove = SuitMounts.glove(p);
        if (CombatState.of(p).phase() != CombatPhase.SLIDE || p.isRemoved() || !SuitServer.live(p) || !SuitBlades.fitted(glove))
            return;
        Vec3 feet = p.position();
        float damage = FightTuning.BLADE_BASE + SuitBlades.damage(glove);
        for (LivingEntity e : Casts.near(p, feet, FightTuning.REAPER_REACH + 2)) {
            if (e.getBoundingBox().distanceToSqr(feet) > FightTuning.REAPER_REACH * FightTuning.REAPER_REACH || !cut.add(e.getId()))
                continue;
            if (!Casts.commit(p, e, damage))
                continue;
            SuitBlades.struck(p, glove, e);
            if (!Unmoved.on(e))
                Hobble.put(e, Hobble.ticks(e, Disorder.lasts(p, Casts.span(p, FightTuning.REAPER_HOBBLE))), FightTuning.REAPER_SLOW);
            if (Casts.stagger(p, e, new Work(damage * ParryTuning.WORK_PER_DAMAGE)))
                StateMoves.land(p, SkillKey.REAPER, e);
            CastFx.slash(p.serverLevel(), e.position().add(0, 0.3, 0), p.getLookAngle(), CastFx.STEEL, 1.4f, 6);
            CastFx.sound(p.serverLevel(), e.position(), FSounds.CAST_SLASH.get(), 0.9f, 1.3f);
            Feedback.LOGGER.info("[reaper] {} cuts {}", p.getScoreboardName(), e.getScoreboardName());
        }
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.15, 0), CastFx.STEEL, 0.2f, 5);
        Casts.later(p, 1, () -> run(p, cut));
    }
}

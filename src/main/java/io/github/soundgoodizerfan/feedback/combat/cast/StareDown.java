// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.parry.Parrying;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.phys.Vec3;

/** Stare Down: after a clean parry everyone else at you hesitates. It sets back their own attack timers, so they are not staggered and a creature that keeps no timer is not held. */
final class StareDown {

    private StareDown() {
    }

    /** {@code p} has parried a blow of {@code attacker}'s. */
    static void parried(ServerPlayer p, Entity attacker) {
        if (!Skills.unlocked(p, SkillKey.STARE_DOWN) || !Rearms.ready(p, SkillKey.STARE_DOWN))
            return;
        boolean any = false;
        for (LivingEntity e : Casts.near(p, p.position().add(0, 1, 0), DefenceTuning.STARE_REACH)) {
            if (e == attacker || e.distanceTo(p) > DefenceTuning.STARE_REACH || !p.hasLineOfSight(e) || !hesitate(e, p))
                continue;
            any = true;
            CastFx.pulse(p.serverLevel(), e.getBoundingBox().getCenter().add(0, e.getBbHeight() * 0.6, 0), Vec3.ZERO, CastFx.STEEL, 0.6f, 10);
        }
        if (!any)
            return;
        Rearms.spend(p, SkillKey.STARE_DOWN);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_VEIL.get(), 0.7f, 0.7f);
    }

    private static boolean hesitate(LivingEntity e, ServerPlayer p) {
        if (e instanceof ServerPlayer other) {
            if (!Parrying.inCone(other, p.position(), DefenceTuning.STARE_CONE))
                return false; // busy with something else
            other.stopUsingItem();
            other.resetAttackStrengthTicker();
            return true;
        }
        if (!(e instanceof Mob m))
            return false;
        var brain = m.getBrain();
        boolean minded = brain.checkMemory(MemoryModuleType.ATTACK_COOLING_DOWN, MemoryStatus.REGISTERED);
        if ((minded ? brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) : m.getTarget()) != p)
            return false;
        boolean held = minded || m.isUsingItem();
        m.stopUsingItem();
        if (minded)
            brain.setMemoryWithExpiry(MemoryModuleType.ATTACK_COOLING_DOWN, true, DefenceTuning.STARE_TICKS);
        for (var g : m.goalSelector.getAvailableGoals())
            if (g.isRunning() && g.getGoal() instanceof MeleeAttackGoal melee) {
                melee.ticksUntilNextAttack = Math.max(melee.ticksUntilNextAttack, DefenceTuning.STARE_TICKS);
                held = true;
            }
        return held;
    }
}

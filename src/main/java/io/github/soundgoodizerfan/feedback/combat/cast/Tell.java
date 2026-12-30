// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.CrossbowItem;

/** Tell (Finisher, always on): whether a creature is about to strike, read off what it does itself: a fuse, a drawn bow, or a blow that is ready with its target in reach. */
public final class Tell {

    private Tell() {
    }

    public static boolean striking(LivingEntity body) {
        if (body instanceof Creeper c && c.getSwellDir() > 0)
            return true;
        if (!(body instanceof Mob m))
            return false;
        if (m.isHolding(s -> s.getItem() instanceof CrossbowItem)) // drawn first, shot a moment after
            return m.getTarget() != null && m.isHolding(CrossbowItem::isCharged) && m.hasLineOfSight(m.getTarget());
        if (m.isUsingItem())
            return m.getTicksUsingItem() >= FinisherTuning.TELL_DRAW && !m.isBlocking();
        var brain = m.getBrain();
        boolean minded = brain.checkMemory(MemoryModuleType.ATTACK_COOLING_DOWN, MemoryStatus.REGISTERED);
        LivingEntity at = minded ? brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) : m.getTarget();
        if (at == null || !m.getBoundingBox().inflate(FinisherTuning.TELL_STEP).intersects(at.getBoundingBox().inflate(0.8)) || !m.hasLineOfSight(at))
            return false;
        if (minded)
            return !brain.hasMemoryValue(MemoryModuleType.ATTACK_COOLING_DOWN) || brain.getTimeUntilExpiry(MemoryModuleType.ATTACK_COOLING_DOWN) <= FinisherTuning.TELL_TICKS;
        for (var g : m.goalSelector.getAvailableGoals())
            if (g.isRunning() && g.getGoal() instanceof MeleeAttackGoal melee)
                return melee.getTicksUntilNextAttack() <= FinisherTuning.TELL_TICKS;
        return false;
    }
}

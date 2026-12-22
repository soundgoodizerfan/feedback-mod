// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.UUID;

/**
 * What a roll through a blow buys (Slip through, Smoke step), and the one way a creature is made to lose a player: its target goes and it may not
 * take that player as a target again until the time is up or the player hurts it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Evade {

    /** Ticks a rolled-through attacker loses you. */
    private static final int SLIP_TICKS = 60;

    private record Lost(UUID player, long until) {
    }

    private static final Transient<Lost> LOST = Transient.create(200);

    private Evade() {
    }

    /** {@code p}'s roll swallowed a blow of {@code attacker}'s. */
    public static void rolledThrough(ServerPlayer p, LivingEntity attacker) {
        if (Skills.unlocked(p, SkillKey.SLIP_THROUGH) && attacker instanceof Mob m)
            lose(m, p, SLIP_TICKS);
        if (Skills.unlocked(p, SkillKey.SMOKE_STEP))
            SmokeStep.puff(p);
    }

    /** {@code m} loses {@code p} for {@code ticks}, and is unaware meanwhile. */
    static void lose(Mob m, ServerPlayer p, int ticks) {
        LOST.put(m.getUUID(), new Lost(p.getUUID(), m.level().getGameTime() + ticks));
        if (m.getTarget() == p)
            m.setTarget(null);
        if (m.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET))
            m.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        FightStates.put(m, FightState.UNAWARE, ticks, p);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (next == null || LOST.size() == 0)
            return;
        Lost lost = LOST.get(event.getEntity().getUUID());
        if (lost != null && lost.player().equals(next.getUUID()) && event.getEntity().level().getGameTime() < lost.until())
            event.setCanceled(true);
    }

    /** Hurting it gives you away. */
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (LOST.size() == 0 || event.getSource().getEntity() == null)
            return;
        Lost lost = LOST.get(event.getEntity().getUUID());
        if (lost != null && lost.player().equals(event.getSource().getEntity().getUUID())) {
            LOST.remove(event.getEntity().getUUID());
            FightStates.put(event.getEntity(), FightState.UNAWARE, 0, null);
        }
    }
}

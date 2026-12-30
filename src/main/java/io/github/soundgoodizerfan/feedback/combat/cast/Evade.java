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
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.UUID;

/**
 * What a roll through a blow buys (Slip through, Smoke step, Follow-through, Afterimage), and the one way a creature is made to lose a player: its target goes and it may not
 * take that player as a target again until the time is up or the player hurts it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Evade {

    /** Ticks a rolled-through attacker loses you. */
    private static final int SLIP_TICKS = 60;
    /** STAND-INS: ticks a Follow-through is held, and ticks before a dodge gives another. */
    private static final int FREE_TICKS = 60, FREE_EVERY = 200;
    private static final Transient<Boolean> FREE = Transient.create(FREE_TICKS);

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
        if (Skills.unlocked(p, SkillKey.FOLLOW_THROUGH) && Rearms.ready(p, SkillKey.FOLLOW_THROUGH)) {
            Rearms.spendFor(p, SkillKey.FOLLOW_THROUGH, FREE_EVERY);
            FREE.put(p.getUUID(), true);
            p.playNotifySound(FSounds.CAST_LOCK.get(), SoundSource.PLAYERS, 0.6f, 1.8f);
        }
        if (Skills.unlocked(p, SkillKey.AFTERIMAGE) && Rearms.ready(p, SkillKey.AFTERIMAGE)) { // last: what slipped you is already lost
            Rearms.spend(p, SkillKey.AFTERIMAGE);
            Afterimage.leave(p);
        }
    }

    /** Follow-through: whether {@code p}'s next cast costs no stamina. */
    static boolean free(ServerPlayer p) {
        return FREE.get(p.getUUID()) != null;
    }

    static void spendFree(ServerPlayer p) {
        FREE.remove(p.getUUID());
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

    /** Whether {@code m} has lost {@code p} now. */
    static boolean lost(Mob m, ServerPlayer p) {
        Lost l = LOST.get(m.getUUID());
        return l != null && l.player().equals(p.getUUID()) && m.level().getGameTime() < l.until();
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

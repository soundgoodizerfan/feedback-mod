// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.state;

import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.roll.RollTuning;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * The clock of {@link CombatState}, the only thing that ends a phase: counts {@code ticksLeft} down and
 * moves on (parry active, parry recovery, idle; roll, roll recovery, idle with the cooldown). Server
 * side, on any living entity that has a state; an entity never touched by combat has none and costs a
 * lookup. Stagger's slowdown is a modifier that lives exactly as long as the phase.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class CombatTicker {

    public static final ResourceLocation STAGGER_ID = Feedback.id("stagger");

    private CombatTicker() {
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity who) || who.level().isClientSide || !who.hasData(FCombat.STATE))
            return;
        CombatState s = CombatState.of(who);
        if (s.equals(CombatState.IDLE))
            return;
        int left = s.ticksLeft() - 1;
        int frames = Math.max(0, s.iFrames() - 1);
        CombatState next;
        if (left > 0)
            next = new CombatState(s.phase(), left, s.then(), frames);
        else
            next = switch (s.phase()) {
                case PARRY_ACTIVE -> new CombatState(CombatPhase.PARRY_RECOVERY, s.then(), 0, frames);
                case ROLL -> new CombatState(CombatPhase.ROLL_RECOVERY, s.then(), 0, frames);
                case ROLL_RECOVERY -> new CombatState(CombatPhase.IDLE, Math.round(RollTuning.COOLDOWN * (1 - Stats.of(who, Stat.ROLL_REST))), 0, frames);
                case KICK -> new CombatState(CombatPhase.IDLE, s.then(), 0, frames);
                case PARRY_RECOVERY, STAGGER, SLIDE, IDLE -> new CombatState(CombatPhase.IDLE, 0, 0, frames);
            };
        if (s.phase() == CombatPhase.STAGGER && next.phase() != CombatPhase.STAGGER)
            who.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(STAGGER_ID);
        CombatState.set(who, next);
        // A parry that lands sets IDLE itself, so a window that runs out here caught nothing.
        if (s.phase() == CombatPhase.PARRY_ACTIVE && next.phase() == CombatPhase.PARRY_RECOVERY && who instanceof ServerPlayer p)
            CombatCues.whiff(p);
        else if (s.phase() != CombatPhase.STAGGER && next.ready())
            CombatCues.ready(who);
    }

    /** STAND-INS: the longest a player is staggered, and how long after it they cannot be staggered again (a stagger shuts their weapon hand). */
    private static final int PLAYER_MAX = 20, PLAYER_STEADY = 20;
    /** The tick from which each player can be staggered again. */
    private static final Transient<Long> STEADY = Transient.create();

    /**
     * Knocks {@code who} off whatever it was doing for {@code ticks}, slowed by {@code slow} (a fraction of its speed lost). A rolling fighter is out of
     * reach; a player is staggered for a second at most and then stands steady for another.
     */
    public static boolean stagger(LivingEntity who, int ticks, double slow) {
        if (!(who instanceof Player) || ticks <= 0)
            return hold(who, ticks, ticks, slow);
        long now = who.level().getGameTime();
        if (now < STEADY.getOrDefault(who.getUUID(), 0L) || !hold(who, ticks, Math.min(ticks, PLAYER_MAX), slow))
            return false;
        STEADY.put(who.getUUID(), now + Math.min(ticks, PLAYER_MAX) + PLAYER_STEADY);
        return true;
    }

    /** {@link #stagger} for a body in somebody's hands, or one that did it to itself: a player's second of steadiness neither stops it nor starts by it. */
    public static void hold(LivingEntity who, int ticks, double slow) {
        hold(who, ticks, ticks, slow);
    }

    /** Ends {@code who}'s stagger at once; a player then stands steady for a second. */
    public static void rise(LivingEntity who) {
        CombatState s = CombatState.of(who);
        if (s.phase() == CombatPhase.STAGGER) {
            who.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(STAGGER_ID);
            CombatState.set(who, new CombatState(CombatPhase.IDLE, 0, 0, s.iFrames()));
        }
        FightStates.put(who, FightState.STAGGERED, 0, null);
        steady(who);
    }

    /** {@code who} was let go: a player cannot be staggered for a second. */
    public static void steady(LivingEntity who) {
        if (who instanceof Player)
            STEADY.put(who.getUUID(), who.level().getGameTime() + PLAYER_STEADY);
    }

    /** A blow worth {@code blow} ticks staggers for {@code ticks}, unless the body is already staggered for longer. @return whether it did. */
    private static boolean hold(LivingEntity who, int blow, int ticks, double slow) {
        ticks = Math.round(ticks * (1 - Stats.of(who, Stat.FOOTING)));
        CombatState s = CombatState.of(who);
        if (s.phase() == CombatPhase.ROLL || ticks <= 0 || io.github.soundgoodizerfan.feedback.combat.cast.Unmoved.on(who) || io.github.soundgoodizerfan.feedback.combat.skill.Modifiers.shrugs(who, blow))
            return false;
        if (s.phase() == CombatPhase.STAGGER && s.ticksLeft() >= ticks)
            return false;
        var speed = who.getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(STAGGER_ID);
        speed.addTransientModifier(new AttributeModifier(STAGGER_ID, -slow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        CombatState.set(who, new CombatState(CombatPhase.STAGGER, ticks, 0, s.iFrames()));
        return true;
    }
}

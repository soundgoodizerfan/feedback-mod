// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of Ring and Hush: whoever feels the part is loud, or silent. {@code ring} on a head, {@code ring_attacker} on a plate: what
 * is struck, or who strikes, rings, and hostile mobs near turn on it ({@link #turn}). {@code ring_wielder} on a grip or lining: its holder's
 * steps, blows and hits taken ring, for sculk and for mobs with no target. {@code hush}: the blow makes no vibration and its target cannot call
 * others to help ({@link #muted}); {@code hush_attacker}: nor does a blow the wearer takes; {@code hush_wielder}: nor anything its holder does.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class RingKinds {

    /** Blocks hostile mobs hear a ring from, per level. [OPEN] until played */
    private static final double HEAR_PER_LEVEL = 8;
    /** Ticks between a ringing wearer's steps. [OPEN] until played */
    private static final int STEP_PERIOD = 20;
    private static final String HUSH = "feedback_hush";
    /** Hostile mobs a level of ring turns on what rings. [OPEN] until played */
    private static final int TURN_PER_LEVEL = 2;
    /** Game time until which a struck creature cannot call others, and how long a hushed blow keeps it so. [OPEN] until played */
    private static final String MUTED_UNTIL = "feedback_muted_until";
    private static final int MUTED_TICKS = 100;
    /** Game time until which a meal hushes its eater's steps and actions, set per level of meal_hush. */
    private static final String HUSH_UNTIL = "feedback_hush_until";
    private static final int HUSH_MEAL_TICKS = 1200;

    /** Silences {@code who} for {@code ticks}: no step or act of it makes a vibration. */
    public static void hushFor(LivingEntity who, int ticks) {
        who.getPersistentData().putLong(HUSH_UNTIL, who.level().getGameTime() + ticks);
    }

    /** A hushing meal: the eater's steps and actions make no vibration for a while, longer per level. */
    static void hush(LivingEntity who, int level) {
        who.getPersistentData().putLong(HUSH_UNTIL, who.level().getGameTime() + (long) HUSH_MEAL_TICKS * level);
    }

    private RingKinds() {
    }

    public static void register() {
        onStrike("ring", (event, a) -> turn(event.getEntity(), a.level()));
        AttunementKinds.onStruck("ring_attacker", (attacker, a) -> turn(attacker, a.level()));
        onStrike("ring_wielder", (event, a) -> {
            if (event.getSource().getEntity() instanceof LivingEntity who)
                ring(who, a.level());
        });
        onStrike("hush", (event, a) -> {
            silence(event.getEntity(), event.getSource().getEntity());
            event.getEntity().getPersistentData().putLong(MUTED_UNTIL, event.getEntity().level().getGameTime() + MUTED_TICKS);
        });
    }

    /** Marks both ends of a blow for this tick; {@link #onGameEvent} drops the vibrations they cause. */
    private static void silence(LivingEntity victim, Entity striker) {
        long now = victim.level().getGameTime();
        victim.getPersistentData().putLong(HUSH, now);
        striker.getPersistentData().putLong(HUSH, now);
    }

    /** Whether a hushed blow has just silenced {@code who}, so it calls no others to help. */
    public static boolean muted(LivingEntity who) {
        return who.getPersistentData().getLong(MUTED_UNTIL) > who.level().getGameTime();
    }

    /** {@code who} rings, and the nearest hostile mobs in earshot turn on it. */
    private static void turn(LivingEntity who, int level) {
        who.level().gameEvent(who, GameEvent.EXPLODE, who.position());
        who.level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(HEAR_PER_LEVEL * level),
                m -> m instanceof Enemy && m != who && m.getTarget() != who && !m.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES))
                .stream().sorted(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(who))).limit((long) TURN_PER_LEVEL * level)
                .forEach(m -> m.setTarget(who));
    }

    /** The level of {@code kind} someone has in either hand and in their clothes. */
    private static int on(LivingEntity who, String kind) {
        return TideKinds.level(who.getMainHandItem(), kind, who) + TideKinds.level(who.getOffhandItem(), kind, who) + TideKinds.worn(who, kind);
    }

    private static void ring(Entity who, int level) {
        who.level().gameEvent(who, GameEvent.EXPLODE, who.position());
        for (Mob mob : who.level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(HEAR_PER_LEVEL * level),
                m -> m instanceof Enemy && m.getTarget() == null))
            mob.getNavigation().moveTo(who, 1.0);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (p.level().isClientSide || p.tickCount % STEP_PERIOD != 0 || !p.onGround() || p.isCrouching()
                || p.getDeltaMovement().horizontalDistanceSqr() < 0.0025)
            return;
        int n = on(p, "ring_wielder");
        if (n > 0)
            ring(p, n);
    }

    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide)
            return;
        Entity striker = event.getSource().getEntity();
        if (striker instanceof Player p && on(p, "hush_wielder") > 0)
            silence(victim, p);
        if (!(victim instanceof Player))
            return;
        int n = on(victim, "ring_wielder");
        if (n > 0)
            ring(victim, n);
        if (on(victim, "hush_wielder") > 0)
            victim.getPersistentData().putLong(HUSH, victim.level().getGameTime());
        if (striker != null && event.getSource().getDirectEntity() == striker && !io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet()
                && TideKinds.worn(victim, "hush_attacker") > 0)
            silence(victim, striker);
    }

    @SubscribeEvent
    public static void onGameEvent(VanillaGameEvent event) {
        if (event.getLevel().isClientSide)
            return;
        // A machine with a hushing part silences the vibrations made near it, but not a machine's own ring.
        if (!event.getVanillaEvent().is(GameEvent.EXPLODE.key()) && MachineAura.hushed((net.minecraft.world.level.Level) event.getLevel(), event.getEventPosition())) {
            event.setCanceled(true);
            return;
        }
        Entity cause = event.getCause();
        if (cause == null)
            return;
        // A marked entity is silent for the tick of the blow or hit; a hushed wearer is silent in step too.
        if (cause.getPersistentData().getLong(HUSH) == event.getLevel().getGameTime()
                && (event.getVanillaEvent().is(GameEvent.ENTITY_DAMAGE.key()) || event.getVanillaEvent().is(GameEvent.ENTITY_ACTION.key())))
            event.setCanceled(true);
        else if (cause instanceof Player p && event.getVanillaEvent().is(GameEvent.STEP.key())
                && on(p, "hush_wielder") > 0)
            event.setCanceled(true);
        else if (cause.getPersistentData().getLong(HUSH_UNTIL) > event.getLevel().getGameTime()
                && (event.getVanillaEvent().is(GameEvent.STEP.key()) || event.getVanillaEvent().is(GameEvent.EAT.key())
                        || event.getVanillaEvent().is(GameEvent.ENTITY_ACTION.key())))
            event.setCanceled(true);
    }
}

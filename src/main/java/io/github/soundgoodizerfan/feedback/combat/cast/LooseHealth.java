// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Loose health: what a blow just took stays loose for a few seconds, and can be won back. Bounce Back wins it with landed blows, With Me does the same
 * for allies near its owner, Walk It Off brings it back once nothing that is after you is near, and {@link NotToday} lives on it. Only a blow makes
 * health loose, never a fall or a fire. A new blow adds to the pool and starts its time again.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class LooseHealth {

    private record Loose(float amount, long until) {
    }

    private static final Transient<Loose> LOOSE = Transient.create();
    /** The player who last hurt each fighter: a creature shows who it is after, a player does not. */
    private static final Transient<Player> HUNTER = Transient.create(RallyTuning.LOOSE_TICKS * 2L);

    /** Whose loose health is coming back in the heal running now. */
    private static LivingEntity winning;

    private LooseHealth() {
    }

    private static Loose live(LivingEntity who) {
        Loose l = LOOSE.get(who.getUUID());
        return l == null || who.level().getGameTime() >= l.until() ? null : l;
    }

    /** How long {@code who}'s lost health stays loose, 0 if no skill makes it so. */
    private static int ticks(LivingEntity who) {
        int best = who instanceof ServerPlayer p && Skills.unlocked(p, SkillKey.BOUNCE_BACK) ? time(p) : 0;
        for (Player other : who.level().players())
            if (other != who && other instanceof ServerPlayer p && p.isAlive() && p.distanceToSqr(who) <= RallyTuning.WITH_REACH * RallyTuning.WITH_REACH
                    && Skills.unlocked(p, SkillKey.WITH_ME) && Allies.of(p, who))
                best = Math.max(best, time(p));
        return best;
    }

    private static int time(ServerPlayer p) {
        return RallyTuning.LOOSE_TICKS + Math.round(Stats.of(p, Stat.LOOSE_TIME));
    }

    /** Leaves {@code amount} of {@code who}'s missing health loose for {@code ticks}. */
    static void put(LivingEntity who, float amount, int ticks) {
        amount = Math.min(amount, who.getMaxHealth() - who.getHealth());
        if (amount < 0.05f) {
            amount = 0f;
            LOOSE.remove(who.getUUID());
        } else
            LOOSE.put(who.getUUID(), new Loose(amount, who.level().getGameTime() + ticks));
        if (who instanceof ServerPlayer p)
            PacketDistributor.sendToPlayer(p, new CastPayloads.Loose(amount, amount > 0f ? ticks : 0));
    }

    /** Brings up to {@code amount} of the loose health back, the rest staying loose for {@code ticks}. */
    private static void win(LivingEntity who, Loose l, float amount, int ticks) {
        float back = Math.min(amount, l.amount()), before = who.getHealth();
        winning = who;
        try {
            who.heal(back);
        } finally {
            winning = null;
        }
        put(who, l.amount() - Math.max(back, who.getHealth() - before), ticks); // stronger healing wins it back sooner, never more of it
    }

    /** Health that comes back some other way is no longer loose. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent event) {
        Loose l = winning == event.getEntity() || event.getEntity().level().isClientSide ? null : live(event.getEntity());
        if (l != null)
            put(event.getEntity(), l.amount() - event.getAmount(), (int) (l.until() - event.getEntity().level().getGameTime()));
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity hurt = event.getEntity();
        float lost = event.getNewDamage();
        if (lost <= 0f || hurt.level().isClientSide || !(event.getSource().getEntity() instanceof LivingEntity by) || by == hurt)
            return;
        int ticks = ticks(hurt);
        if (ticks > 0) {
            Loose l = live(hurt);
            put(hurt, (l == null ? 0f : l.amount()) + lost, ticks);
            if (by instanceof Player hunter)
                HUNTER.put(hurt.getUUID(), hunter);
        }
        Loose mine = live(by);
        if (mine != null && by.isAlive() && !Allies.of(by, hurt)) {
            win(by, mine, lost * RallyTuning.WIN_SHARE, (int) (mine.until() - by.level().getGameTime()));
            if (by instanceof ServerPlayer p)
                CastFx.gather(p.serverLevel(), p.position().add(0, 1, 0), CastFx.CRIMSON, 0.7f, 5);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % RallyTuning.CLEAR_EVERY != 0)
            return;
        Loose l = live(p);
        if (l == null || !p.isAlive() || NotToday.standing(p) || !Skills.unlocked(p, SkillKey.WALK_IT_OFF) || !clear(p))
            return;
        win(p, l, RallyTuning.CLEAR_HEAL, Math.max(RallyTuning.CLEAR_EVERY * 2, (int) (l.until() - p.level().getGameTime())));
        CastFx.sound(p.serverLevel(), p.position().add(0, 1, 0), FSounds.CAST_BREATH.get(), 0.4f, 1.3f);
    }

    /** Whether nothing that is after {@code p} is near. */
    private static boolean clear(ServerPlayer p) {
        double reach = RallyTuning.CLEAR_REACH;
        Player hunter = HUNTER.get(p.getUUID());
        if (hunter != null && hunter.isAlive() && hunter.level() == p.level() && hunter.distanceToSqr(p) < reach * reach)
            return false;
        return p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(reach),
                m -> m.isAlive() && m.getTarget() == p && m.distanceToSqr(p) < reach * reach).isEmpty();
    }
}

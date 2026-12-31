// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What bodies suffer, and what Afflict makes of it: Spread (it rubs off on those they touch), Panic (they bolt) and Walk Away (all they had left to
 * suffer comes at once). What a body suffers is fire, harmful effects and a stagger; it is read off the body, whoever left it there.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Affliction {

    private record Sick(LivingEntity body, ServerPlayer by, long until) {
    }

    /** The bodies a fighter with Spread has afflicted lately. */
    private static final Map<UUID, Sick> SICK = new HashMap<>();

    private Affliction() {
    }

    // --- what a body suffers --------------------------------------------------------------------

    private static List<MobEffectInstance> harms(LivingEntity e) {
        List<MobEffectInstance> all = new ArrayList<>();
        for (MobEffectInstance i : e.getActiveEffects())
            if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !i.isInfiniteDuration())
                all.add(i);
        return all;
    }

    private static int stagger(LivingEntity e) {
        CombatState s = CombatState.of(e);
        return s.phase() == CombatPhase.STAGGER ? s.ticksLeft() : 0;
    }

    static boolean suffers(LivingEntity e) {
        return e.getRemainingFireTicks() > 0 || stagger(e) > 0 || FightStates.has(e, FightState.PINNED) || FightStates.has(e, FightState.DISORDERED) || !harms(e).isEmpty();
    }

    // --- Spread ---------------------------------------------------------------------------------

    /** {@code p} has afflicted {@code e}. */
    static void caught(ServerPlayer p, LivingEntity e) {
        if (e != p && Skills.unlocked(p, SkillKey.SPREAD))
            SICK.put(e.getUUID(), new Sick(e, p, p.level().getGameTime() + AfflictTuning.SICK_TICKS));
    }

    /** What passes on is never longer than what is left on the body it came from, so it dies out by itself. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (SICK.isEmpty() || event.getServer().getTickCount() % AfflictTuning.SPREAD_EVERY != 0)
            return;
        for (Sick s : new ArrayList<>(SICK.values())) {
            LivingEntity e = s.body();
            if (!e.isAlive() || e.isRemoved() || !s.by().isAlive() || s.by().isRemoved() || s.by().level() != e.level() || e.level().getGameTime() >= s.until()) {
                SICK.remove(e.getUUID(), s);
                continue;
            }
            if (!suffers(e))
                continue;
            for (LivingEntity other : Casts.near(s.by(), e.getBoundingBox().getCenter(), e.getBbWidth() / 2 + 2))
                if (other != e && other.getBoundingBox().intersects(e.getBoundingBox().inflate(AfflictTuning.TOUCH)) && pass(e, other, s.by()))
                    SICK.putIfAbsent(other.getUUID(), new Sick(other, s.by(), s.until()));
            LivingEntity tied = ChainGang.partner(e);
            if (tied != null && pass(e, tied, s.by()))
                SICK.putIfAbsent(tied.getUUID(), new Sick(tied, s.by(), s.until()));
        }
    }

    /** @return whether {@code to} caught anything it did not have. */
    private static boolean pass(LivingEntity from, LivingEntity to, ServerPlayer by) {
        boolean caught = false;
        int fire = from.getRemainingFireTicks();
        if (fire > AfflictTuning.SPREAD_EVERY && to.getRemainingFireTicks() <= 0 && !to.fireImmune()) {
            to.igniteForTicks(fire);
            caught = true;
        }
        for (MobEffectInstance i : harms(from))
            if (i.getDuration() > AfflictTuning.SPREAD_EVERY && !to.hasEffect(i.getEffect())
                    && to.addEffect(new MobEffectInstance(i.getEffect(), i.getDuration(), i.getAmplifier(), i.isAmbient(), i.isVisible(), i.showIcon()), by)) {
                if (i.is(MobEffects.BLINDNESS))
                    FightStates.put(to, FightState.DISORDERED, i.getDuration(), by);
                caught = true;
            }
        int down = stagger(from);
        if (down > AfflictTuning.SPREAD_EVERY && stagger(to) == 0 && CombatTicker.stagger(to, down, ParryTuning.STAGGER_SLOW))
            caught = true;
        if (caught)
            CastFx.streak(by.serverLevel(), from.getBoundingBox().getCenter(), to.getBoundingBox().getCenter(), CastFx.SHADOW, 0.08f, 8);
        return caught;
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        SICK.clear();
    }

    // --- Panic ----------------------------------------------------------------------------------

    /** Every afflicted creature near that walks bolts from the fighter, and hurts what it runs into. A player keeps their feet. */
    static boolean panic(ServerPlayer p) {
        double reach = Casts.burst(p, AfflictTuning.PANIC_REACH);
        List<LivingEntity> all = Casts.near(p, p.position().add(0, 1, 0), reach);
        all.removeIf(e -> !(e instanceof PathfinderMob) || !suffers(e));
        if (all.isEmpty())
            return false;
        int ticks = Disorder.lasts(p, Casts.span(p, AfflictTuning.PANIC_TICKS));
        Set<UUID> met = new HashSet<>(); // one for the whole crowd: a body is run into once, however many bolt past it
        for (LivingEntity e : all) {
            CombatTicker.rise(e); // a body on its knees cannot run
            Evade.lose((Mob) e, p, ticks);
            StateMoves.land(p, "panic", e);
            bolt(p, (PathfinderMob) e, ticks, met);
        }
        Vec3 at = p.position().add(0, 1, 0);
        CastFx.pulse(p.serverLevel(), at, Vec3.ZERO, CastFx.SHADOW, (float) reach, 10);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_BELL.get(), 1f, 0.5f);
        return true;
    }

    private static void bolt(ServerPlayer p, PathfinderMob m, int left, Set<UUID> met) {
        if (left <= 0 || !m.isAlive() || m.level() != p.level())
            return;
        if (m.getNavigation().isDone()) {
            Vec3 to = DefaultRandomPos.getPosAway(m, 12, 5, p.position());
            if (to != null)
                m.getNavigation().moveTo(to.x, to.y, to.z, AfflictTuning.PANIC_SPEED);
        }
        for (LivingEntity e : Casts.near(p, m.getBoundingBox().getCenter(), m.getBbWidth() / 2 + 2))
            if (e != m && e.getBoundingBox().intersects(m.getBoundingBox().inflate(0.2)) && met.add(e.getUUID())) {
                e.invulnerableTime = 0;
                boolean lost = e instanceof Mob other && Evade.lost(other, p);
                e.hurt(p.damageSources().playerAttack(p), AfflictTuning.PANIC_HURT);
                if (lost && e.isAlive())
                    Evade.lose((Mob) e, p, left); // it was run into, not struck: that does not give the fighter away
                CombatTicker.stagger(e, AfflictTuning.TRIP_TICKS, ParryTuning.STAGGER_SLOW);
            }
        Casts.later(p, AfflictTuning.PANIC_STEP, () -> bolt(p, m, left - AfflictTuning.PANIC_STEP, met));
    }

    // --- Walk Away ------------------------------------------------------------------------------

    /** The damage of all {@code e} has left to suffer. */
    private static float owed(LivingEntity e) {
        float seconds = Math.max(0, e.getRemainingFireTicks()) / 20f, dazed = stagger(e) / 20f;
        for (MobEffectInstance i : harms(e)) {
            if (i.is(MobEffects.POISON) || i.is(MobEffects.WITHER))
                seconds += i.getDuration() / 20f * (i.getAmplifier() + 1);
            else
                dazed += i.getDuration() / 20f;
        }
        return Math.min(AfflictTuning.WALK_MOST, seconds * AfflictTuning.WALK_SECOND + dazed * AfflictTuning.WALK_DAZED);
    }

    /** All that the afflicted at the fighter's back had left to suffer comes at once. */
    static boolean walkAway(ServerPlayer p) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        boolean any = false;
        double reach = Casts.burst(p, AfflictTuning.WALK_REACH);
        for (LivingEntity e : Casts.near(p, p.position().add(0, 1, 0), reach)) {
            float owed = owed(e);
            if (owed <= 0f || e.distanceTo(p) > reach || !p.hasLineOfSight(e) || look.dot(e.position().subtract(p.position())) >= 0)
                continue;
            any = true;
            e.clearFire();
            for (MobEffectInstance i : harms(e))
                e.removeEffect(i.getEffect());
            CombatTicker.rise(e);
            StateMoves.land(p, "walk_away", e);
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), owed);
            Vec3 c = e.getBoundingBox().getCenter();
            CastFx.pulse(p.serverLevel(), c, Vec3.ZERO, CastFx.EMBER, 1.6f, 10);
            CastFx.shards(p.serverLevel(), c, CastFx.CRIMSON, 1.2f, 8);
            CastFx.sound(p.serverLevel(), c, FSounds.CAST_SHATTER.get(), 1f, 0.7f);
        }
        return any || Casts.refuse(p, "walk_away");
    }
}

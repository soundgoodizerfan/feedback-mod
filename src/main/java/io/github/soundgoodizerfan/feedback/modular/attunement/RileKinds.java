// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStruck;
import static io.github.soundgoodizerfan.feedback.modular.attunement.TideKinds.worn;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/**
 * The runtime kinds of Rile (Ember: excitation) and Lull (Stasis: calming). Held, {@code rile} excites what a blow strikes, so it moves
 * and strikes faster for a while (a struck mount runs the faster for it); {@code lull} slows and calms it. A plate does the same to whoever
 * strikes the wearer, for a shorter while ({@code rile_attacker}, {@code lull_attacker}). On a lining, {@code worn_rile} turns a
 * hit taken into a short burst of speed and {@code worn_lull} steadies the wearer: less knockback, briefly slower. On a grip,
 * {@code rile_wielder} quickens the holder's hands and wears out their hunger; {@code lull_wielder} slows the holder and steadies them
 * against knockback. Nothing wears.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class RileKinds {

    /** Ticks of effect a level gives a struck creature, and of what a hit taken gives the wearer or whoever struck them. [OPEN] until played */
    private static final int STRUCK_TICKS_PER_LEVEL = 60, WORN_TICKS_PER_LEVEL = 30;
    /** Share of knockback a level of worn lull takes off, and the most it can take. [OPEN] until played */
    private static final float STEADY_PER_LEVEL = 0.15f, STEADY_MAX = 0.75f;

    /** Ticks between refreshing what a grip does to its holder, and how long each refresh lasts. */
    private static final int HOLD_PERIOD = 10, HOLD_TICKS = 25;
    /** Exhaustion a level of a rousing grip adds each refresh (a sprinted block is 0.1). [OPEN] until played */
    private static final float ROUSE_EXHAUSTION = 0.1f;

    private RileKinds() {
    }

    public static void register() {
        onStrike("rile", (event, a) -> rouse(event.getEntity(), a.level(), STRUCK_TICKS_PER_LEVEL));
        onStrike("lull", (event, a) -> calm(event.getEntity(), a.level(), STRUCK_TICKS_PER_LEVEL));
        onStruck("rile_attacker", (attacker, a) -> rouse(attacker, a.level(), WORN_TICKS_PER_LEVEL));
        onStruck("lull_attacker", (attacker, a) -> calm(attacker, a.level(), WORN_TICKS_PER_LEVEL));
    }

    private static void rouse(LivingEntity target, int level, int ticksPerLevel) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, level * ticksPerLevel, level - 1));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, level * ticksPerLevel, level - 1));
    }

    private static void calm(LivingEntity target, int level, int ticksPerLevel) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, level * ticksPerLevel, level - 1));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, level * ticksPerLevel, 0));
        if (target instanceof net.minecraft.world.entity.Mob mob)
            mob.setTarget(null);
    }

    /** A hit taken: a rile lining gives a burst of speed, a lull lining slows the wearer a moment as it steadies them. */
    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        int rile = worn(wearer, "worn_rile"), lull = worn(wearer, "worn_lull");
        if (rile > 0)
            wearer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, rile * WORN_TICKS_PER_LEVEL, rile - 1));
        if (lull > 0)
            wearer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, lull * WORN_TICKS_PER_LEVEL, 0));
    }

    /** A grip in either hand: rile quickens the hands and makes them hungry, lull slows the holder. */
    @SubscribeEvent
    public static void onHold(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        var p = event.getEntity();
        if (p.level().isClientSide || p.tickCount % HOLD_PERIOD != 0 || p.isSpectator())
            return;
        int rile = held(p, "rile_wielder");
        if (rile > 0) {
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, HOLD_TICKS, rile - 1, true, false, true));
            p.causeFoodExhaustion(rile * ROUSE_EXHAUSTION);
        }
        if (held(p, "lull_wielder") > 0)
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HOLD_TICKS, 0, true, false, true));
    }

    private static int held(LivingEntity who, String kind) {
        return TideKinds.level(who.getMainHandItem(), kind, who) + TideKinds.level(who.getOffhandItem(), kind, who);
    }

    /** A lull lining or grip takes some of the knock off a blow. */
    @SubscribeEvent
    public static void onKnock(LivingKnockBackEvent event) {
        int lull = worn(event.getEntity(), "worn_lull") + held(event.getEntity(), "lull_wielder");
        if (lull > 0)
            event.setStrength(event.getStrength() * (1f - Math.min(STEADY_MAX, lull * STEADY_PER_LEVEL)));
    }
}

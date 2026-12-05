// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/**
 * The runtime kinds of Rile (Ember: excitation) and Lull (Stasis: calming). Held, {@code rile} excites what a blow strikes, so it moves
 * and strikes faster for a while (a struck mount runs the faster for it); {@code lull} slows and calms it. Worn, {@code worn_rile} turns a
 * hit taken into a short burst of speed and {@code worn_lull} steadies the wearer: less knockback, briefly slower. Nothing wears.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class RileKinds {

    /** Ticks of effect a level gives a struck creature, and of the burst or the steadying a hit taken gives the wearer. [OPEN] until played */
    private static final int STRUCK_TICKS_PER_LEVEL = 60, WORN_TICKS_PER_LEVEL = 30;
    /** Share of knockback a level of worn lull takes off, and the most it can take. [OPEN] until played */
    private static final float STEADY_PER_LEVEL = 0.15f, STEADY_MAX = 0.75f;

    private RileKinds() {
    }

    public static void register() {
        onStrike("rile", (event, a) -> {
            LivingEntity target = event.getEntity();
            int ticks = a.level() * STRUCK_TICKS_PER_LEVEL;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, a.level() - 1));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, ticks, a.level() - 1));
        });
        onStrike("lull", (event, a) -> {
            LivingEntity target = event.getEntity();
            int ticks = a.level() * STRUCK_TICKS_PER_LEVEL;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, a.level() - 1));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0));
            if (target instanceof net.minecraft.world.entity.Mob mob)
                mob.setTarget(null);
        });
    }

    private static int worn(LivingEntity wearer, String kind) {
        int n = 0;
        for (ItemStack piece : GearKinds.worn(wearer))
            n += TideKinds.level(piece, kind);
        return n;
    }

    /** A hit taken: a rile plate gives a burst of speed, a lull plate slows the wearer a moment as it steadies them. */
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

    /** A lull plate takes some of the knock off a blow. */
    @SubscribeEvent
    public static void onKnock(LivingKnockBackEvent event) {
        int lull = worn(event.getEntity(), "worn_lull");
        if (lull > 0)
            event.setStrength(event.getStrength() * (1f - Math.min(STEADY_MAX, lull * STEADY_PER_LEVEL)));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * What a strike style does beyond its blow class and arc (spec 5): the effect ids {@code smash}, {@code sweep}, {@code pierce},
 * {@code chop} and {@code hook}. Effects fire only on a melee swing: a main-hand swing is marked for the tick it resolves
 * ({@link #mark}), an off-hand one carries a {@link StrikeSource}. A cast deals its own blow with a plain attack source and no
 * mark, so it never gets a style's effect (a skill's effect replaces the style's, never adds to it).
 */
public final class StyleEffects {

    /** Attackers whose melee swing resolves this tick. */
    private static final Transient<Boolean> MELEE = Transient.create(1);
    /** The targets one sweeping swing hits this tick, the picked one included. */
    private static final Transient<Integer> SPLIT = Transient.create(1);

    private StyleEffects() {
    }

    /** {@code attacker}'s main-hand melee swing resolves this tick. */
    public static void mark(LivingEntity attacker) {
        MELEE.put(attacker.getUUID(), Boolean.TRUE);
    }

    /** Whether {@code attacker}'s blow {@code source} is a melee swing, not a cast's own hit. */
    public static boolean isMelee(LivingEntity attacker, DamageSource source) {
        // only players cast, so a mob's or a guard's blow is always its swing
        return !(attacker instanceof net.minecraft.world.entity.player.Player) || source instanceof StrikeSource || MELEE.get(attacker.getUUID()) != null;
    }

    /** Whether the main-hand melee swing of {@code attacker} is in progress (always, for anything but a player). */
    public static boolean swinging(LivingEntity attacker) {
        return !(attacker instanceof net.minecraft.world.entity.player.Player) || MELEE.get(attacker.getUUID()) != null;
    }

    /** The style {@code attacker} strikes with {@code weapon} in has effect {@code effect}. */
    public static boolean has(LivingEntity attacker, ItemStack weapon, String effect) {
        Strike.Offered o = Strike.of(attacker, weapon);
        return o != null && effect.equals(o.style().effect());
    }

    /** A sweep hits {@code count} targets this tick: each takes its share. */
    static void split(LivingEntity attacker, int count) {
        SPLIT.put(attacker.getUUID(), count);
    }

    /** The sweep: the blow's damage divided among the targets, each shoved sideways, off the swing line. */
    static void onSweep(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Strike.Offered chosen) {
        if (!"sweep".equals(chosen.style().effect()) || !isMelee(attacker, event.getSource()))
            return;
        int n = SPLIT.getOrDefault(attacker.getUUID(), 1);
        if (n > 1)
            event.setAmount(event.getAmount() / n);
        LivingEntity target = event.getEntity();
        Vec3 look = attacker.getLookAngle();
        double len = Math.hypot(look.x, look.z);
        if (len < 1e-4)
            return;
        double px = -look.z / len, pz = look.x / len;
        double side = Math.signum(px * (target.getX() - attacker.getX()) + pz * (target.getZ() - attacker.getZ()));
        if (side == 0)
            side = 1;
        // knockback pushes against the direction it is given
        target.knockback(ModularTuning.SWEEP_KNOCKBACK, -px * side, -pz * side);
        Feedback.LOGGER.debug("[style-fx] {} sweep split {} on {}", attacker.getScoreboardName(), n, target.getScoreboardName());
    }

    /** The hook: the target is pulled toward the wielder. No bind, no disable. */
    public static void hook(LivingEntity target, LivingEntity attacker) {
        target.knockback(ModularTuning.HOOK_PULL, target.getX() - attacker.getX(), target.getZ() - attacker.getZ());
        Feedback.LOGGER.debug("[style-fx] {} hook pulls {}", attacker.getScoreboardName(), target.getScoreboardName());
    }
}

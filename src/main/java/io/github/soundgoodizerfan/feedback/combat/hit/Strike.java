// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Whether a blow swings or stabs. A pointed weapon bakes how well it does each ({@link Fig#SWING_FIT},
 * {@link Fig#STAB_FIT}); the fighter's {@link Stance} picks, and on auto the better fit does. A blow delivered the worse
 * way does less, down to {@link ModularTuning#STRIKE_FLOOR}, so auto never costs and forcing does. Everything else only
 * swings. Both sides answer alike: the stance is synced and the fits are baked.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Strike {

    /** Set while a thrust that is no ordinary blow (a charge) is being dealt: it stabs whatever the stance says. */
    private static boolean forced;

    private Strike() {
    }

    /** Whether {@code stack} has a point to stab with. */
    public static boolean pointed(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        return f != null && f.get(Fig.STAB_FIT) > 0f;
    }

    /** How the build itself would rather strike. */
    public static Stance.Swing preferred(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        return f != null && f.get(Fig.STAB_FIT) > f.get(Fig.SWING_FIT) ? Stance.Swing.STAB : Stance.Swing.SWING;
    }

    /** How {@code who} strikes with {@code stack}: {@code SWING} or {@code STAB}, never {@code AUTO}. */
    public static Stance.Swing of(LivingEntity who, ItemStack stack) {
        if (!pointed(stack))
            return Stance.Swing.SWING;
        if (forced)
            return Stance.Swing.STAB;
        Stance.Swing chosen = who instanceof Player p ? Stances.of(p).swing() : Stance.Swing.AUTO;
        return chosen == Stance.Swing.AUTO ? preferred(stack) : chosen;
    }

    public static boolean stabs(LivingEntity who, ItemStack stack) {
        return of(who, stack) == Stance.Swing.STAB;
    }

    /** The share of its damage a blow delivered as {@code mode} keeps. */
    public static float share(ItemStack stack, Stance.Swing mode) {
        ModularFigures f = ModularStacks.figures(stack);
        if (f == null || !pointed(stack))
            return 1f;
        float stab = f.get(Fig.STAB_FIT), swing = f.get(Fig.SWING_FIT);
        float best = Math.max(stab, swing);
        return Mth.lerp((mode == Stance.Swing.STAB ? stab : swing) / best, ModularTuning.STRIKE_FLOOR, 1f);
    }

    /** Runs {@code blow} as a thrust whose damage is already worked out. */
    public static void thrust(Runnable blow) {
        forced = true;
        try {
            blow.run();
        } finally {
            forced = false;
        }
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (forced || !(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide)
            return;
        ItemStack weapon = StrikeSource.weapon(attacker, event.getSource());
        if (!pointed(weapon))
            return;
        Stance.Swing mode = of(attacker, weapon);
        float share = share(weapon, mode);
        if (share < 1f)
            event.setAmount(event.getAmount() * share);
        var f = ModularStacks.figures(weapon);
        Feedback.LOGGER.debug("[strike] {} stab fit {} swing fit {} mode {} share {}", attacker.getScoreboardName(),
                f.get(Fig.STAB_FIT), f.get(Fig.SWING_FIT), mode, share);
    }
}

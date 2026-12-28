// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.modular.item.ModularHafted;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearHead;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * How a blow is struck. A build offers the {@link StrikeStyle}s of its live heads (a staff, of its type), each with the fit the
 * bake gave it ({@code style.<id>}); the fighter's {@link Stance} picks one, and on Auto the best fit does. A blow struck in a
 * style that fits worse does less, down to {@link ModularTuning#STRIKE_FLOOR}, so Auto never costs and forcing does. A style the
 * stack does not offer falls to Auto. Both sides answer alike: the stance is synced and the fits are baked.
 */
public final class Strike {

    /**
     * One style a build offers.
     *
     * @param fit  0.01 to 1, the bake's.
     * @param head the index of the head that delivers it, front first; it wears the blow.
     */
    public record Offered(StrikeStyle style, float fit, int head) {
    }

    /** Set while a thrust that is no ordinary blow (a charge) is being dealt: it stabs whatever the stance says. */
    private static boolean forced;

    private Strike() {
    }

    /** The styles {@code stack} offers, front head first, then {@code throw} when it can be thrown; empty for anything not modular. */
    public static List<Offered> offered(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        GearBuild build = ModularStacks.build(stack);
        if (f == null || build == null)
            return List.of();
        // Readers ask every frame (poses) and every blow; the figures component is one instance per baked stack, so it keys the list.
        return OFFERED.computeIfAbsent(f, k -> List.copyOf(compute(stack, k, build)));
    }

    /** Lists by figures instance, dropped with the stack (weak, identity keys). shortcut: a stack's throw stays offered after it breaks until rebaked; the throw itself re-checks. */
    private static final java.util.Map<ModularFigures, List<Offered>> OFFERED = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    private static List<Offered> compute(ItemStack stack, ModularFigures f, GearBuild build) {
        List<Offered> out = new ArrayList<>();
        GearData data = GearData.known();
        List<GearHead> heads = GearHead.of(build, data);
        if (heads.isEmpty())
            // a type with no heads (a staff) carries its styles and bakes no fit: strike is whole, sweep reads the reach
            for (StrikeStyle s : GearHead.typeStyles(build, data))
                out.add(new Offered(s, Mth.clamp("sweep".equals(s.id())
                        ? 0.5f + 0.5f * Mth.clamp(f.get("reach") / ModularTuning.SWEEP_FIT_FULL_REACH, 0f, 1f) : 1f, 0.01f, 1f), 0));
        for (int i = 0; i < heads.size(); i++)
            for (StrikeStyle s : heads.get(i).styles())
                if (f.stats().containsKey(StrikeStyle.key(s.id())) && (int) f.get(StrikeStyle.headKey(s.id())) == i
                        && out.stream().noneMatch(o -> o.style().id().equals(s.id())))
                    out.add(new Offered(s, f.get(StrikeStyle.key(s.id())), i));
        if (ModularHafted.canThrow(stack))
            out.add(new Offered(StrikeStyle.THROW, 1f, 0));
        return out;
    }

    /** Whether {@code stack} offers a line to stab with. */
    public static boolean pointed(ItemStack stack) {
        return offered(stack).stream().anyMatch(o -> o.style().delivery() == StrikeStyle.Delivery.LINE);
    }

    /** {@code o}'s fit in a grip over its limit by {@code strain}: a style that levers the head further from the hand pays more. */
    private static float strained(Offered o, float strain) {
        return strain <= 0f ? o.fit() : o.fit() / (1f + ModularTuning.strainWeight(o.style().id()) * strain);
    }

    /** How far over its grip {@code who} holds {@code stack}: only a player's stance sets a grip, so anyone else strains none. */
    private static float strain(LivingEntity who, ItemStack stack) {
        return who instanceof Player p ? Wielding.strain(p, stack) : 0f;
    }

    /** Auto's pick: the best fit, as {@code strain} leaves it, among the styles Auto may pick; null when the build offers none. */
    private static Offered preferred(List<Offered> all, float strain) {
        Offered best = null, any = null;
        float bestFit = 0f, anyFit = 0f;
        for (Offered o : all) {
            float fit = strained(o, strain);
            if (o.style().auto() && (best == null || fit > bestFit)) {
                best = o;
                bestFit = fit;
            }
            if (o.style().use() != StrikeStyle.Use.THROW && (any == null || fit > anyFit)) {
                any = o;
                anyFit = fit;
            }
        }
        // a build whose melee styles are all forced-only (a sickle's hook) still strikes with its best one
        return best != null ? best : any;
    }

    /**
     * How {@code who} strikes with {@code stack}: the style their stance names if the stack offers it, else Auto's pick; null when
     * the stack offers none (Auto weighs the fits as the wielder's grip strains them). A charge forces the thrust. The attack key never resolves to a throw: a thrown style attacks as Auto.
     */
    public static Offered of(LivingEntity who, ItemStack stack) {
        List<Offered> all = offered(stack);
        if (forced)
            for (Offered o : all)
                if ("thrust".equals(o.style().id()))
                    return o;
        String chosen = who instanceof Player p ? Stances.of(p).style() : "";
        if (!chosen.isEmpty())
            for (Offered o : all)
                if (o.style().id().equals(chosen))
                    return o.style().use() == StrikeStyle.Use.THROW ? preferred(all, strain(who, stack)) : o;
        return preferred(all, strain(who, stack));
    }

    /** Whether holding use throws {@code stack}: {@code who}'s stance is the throw and the stack can be thrown. */
    public static boolean throwing(LivingEntity who, ItemStack stack) {
        return who instanceof Player p && StrikeStyle.THROW.id().equals(Stances.of(p).style()) && ModularHafted.canThrow(stack);
    }

    public static boolean stabs(LivingEntity who, ItemStack stack) {
        Offered chosen = of(who, stack);
        return chosen != null && chosen.style().delivery() == StrikeStyle.Delivery.LINE;
    }

    /**
     * The share of its damage a blow struck in {@code chosen} keeps: its fit as {@code strain} leaves it, over the best unstrained
     * fit the build offers. The reference stays unstrained so a grip over its limit costs damage.
     */
    private static float share(List<Offered> all, Offered chosen, float strain) {
        float best = 0f;
        for (Offered o : all)
            if (o.style().use() != StrikeStyle.Use.THROW)
                best = Math.max(best, o.fit());
        return chosen == null || best <= 0f ? 1f : Mth.lerp(Math.min(1f, strained(chosen, strain) / best), ModularTuning.STRIKE_FLOOR, 1f);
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

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (forced || !(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide)
            return;
        ItemStack weapon = StrikeSource.weapon(attacker, event.getSource());
        List<Offered> all = offered(weapon);
        Offered chosen = of(attacker, weapon);
        if (chosen == null)
            return;
        float share = share(all, chosen, strain(attacker, weapon));
        if (share < 1f)
            event.setAmount(event.getAmount() * share);
        StyleEffects.onSweep(event, attacker, weapon, chosen);
        Feedback.LOGGER.debug("[strike] {} style {} fit {} share {}", attacker.getScoreboardName(), chosen.style().id(), chosen.fit(), share);
    }
}

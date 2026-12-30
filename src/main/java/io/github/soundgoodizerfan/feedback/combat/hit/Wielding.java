// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * How many hands a melee weapon takes, and what that does to the other. Better Combat's two-handed and
 * dual-wielding rules, decided here from the weapon's own baked figures instead of a weapon-attributes file,
 * so every weapon a player can build answers, and the numbers are ours to change.
 *
 * <ul>
 * <li><b>Grip:</b> the fighter's {@link Stance}, or on auto the weapon's {@link #load}: past what one hand holds
 * ({@link #ONE_HAND_LOAD}) it takes both. A two-handed grip shuts the off hand: no off-hand strike, no dual
 * wielding, no off-hand parry.</li>
 * <li><b>Strain:</b> a grip holding more than it can ({@link #strain}) swings slower, parries worse and costs
 * stamina each blow, smoothly with how far over it is. Forcing one hand on a heavy weapon is allowed and paid.</li>
 * <li><b>Dual wielding:</b> an unbroken one-handed strike weapon in each hand. Left click then swings the
 * main hand and right click the off hand, always (client/UpswingSwing), and attack speed rises by {@link #DUAL_SPEED} (DualWieldBoost).</li>
 * </ul>
 * Every figure is a placeholder until played.
 */
public final class Wielding {

    /** The {@link #load} one hand holds without strain, and two. */
    public static final float ONE_HAND_LOAD = 4.2f, TWO_HAND_LOAD = 8.4f;
    /** How much a head-heavy balance adds to the load, about the balance that adds nothing. */
    public static final float LOAD_BALANCE = 0.5f, LOAD_EVEN_BALANCE = 0.4f;
    /** What each whole share of strain does: slows the swing, lengthens parry recovery, narrows the window, costs stamina. */
    public static final float STRAIN_SLOW = 0.8f, STRAIN_RECOVERY = 0.8f, STRAIN_WINDOW = 0.3f, STRAIN_STAMINA = 8f;
    /** Attack speed multiplier while dual wielding (Better Combat's default is 1.2). */
    public static final float DUAL_SPEED = 1.2f;

    private Wielding() {
    }

    /** What the hands have to hold: the baked mass, levered out by reach and by a head-heavy balance. */
    public static float load(ItemStack stack) {
        var f = ModularStacks.figures(stack);
        if (f == null)
            return 0f;
        return f.get(Fig.MASS) * (1 + ParryTuning.HEFT_REACH * Math.max(0f, f.get(Fig.REACH)))
                * (1 + LOAD_BALANCE * (f.get(Fig.BALANCE) - LOAD_EVEN_BALANCE));
    }

    /** The grip {@code player} holds {@code stack} in: their stance's, else the one its load asks for. */
    public static Stance.Grip grip(Player player, ItemStack stack) {
        Stance.Grip chosen = Stances.of(player).grip();
        if (chosen != Stance.Grip.AUTO)
            return chosen;
        return OffhandStrike.strikes(stack) && load(stack) > ONE_HAND_LOAD ? Stance.Grip.TWO : Stance.Grip.ONE;
    }

    /** How far over its grip a strike weapon is: 0 within it, 1 at twice what it holds. */
    public static float strain(Player player, ItemStack stack) {
        if (Stances.bare(player) || !OffhandStrike.strikes(stack))
            return 0f;
        float holds = grip(player, stack) == Stance.Grip.TWO ? TWO_HAND_LOAD : ONE_HAND_LOAD;
        return Math.max(0f, load(stack) / (holds * (1f + Stats.of(player, Stat.GRIP))) - 1f);
    }

    /** What strain multiplies the swing speed by. */
    public static float speedFactor(Player player, ItemStack stack) {
        return 1f / (1f + STRAIN_SLOW * strain(player, stack));
    }

    /** Whether {@code stack} is a strike weapon {@code player} holds in both hands. */
    public static boolean isTwoHanded(Player player, ItemStack stack) {
        return OffhandStrike.strikes(stack) && grip(player, stack) == Stance.Grip.TWO;
    }

    /** The weapon's heaviness, 0 to 1: the parry window's own measure of mass against reach. */
    public static float heaviness(ItemStack stack) {
        var figures = ModularStacks.figures(stack);
        return figures == null ? 0.5f : ParryTuning.heaviness(figures.get(Fig.MASS), figures.get(Fig.REACH));
    }

    /** Whether {@code player} can strike with {@code stack} in one hand. */
    public static boolean isOneHandedStrike(Player player, ItemStack stack) {
        return OffhandStrike.strikes(stack) && !isTwoHanded(player, stack);
    }

    /** A one-handed strike weapon in each hand. */
    public static boolean dualWielding(Player player) {
        return !Stances.bare(player) && isOneHandedStrike(player, player.getMainHandItem()) && isOneHandedStrike(player, player.getOffhandItem());
    }

    /** Whether a two-handed grip on either hand's weapon has shut the off hand. */
    public static boolean offHandBlocked(Player player) {
        return !Stances.bare(player) && (isTwoHanded(player, player.getMainHandItem()) || isTwoHanded(player, player.getOffhandItem()));
    }
}

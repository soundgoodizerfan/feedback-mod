// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.Set;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * What combat code asks of the styles. Only players have pools: any other entity reads as no
 * modifier and nothing unlocked (mobs adopting the kit later go through this same API).
 *
 * <p>{@link #unlocked} is where "bought OR a worn item grants the move" gets decided.
 */
public final class Skills {

    private Skills() {
    }

    /**
     * Whether {@code who} has the move {@code move}: a level that teaches it, or worn gear that grants it (plan
     * 2.8: the move id as a {@code feedback:} grant, same as {@code feedback:punch_projectiles}). Server-side
     * checks only; it is never a reason to refuse a machine or a recipe.
     */
    public static boolean unlocked(LivingEntity who, String move) {
        return owned(who, move) && gearAllows(who, move);
    }

    /** Whether {@code move} asks for a feature ({@code needs_feature}) and what {@code who} holds has it. */
    public static boolean gearAllows(LivingEntity who, String move) {
        var need = needsFeature(move);
        return need.isEmpty() || Features.has(who, need.get());
    }

    /** The feature {@code move} needs, if any. */
    public static java.util.Optional<String> needsFeature(String move) {
        var unlockers = Styles.get().unlockers(move);
        return unlockers.isEmpty() ? java.util.Optional.empty() : unlockers.get(0).skill().needsFeature();
    }

    /** As {@link #unlocked} but ignoring {@code needs_feature}: the player has the skill (learned or granted), whatever is in their hand. */
    public static boolean owned(LivingEntity who, String move) {
        if (!(who instanceof Player player))
            return false;
        if (!io.github.soundgoodizerfan.feedback.combat.gear.CombatGear
                .granting(who, io.github.soundgoodizerfan.feedback.Feedback.id(move)).isEmpty())
            return true;
        SkillPools pools = SkillPools.of(player);
        for (Styles.Unlocker u : Styles.get().unlockers(move))
            // an opened skill goes with the one that opens it, however that one is had
            if (u.from().map(parent -> owned(who, parent)).orElseGet(() -> pools.level(u.style()) >= u.level()))
                return true;
        return false;
    }

    /** Whether {@code player} has climbed to a level that teaches {@code move}, or to one whose skill opens it; worn gear is not asked. */
    public static boolean learned(Player player, String move) {
        SkillPools pools = SkillPools.of(player);
        for (Styles.Unlocker u : Styles.get().unlockers(move))
            if (u.from().map(parent -> learned(player, parent)).orElseGet(() -> pools.level(u.style()) >= u.level()))
                return true;
        return false;
    }

    /**
     * The worn piece whose own part lends {@code player} the move, or the one that opens it, and so takes the wear of using it. Empty when the
     * player has learned the skill, and when what gives it is a module, a blob or a stone, which takes its own price.
     */
    public static net.minecraft.world.item.ItemStack lender(Player player, String move) {
        if (learned(player, move))
            return net.minecraft.world.item.ItemStack.EMPTY;
        var id = io.github.soundgoodizerfan.feedback.Feedback.id(move);
        var stack = io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.granting(player, id);
        if (!stack.isEmpty())
            return io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.lends(stack).contains(id) ? stack : net.minecraft.world.item.ItemStack.EMPTY;
        for (Styles.Unlocker u : Styles.get().unlockers(move)) {
            var from = u.from().map(parent -> lender(player, parent)).orElse(net.minecraft.world.item.ItemStack.EMPTY);
            if (!from.isEmpty())
                return from;
        }
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    /** As {@link #owned}, leaving out what the worn items {@code skip} matches grant. */
    public static boolean ownedWithout(Player player, String move, java.util.function.Predicate<net.minecraft.world.item.ItemStack> skip) {
        var id = io.github.soundgoodizerfan.feedback.Feedback.id(move);
        for (var stack : io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.worn(player)) {
            var grants = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.GRANTS.get());
            boolean whole = !(stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1);
            if (whole && grants != null && grants.contains(id) && !skip.test(stack))
                return true;
        }
        SkillPools pools = SkillPools.of(player);
        for (Styles.Unlocker u : Styles.get().unlockers(move))
            if (u.from().map(parent -> owned(player, parent)).orElseGet(() -> pools.level(u.style()) >= u.level()))
                return true;
        return false;
    }

    /** Multiplier on the poison a fume dose gives. */
    public static float fumeShare(LivingEntity who) {
        if (io.github.soundgoodizerfan.feedback.suit.Seal.sealed(who))
            return io.github.soundgoodizerfan.feedback.core.FTuning.SEALED_FUME_SHARE;
        // A filter mask does better than a scarf and the two do not add: the better one counts.
        if (io.github.soundgoodizerfan.feedback.modular.item.ModularRespirator.filtering(who))
            return io.github.soundgoodizerfan.feedback.core.FTuning.RESPIRATOR_FUME_SHARE;
        float cut = io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.of(who).fumeCut();
        if (cut > 0f)
            io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.wear(who, io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.FUME_CUT);
        return 1f - cut;
    }

    /** Why the next level of a style cannot be bought, for the screen; {@code NONE} when it can. */
    public enum Refusal {
        NONE, TOP, HALF_FULL, MAIN_TAKEN, NONE_LEFT
    }

    /** The style of {@code half} that has been climbed past {@link Style#SIDE_LEVEL}, if any: the half's main one. */
    public static java.util.Optional<Style> main(SkillPools pools, Style.Half half) {
        return Styles.get().styles().stream().filter(s -> s.half() == half && pools.level(s) > Style.SIDE_LEVEL).findFirst();
    }

    /**
     * Whether the next level of {@code style} can be bought now, asked by the server before a purchase and by the screen for its reason.
     * The cap: in each half at most {@link Style#STYLES_PER_HALF} styles are begun, and only one goes past {@link Style#SIDE_LEVEL}.
     * No style is declared the main one; climbing past there makes it so.
     */
    public static Refusal refusal(SkillPools pools, Style style) {
        int level = pools.level(style);
        if (level >= Style.LEVELS)
            return Refusal.TOP;
        if (level == 0 && Styles.get().styles().stream().filter(s -> s.half() == style.half() && pools.level(s) > 0).count() >= Style.STYLES_PER_HALF)
            return Refusal.HALF_FULL;
        if (level >= Style.SIDE_LEVEL && main(pools, style.half()).filter(m -> !m.style().equals(style.style())).isPresent())
            return Refusal.MAIN_TAKEN;
        return pools.free() <= 0 ? Refusal.NONE_LEFT : Refusal.NONE;
    }

    /** Spends a level on {@code level} of {@code style} if it is the next one and nothing refuses it ({@link #refusal}). */
    public static boolean buy(ServerPlayer player, String style, int level) {
        var found = Styles.get().find(style);
        SkillPools pools = SkillPools.of(player);
        if (found.isEmpty() || level != pools.level(found.get()) + 1 || refusal(pools, found.get()) != Refusal.NONE)
            return false;
        SkillPools.set(player, pools.withLevel(style, level).withFree(pools.free() - 1));
        return true;
    }

    /** Forgets every level and gives them all back to spend. @return whether there was any. */
    public static boolean respec(ServerPlayer player) {
        SkillPools pools = SkillPools.of(player);
        if (pools.levels().isEmpty())
            return false;
        SkillPools.set(player, pools.withFree(pools.earned()).withLevels(java.util.Map.of()));
        return true;
    }
}

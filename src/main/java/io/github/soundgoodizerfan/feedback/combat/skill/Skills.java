// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.Set;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * What combat code asks of the skill trees. Only players have pools: any other entity reads as no
 * modifier and nothing unlocked (mobs adopting the kit later go through this same API).
 *
 * <p>{@link #unlocked} is where "bought OR a worn item grants the move" gets decided.
 */
public final class Skills {

    private Skills() {
    }

    /**
     * Whether {@code who} has the move {@code move}: a bought unlock node, or worn gear that grants it (plan
     * 2.8: the move id as a {@code feedback:} grant, same as {@code feedback:punch_projectiles}). Server-side
     * checks only; it is never a reason to refuse a machine or a recipe.
     */
    public static boolean unlocked(LivingEntity who, String move) {
        return owned(who, move) && gearAllows(who, move);
    }

    /** Whether the node that unlocks {@code move} asks for a feature ({@code needs_feature}) and what {@code who} holds has it. */
    public static boolean gearAllows(LivingEntity who, String move) {
        var need = needsFeature(move);
        return need.isEmpty() || Features.has(who, need.get());
    }

    /** The feature the node unlocking {@code move} needs, if any. */
    public static java.util.Optional<String> needsFeature(String move) {
        var unlockers = SkillTrees.get().unlockers(move);
        return unlockers.isEmpty() ? java.util.Optional.empty() : unlockers.get(0).node().needsFeature();
    }

    /** As {@link #unlocked} but ignoring {@code needs_feature}: the player has the skill (bought or granted), whatever is in their hand. */
    public static boolean owned(LivingEntity who, String move) {
        if (!(who instanceof Player player))
            return false;
        if (!io.github.soundgoodizerfan.feedback.combat.gear.CombatGear
                .granting(who, io.github.soundgoodizerfan.feedback.Feedback.id(move)).isEmpty())
            return true;
        SkillPools pools = SkillPools.of(player);
        for (SkillTrees.Unlocker u : SkillTrees.get().unlockers(move))
            if (pools.has(u.tree(), u.node().id()))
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

    /** Why a node cannot be bought, for the screen; {@code NONE} when it can. */
    public enum Refusal {
        NONE, OWNED, REQUIRES, HALF_FULL, MAIN_TAKEN, POINTS
    }

    /** The tree of {@code half} that has been bought past its first {@link SkillTree#SIDE_DEPTH} nodes, if any: the half's main tree. */
    public static java.util.Optional<SkillTree> main(SkillPools pools, SkillTree.Half half) {
        for (SkillTree t : SkillTrees.get().trees())
            if (t.half() == half)
                for (SkillTree.Node n : t.nodes())
                    if (t.deep(n.id()) && pools.has(t, n.id()))
                        return java.util.Optional.of(t);
        return java.util.Optional.empty();
    }

    /**
     * Whether {@code node} of {@code tree} can be bought now, asked by the server before a purchase and by the screen for its reason.
     * The cap: in each half at most {@link SkillTree#TREES_PER_HALF} trees hold bought nodes, and only one goes past its first
     * {@link SkillTree#SIDE_DEPTH}. No tree is declared the main one; a deep purchase makes it so.
     */
    public static Refusal refusal(SkillPools pools, SkillTree tree, SkillTree.Node node) {
        if (pools.has(tree, node.id()))
            return Refusal.OWNED;
        if (pools.count(tree) == 0 && SkillTrees.get().trees().stream()
                .filter(t -> t.half() == tree.half() && pools.count(t) > 0).count() >= SkillTree.TREES_PER_HALF)
            return Refusal.HALF_FULL;
        if (tree.deep(node.id()) && main(pools, tree.half()).filter(m -> !m.tree().equals(tree.tree())).isPresent())
            return Refusal.MAIN_TAKEN;
        if (!node.requires().stream().allMatch(r -> pools.has(tree, r)))
            return Refusal.REQUIRES;
        return pools.points() < node.cost() ? Refusal.POINTS : Refusal.NONE;
    }

    /** Buys {@code node} of {@code tree} if nothing refuses it ({@link #refusal}). */
    public static boolean buy(ServerPlayer player, String tree, String node) {
        var owner = SkillTrees.get().find(tree);
        var found = owner.flatMap(t -> t.node(node));
        SkillPools pools = SkillPools.of(player);
        if (found.isEmpty() || refusal(pools, owner.get(), found.get()) != Refusal.NONE)
            return false;
        SkillPools.set(player, pools.bought(tree, node, found.get().cost()));
        return true;
    }

    /** Un-buys everything and refunds each node's cost. @return whether anything was owned. */
    public static boolean respec(ServerPlayer player) {
        SkillPools pools = SkillPools.of(player);
        if (pools.unlocked().isEmpty())
            return false;
        int back = 0;
        for (SkillTree t : SkillTrees.get().trees())
            for (SkillTree.Node n : t.nodes())
                if (pools.unlocked().contains(SkillPools.key(t.tree(), n.id())))
                    back += n.cost();
        SkillPools.set(player, pools.withUnlocked(Set.of()).withPoints(pools.points() + back));
        return true;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import java.util.HashSet;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillTree.Figure;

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

    /** Sum of the bought figure-modifier nodes' amounts for {@code figure}; 0 for a non-player. */
    public static float modifier(LivingEntity who, Figure figure) {
        if (!(who instanceof Player player))
            return 0f;
        SkillPools pools = SkillPools.of(player);
        float sum = 0f;
        for (SkillTree t : SkillTrees.get().trees())
            for (SkillTree.Node n : t.nodes())
                if (n.effect().figure().filter(figure::equals).isPresent() && pools.has(t.tree(), n.id()))
                    sum += n.effect().amount();
        return sum;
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
        for (SkillTree t : SkillTrees.get().trees())
            for (SkillTree.Node n : t.nodes())
                if (n.effect().unlock().filter(move::equals).isPresent())
                    return n.needsFeature();
        return java.util.Optional.empty();
    }

    /** As {@link #unlocked} but ignoring {@code needs_feature}: the player has the skill (bought or granted), whatever is in their hand. */
    public static boolean owned(LivingEntity who, String move) {
        if (!(who instanceof Player player))
            return false;
        if (!io.github.soundgoodizerfan.feedback.combat.gear.CombatGear
                .granting(who, io.github.soundgoodizerfan.feedback.Feedback.id(move)).isEmpty())
            return true;
        SkillPools pools = SkillPools.of(player);
        for (SkillTree t : SkillTrees.get().trees())
            for (SkillTree.Node n : t.nodes())
                if (n.effect().unlock().filter(move::equals).isPresent() && pools.has(t.tree(), n.id()))
                    return true;
        return false;
    }

    /** Parry tuning hook: the held weapon's figures with the bought modifiers applied. */
    public static io.github.soundgoodizerfan.feedback.combat.parry.ParryStats tune(LivingEntity who,
            io.github.soundgoodizerfan.feedback.combat.parry.ParryStats st) {
        return new io.github.soundgoodizerfan.feedback.combat.parry.ParryStats(
                Math.max(1, st.window() + Math.round(modifier(who, Figure.PARRY_WINDOW))),
                Math.max(1, st.recovery() + Math.round(modifier(who, Figure.PARRY_RECOVERY))),
                st.coneHalfDeg(), st.mass(), st.hand(), st.stack(),
                st.projectilesOnly(), st.redirect(), st.knock());
    }

    /** Forging tempo steps the player can climb to: none without Cadence, one with it, more per {@code FORGE_TEMPO} node. */
    public static int forgeTempoCap(LivingEntity who) {
        return owned(who, "forge_cadence") ? 1 + Math.max(0, Math.round(modifier(who, Figure.FORGE_TEMPO))) : 0;
    }

    /** Whether one near-miss at the forge keeps the streak alive. */
    public static boolean forgeSteady(LivingEntity who) {
        return owned(who, "forge_steady");
    }

    /** Extra ticks a grab holds before the hand tires. */
    public static int grabHoldTicks(LivingEntity who) {
        return Math.max(0, Math.round(modifier(who, Figure.GRAB_HOLD)));
    }

    /** Multiplier on the roll's launch speed: distance scales with it. */
    public static double rollSpeedScale(LivingEntity who) {
        return Math.max(0.25, 1 + modifier(who, Figure.ROLL_DISTANCE) / SkillTuning.ROLL_BASE_BLOCKS);
    }

    /** Multiplier on stamina regen while the bar is low: {@code LOW_STAMINA_REGEN} nodes add a fraction. */
    public static float lowStaminaRegen(LivingEntity who) {
        return Math.max(1f, 1 + modifier(who, Figure.LOW_STAMINA_REGEN));
    }

    /** Multiplier on a tether's pull on {@code who}: a crouched player with {@code FOOTING} holds back a share, and worn armour mass adds to the hold. */
    public static float tetherPullScale(LivingEntity who) {
        float lee = leeSide(who) ? 0.5f : 1f;
        float footing = who.isShiftKeyDown() ? modifier(who, Figure.FOOTING) : 0f;
        if (footing <= 0f)
            return lee;
        float body = Math.max(1f, io.github.soundgoodizerfan.feedback.combat.tether.BodyMass.of(who));
        return lee * (1f - Math.min(0.7f, footing * (1f + io.github.soundgoodizerfan.feedback.combat.tether.BodyMass.armour(who) / body)));
    }

    /** Lee side: crouched with a full block against you (at foot or head height), you are sheltered from a pull and a shove. */
    public static boolean leeSide(LivingEntity who) {
        if (!who.isShiftKeyDown() || !unlocked(who, "lee_side"))
            return false;
        var level = who.level();
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL)
            for (int dy = 0; dy <= 1; dy++) {
                var pos = who.blockPosition().above(dy).relative(d);
                if (level.getBlockState(pos).isFaceSturdy(level, pos, d.getOpposite()))
                    return true;
            }
        return false;
    }

    /** Extra ticks one click keeps a hand crank turning, when the crank's network carries a load. */
    public static int crankBeat(LivingEntity who) {
        return Math.max(0, Math.round(modifier(who, Figure.CRANK_BEAT)));
    }

    /** How far, in pad pitches, the soldering tip may stray before a joint bridges: the base plus the quiet hand, plus the anchored hand when the iron was lifted crouched (opening a screen releases the key, so the stance is read at the lift). */
    public static float solderTolerance(LivingEntity who, boolean braced) {
        return io.github.soundgoodizerfan.feedback.core.FTuning.SOLDER_BRIDGE_OFFSET_PITCHES + Math.max(0f, modifier(who, Figure.SOLDER_QUIET))
                + (braced ? Math.max(0f, modifier(who, Figure.SOLDER_BRACED)) : 0f);
    }

    /** Extra ticks of roll i-frames (and roll length with them). */
    public static int rollIFrames(LivingEntity who) {
        return Math.max(0, Math.round(modifier(who, Figure.I_FRAMES)));
    }

    /** Resolution steps a carried instrument gains: each halves its step, zero stays the truth tier. */
    public static int fineEyeSteps(LivingEntity who) {
        return Math.max(0, Math.round(modifier(who, Figure.FINE_EYE)));
    }

    /** Multiplier on the poison a fume dose gives. */
    public static float fumeShare(LivingEntity who) {
        float share = Math.max(0.1f, 1 - modifier(who, Figure.FUME_SOFTEN));
        if (io.github.soundgoodizerfan.feedback.suit.Seal.sealed(who))
            return share * io.github.soundgoodizerfan.feedback.core.FTuning.SEALED_FUME_SHARE;
        // A filter mask does better than a scarf and the two do not add: the better one counts.
        if (io.github.soundgoodizerfan.feedback.modular.item.ModularRespirator.filtering(who))
            return share * io.github.soundgoodizerfan.feedback.core.FTuning.RESPIRATOR_FUME_SHARE;
        float cut = io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.of(who).fumeCut();
        if (cut > 0f)
            io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.wear(who, io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.FUME_CUT);
        return share * (1f - cut);
    }

    /** Multiplier on how fast the radiation dose clears. */
    public static float radiationClearance(LivingEntity who) {
        return 1 + Math.max(0f, modifier(who, Figure.RAD_RECOVERY));
    }

    /** Multiplier on the food a stroke of hand work (hammer, file, drill, saw, a craft swing) costs. */
    public static float handWorkShare(LivingEntity who) {
        return Math.max(0.3f, 1 - modifier(who, Figure.HAND_EASE));
    }

    /** Multiplier on the hazard effects of risky food, bitten or eaten. */
    public static float foodHazardShare(LivingEntity who) {
        return Math.max(0.1f, 1 - modifier(who, Figure.FOOD_SOFTEN));
    }

    /** Buys {@code node} of {@code tree} if it exists, is not owned, its requirements are owned and the pool covers it. */
    public static boolean buy(ServerPlayer player, String tree, String node) {
        var owner = SkillTrees.get().find(tree);
        var found = owner.flatMap(t -> t.node(node));
        SkillPools pools = SkillPools.of(player);
        if (found.isEmpty() || pools.has(tree, node) || pools.points(owner.get().pool()) < found.get().cost()
                || !found.get().requires().stream().allMatch(r -> pools.has(tree, r)))
            return false;
        var tag = found.get().exclusive();
        if (tag.isPresent() && SkillTrees.get().find(tree).get().nodes().stream()
                .anyMatch(n -> tag.equals(n.exclusive()) && pools.has(tree, n.id())))
            return false;
        SkillPools.set(player, pools.bought(owner.get().pool(), tree, node, found.get().cost()));
        return true;
    }

    /** Un-buys everything and refunds each node's cost to its tree's pool. @return whether anything was owned. */
    public static boolean respec(ServerPlayer player) {
        SkillPools pools = SkillPools.of(player);
        if (pools.unlocked().isEmpty())
            return false;
        Set<String> owned = new HashSet<>(pools.unlocked());
        SkillPools next = pools.withUnlocked(Set.of());
        for (SkillTree t : SkillTrees.get().trees())
            for (SkillTree.Node n : t.nodes())
                if (owned.contains(SkillPools.key(t.tree(), n.id())))
                    next = next.withPoints(t.pool(), next.points(t.pool()) + n.cost());
        SkillPools.set(player, next);
        return true;
    }
}

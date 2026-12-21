// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * One skill tree, from {@code data/<ns>/skill_tree/*.json}: {@code {"tree": id, "nodes": [{id, cost,
 * requires, effect, branch?, exclusive?}]}}. A node's effect is a figure nudge
 * ({@code {"figure": "parry_window", "amount": 2}}), a move unlock ({@code {"unlock": "riposte"}}) or a
 * {@link Modifier} ({@code {"modifier": "wind_up"}}).
 * Unlocks gate the player's own combat moves only, never a machine or a recipe (plan 0.1's guard).
 * {@code branch} is display grouping (a weapon family name for the melee tree); weapons are matched by
 * baked family, never an item id.
 */
public record SkillTree(String tree, List<Node> nodes) {

    /** The figures a node may nudge, additively. Units in the comments. */
    public enum Figure implements StringRepresentable {
        /** Ticks added to the parry's active window. */
        PARRY_WINDOW,
        /** Ticks added to the parry's recovery lockout (negative shortens it). */
        PARRY_RECOVERY,
        /** Blocks added to the roll's slide. */
        ROLL_DISTANCE,
        /** Ticks added to the roll's invulnerable window. */
        I_FRAMES,
        /** Fraction added to the stagger a parry delivers (0.25 is a quarter more). */
        STAGGER_POWER,
        /** Degrees added to a redirected projectile's inaccuracy (negative tightens it). */
        REDIRECT_INACCURACY,
        /** Ticks added to how long a {@code TIME} rearm takes (negative shortens it). */
        REARM_TICKS,
        /** Fraction added to the stagger a kick delivers into a wall (0.5 is half again). */
        KICK_WALL_BONUS,
        /** Ticks added to how long a grab holds. */
        GRAB_HOLD,
        /** Fraction taken off the extra time a reload takes with a gun in each hand (0.5 halves the extra). */
        DUAL_RELOAD,
        /** Fraction taken off an open bolt's spread and kick while it keeps cycling (0.2 is a fifth less). */
        RUNNING_BOLT,
        /** Fraction added to stamina regen while the bar is under {@code Stamina.LOW} (1 doubles it). */
        LOW_STAMINA_REGEN,
        /** Added to the ratio of body mass to yours that Shove and Carry will carry (rather than shove): 0.5 is half again your weight. */
        CARRY_RATIO,
        /** Fraction added to a melee blow at a full sprint by an average body: speed times mass (0.4 is two-fifths more). */
        MOMENTUM_HIT,
        /** Fraction taken off a tether's pull on you while crouched, scaled up by worn armour mass (0.3 is under a third bare). */
        FOOTING,
        /** Ticks a click on a hand crank keeps it turning, added while the crank's network is under load. */
        CRANK_BEAT,
        /** Pad pitches added to how far the tip may stray before a joint bridges, while crouched (the anchored hand). */
        SOLDER_BRACED,
        /** Pad pitches added to how far the tip may stray before a joint bridges (the quiet hand). */
        SOLDER_QUIET,
        /** Fraction taken off how far your footsteps carry to a vibration listener (0.25 is a quarter nearer). */
        STEP_HUSH,
        /** Fraction taken off how far the vibrations of your hands (breaking, placing, opening, pressing) carry. */
        HAND_HUSH,
        /** Share of the worn armour's movement-speed penalty handed back (0.25 returns a quarter of it). */
        LIGHT_FOOT,
        /** Fraction taken off the spread that walking adds to a shot (0.5 halves the extra). */
        STEADY_WALK,
        /** Fraction taken off every reload beat (0.2 is a fifth quicker). */
        PRACTISED_RELOAD,
        /** Steps added to how high the forging tempo climbs once Cadence is learned (each step is a streak of clean blows). */
        FORGE_TEMPO,
        /** Resolution steps a carried instrument reads finer, each halving its step (capped at the truth tier). */
        FINE_EYE,
        /** Fraction taken off the poison a fume dose gives (0.3 is under a third less). */
        FUME_SOFTEN,
        /** Fraction added to how fast the radiation dose clears (0.5 is half again). */
        RAD_RECOVERY,
        /** Fraction taken off the hazard effects of eating or biting risky food (0.4 is two fifths off). */
        FOOD_SOFTEN,
        /** Fraction taken off the wear a worn part holds when a tool is taken apart (-0.25 returns parts as if a quarter less worn). */
        SALVAGE_WEAR,
        /** Fraction added to the power of a demolition charge you light (-0.3 is three tenths less blast, so a tighter radius). */
        CHARGE_TAMP,
        /** Fraction taken off the food a stroke of hand work costs (0.25 is a quarter less): the practised hand wastes no effort. */
        HAND_EASE;

        static final Codec<Figure> CODEC = StringRepresentable.fromEnum(Figure::values);
        static final StreamCodec<ByteBuf, Figure> STREAM = ByteBufCodecs.idMapper(i -> values()[i], Figure::ordinal);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Effect(Optional<Figure> figure, float amount, Optional<String> unlock, Optional<Modifier> modifier) {
        static final Codec<Effect> CODEC = RecordCodecBuilder.<Effect>create(i -> i.group(
                Figure.CODEC.optionalFieldOf("figure").forGetter(Effect::figure),
                Codec.FLOAT.optionalFieldOf("amount", 0f).forGetter(Effect::amount),
                Codec.STRING.optionalFieldOf("unlock").forGetter(Effect::unlock),
                Modifier.CODEC.optionalFieldOf("modifier").forGetter(Effect::modifier)).apply(i, Effect::new))
                .validate(e -> (e.figure.isPresent() ? 1 : 0) + (e.unlock.isPresent() ? 1 : 0) + (e.modifier.isPresent() ? 1 : 0) == 1
                        ? DataResult.success(e)
                        : DataResult.error(() -> "effect needs exactly one of figure, unlock or modifier"));
        static final StreamCodec<ByteBuf, Effect> STREAM = StreamCodec.composite(
                ByteBufCodecs.optional(Figure.STREAM), Effect::figure,
                ByteBufCodecs.FLOAT, Effect::amount,
                ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), Effect::unlock,
                ByteBufCodecs.optional(Modifier.STREAM), Effect::modifier,
                Effect::new);
    }

    /**
     * What spends a technique and what gives it back (spec 3.2). A technique that fires is spent until its rearm
     * happens: {@code TIME} a fixed number of ticks, {@code STRIKE} the player lands a melee hit, {@code PARRY}
     * the player completes a parry, {@code STAGGER} the player staggers a target.
     */
    public enum Rearm implements StringRepresentable {
        TIME, STRIKE, PARRY, STAGGER;

        static final Codec<Rearm> CODEC = StringRepresentable.fromEnum(Rearm::values);
        static final StreamCodec<ByteBuf, Rearm> STREAM = ByteBufCodecs.idMapper(i -> values()[i], Rearm::ordinal);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * {@code exclusive}: nodes of one tree sharing a tag cannot both be owned (stem variants); respec to swap.
     * {@code rearm}: the rule that rearms this technique; a node without one inherits its requirement's (the
     * stem's), so variants share the stem's clock unless they name their own.
     * {@code needsFeature}: a physical feature ({@link Features}) the thing in hand must have for this skill to work. The skill
     * is still owned and slottable without it; it just does nothing in the wrong hands. Only a node may ask this, never a tree.
     * {@code needs}, {@code leaves}, {@code consumes}: the combo declaration (skill rework spec 3.4), the state a move needs on its target,
     * the states it leaves and whether it ends the one it needed; read through {@code combat/cast/Combo}.
     * {@code movesYou}: the move carries the fighter (a charge, a leap); what Ironfoot refuses.
     */
    public record Node(String id, int cost, List<String> requires, Effect effect, Optional<String> branch,
            Optional<String> exclusive, Optional<Rearm> rearm, Optional<String> needsFeature,
            Optional<FightState> needs, List<FightState> leaves, boolean consumes, boolean movesYou) {
        static final Codec<Node> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Node::id),
                Codec.intRange(0, Integer.MAX_VALUE).fieldOf("cost").forGetter(Node::cost),
                Codec.STRING.listOf().optionalFieldOf("requires", List.of()).forGetter(Node::requires),
                Effect.CODEC.fieldOf("effect").forGetter(Node::effect),
                Codec.STRING.optionalFieldOf("branch").forGetter(Node::branch),
                Codec.STRING.optionalFieldOf("exclusive").forGetter(Node::exclusive),
                Rearm.CODEC.optionalFieldOf("rearm").forGetter(Node::rearm),
                Codec.STRING.optionalFieldOf("needs_feature").forGetter(Node::needsFeature),
                FightState.CODEC.optionalFieldOf("needs").forGetter(Node::needs),
                FightState.CODEC.listOf().optionalFieldOf("leaves", List.of()).forGetter(Node::leaves),
                Codec.BOOL.optionalFieldOf("consumes", false).forGetter(Node::consumes),
                Codec.BOOL.optionalFieldOf("moves_you", false).forGetter(Node::movesYou)).apply(i, Node::new));
        // Twelve fields: past StreamCodec.composite's six, so written out.
        static final StreamCodec<ByteBuf, Node> STREAM = StreamCodec.of(Node::write, Node::read);

        private static void write(ByteBuf buf, Node n) {
            ByteBufCodecs.STRING_UTF8.encode(buf, n.id);
            ByteBufCodecs.VAR_INT.encode(buf, n.cost);
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, n.requires);
            Effect.STREAM.encode(buf, n.effect);
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).encode(buf, n.branch);
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).encode(buf, n.exclusive);
            ByteBufCodecs.optional(Rearm.STREAM).encode(buf, n.rearm);
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).encode(buf, n.needsFeature);
            ByteBufCodecs.optional(FightState.STREAM).encode(buf, n.needs);
            FightState.STREAM.apply(ByteBufCodecs.list()).encode(buf, n.leaves);
            ByteBufCodecs.BOOL.encode(buf, n.consumes);
            ByteBufCodecs.BOOL.encode(buf, n.movesYou);
        }

        private static Node read(ByteBuf buf) {
            return new Node(ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf), Effect.STREAM.decode(buf),
                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).decode(buf),
                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).decode(buf),
                    ByteBufCodecs.optional(Rearm.STREAM).decode(buf),
                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).decode(buf),
                    ByteBufCodecs.optional(FightState.STREAM).decode(buf),
                    FightState.STREAM.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.BOOL.decode(buf));
        }
    }

    public static final Codec<SkillTree> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("tree").forGetter(SkillTree::tree),
            Node.CODEC.listOf().fieldOf("nodes").forGetter(SkillTree::nodes)).apply(i, SkillTree::new));

    public static final StreamCodec<ByteBuf, SkillTree> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SkillTree::tree,
            Node.STREAM.apply(ByteBufCodecs.list()), SkillTree::nodes,
            SkillTree::new);

    /** The rearm rule of {@code node}: its own, else the first requirement's that has one, else {@code TIME}. */
    public Rearm rearmOf(Node node) {
        if (node.rearm().isPresent())
            return node.rearm().get();
        for (String r : node.requires()) {
            Optional<Node> parent = node(r);
            if (parent.isPresent()) {
                Rearm up = rearmOf(parent.get());
                if (parent.get().rearm().isPresent() || up != Rearm.TIME)
                    return up;
            }
        }
        return Rearm.TIME;
    }

    /** The pool this tree's points come from: one pool per tree, named as the tree. */
    public String pool() {
        return tree;
    }

    public Optional<Node> node(String id) {
        return nodes.stream().filter(n -> n.id().equals(id)).findFirst();
    }
}

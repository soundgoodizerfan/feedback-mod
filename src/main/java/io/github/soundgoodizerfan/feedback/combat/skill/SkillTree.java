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
 * One skill tree, from {@code data/<ns>/skill_tree/*.json}: {@code {"tree": id, "half": h, "order": n, "nodes": [{id, cost,
 * requires, effect, ...}]}}. A node's effect is a move unlock ({@code {"unlock": "riposte"}}), a {@link Modifier}
 * ({@code {"modifier": "wind_up"}}) or a small raise of one {@link Stat} ({@code {"stat": "health", "amount": 4}}), an attribute node.
 * Unlocks gate the player's own combat moves only, never a machine or a recipe (plan 0.1's guard).
 * The first {@link #SIDE_DEPTH} skills in the file are what a side pick may own ({@link Skills#refusal}); attribute nodes do not count, and a
 * modifier is the main tree's alone.
 */
public record SkillTree(String tree, Half half, int order, List<Node> nodes) {

    /** How many of a tree's skills, from the top of its file, may be owned without it being its half's main tree. */
    public static final int SIDE_DEPTH = 3;
    /** How many trees of one half may hold bought nodes at once. */
    public static final int TREES_PER_HALF = 2;

    /** Which side of a fighter a tree is: how they avoid dying, how they kill, or what anyone can do (a {@code FREE} tree is owned by everyone and never bought). */
    public enum Half implements StringRepresentable {
        DEFENCE, OFFENCE, FREE;

        static final Codec<Half> CODEC = StringRepresentable.fromEnum(Half::values);
        static final StreamCodec<ByteBuf, Half> STREAM = ByteBufCodecs.idMapper(i -> values()[i], Half::ordinal);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Effect(Optional<String> unlock, Optional<Modifier> modifier, Optional<Stat> stat, float amount) {
        static final Codec<Effect> CODEC = RecordCodecBuilder.<Effect>create(i -> i.group(
                Codec.STRING.optionalFieldOf("unlock").forGetter(Effect::unlock),
                Modifier.CODEC.optionalFieldOf("modifier").forGetter(Effect::modifier),
                Stat.CODEC.optionalFieldOf("stat").forGetter(Effect::stat),
                Codec.FLOAT.optionalFieldOf("amount", 0f).forGetter(Effect::amount)).apply(i, Effect::new))
                .validate(e -> (e.unlock.isPresent() ? 1 : 0) + (e.modifier.isPresent() ? 1 : 0) + (e.stat.isPresent() ? 1 : 0) == 1
                        ? DataResult.success(e)
                        : DataResult.error(() -> "effect needs exactly one of unlock, modifier or stat"));
        static final StreamCodec<ByteBuf, Effect> STREAM = StreamCodec.composite(
                ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), Effect::unlock,
                ByteBufCodecs.optional(Modifier.STREAM), Effect::modifier,
                ByteBufCodecs.optional(Stat.STREAM), Effect::stat,
                ByteBufCodecs.FLOAT, Effect::amount,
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
     * {@code rearm}: the rule that rearms this technique; a node without one inherits its requirement's (the
     * stem's), so variants share the stem's clock unless they name their own.
     * {@code needsFeature}: a physical feature ({@link Features}) the thing in hand must have for this skill to work. The skill
     * is still owned and slottable without it; it just does nothing in the wrong hands. Only a node may ask this, never a tree.
     * {@code needs}, {@code leaves}, {@code consumes}: the fight states a move declares: which it needs on its target (any one of them),
     * which it leaves and whether it ends the one it needed; read through {@code combat/cast/StateMoves}.
     * {@code movesYou}: the move carries the fighter (a charge, a leap); what Ironfoot refuses.
     */
    public record Node(String id, int cost, List<String> requires, Effect effect, Optional<Rearm> rearm, Optional<String> needsFeature,
            List<FightState> needs, List<FightState> leaves, boolean consumes, boolean movesYou) {
        static final Codec<Node> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Node::id),
                Codec.intRange(0, Integer.MAX_VALUE).fieldOf("cost").forGetter(Node::cost),
                Codec.STRING.listOf().optionalFieldOf("requires", List.of()).forGetter(Node::requires),
                Effect.CODEC.fieldOf("effect").forGetter(Node::effect),
                Rearm.CODEC.optionalFieldOf("rearm").forGetter(Node::rearm),
                Codec.STRING.optionalFieldOf("needs_feature").forGetter(Node::needsFeature),
                FightState.CODEC.listOf().optionalFieldOf("needs", List.of()).forGetter(Node::needs),
                FightState.CODEC.listOf().optionalFieldOf("leaves", List.of()).forGetter(Node::leaves),
                Codec.BOOL.optionalFieldOf("consumes", false).forGetter(Node::consumes),
                Codec.BOOL.optionalFieldOf("moves_you", false).forGetter(Node::movesYou)).apply(i, Node::new));
        // Ten fields: past StreamCodec.composite's six, so written out.
        static final StreamCodec<ByteBuf, Node> STREAM = StreamCodec.of(Node::write, Node::read);

        private static void write(ByteBuf buf, Node n) {
            ByteBufCodecs.STRING_UTF8.encode(buf, n.id);
            ByteBufCodecs.VAR_INT.encode(buf, n.cost);
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, n.requires);
            Effect.STREAM.encode(buf, n.effect);
            ByteBufCodecs.optional(Rearm.STREAM).encode(buf, n.rearm);
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).encode(buf, n.needsFeature);
            FightState.STREAM.apply(ByteBufCodecs.list()).encode(buf, n.needs);
            FightState.STREAM.apply(ByteBufCodecs.list()).encode(buf, n.leaves);
            ByteBufCodecs.BOOL.encode(buf, n.consumes);
            ByteBufCodecs.BOOL.encode(buf, n.movesYou);
        }

        private static Node read(ByteBuf buf) {
            return new Node(ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf), Effect.STREAM.decode(buf),
                    ByteBufCodecs.optional(Rearm.STREAM).decode(buf),
                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).decode(buf),
                    FightState.STREAM.apply(ByteBufCodecs.list()).decode(buf),
                    FightState.STREAM.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.BOOL.decode(buf));
        }
    }

    public static final Codec<SkillTree> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("tree").forGetter(SkillTree::tree),
            Half.CODEC.fieldOf("half").forGetter(SkillTree::half),
            Codec.INT.optionalFieldOf("order", 0).forGetter(SkillTree::order),
            Node.CODEC.listOf().fieldOf("nodes").forGetter(SkillTree::nodes)).apply(i, SkillTree::new));

    public static final StreamCodec<ByteBuf, SkillTree> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SkillTree::tree,
            Half.STREAM, SkillTree::half,
            ByteBufCodecs.VAR_INT, SkillTree::order,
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

    /** Whether {@code node} lies past what a side pick may own. */
    public boolean deep(String node) {
        int skills = 0;
        for (Node n : nodes) {
            if (n.id().equals(node))
                return n.effect().modifier().isPresent() || n.effect().unlock().isPresent() && skills >= SIDE_DEPTH;
            if (n.effect().unlock().isPresent())
                skills++;
        }
        return true;
    }

    public Optional<Node> node(String id) {
        return nodes.stream().filter(n -> n.id().equals(id)).findFirst();
    }
}

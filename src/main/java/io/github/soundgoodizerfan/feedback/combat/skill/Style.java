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
 * One fighting style, from {@code data/<ns>/style/*.json}: {@code {"style": id, "half": h, "order": n, "levels": [{stat, amount, skill?,
 * modifier?}]}}, a ladder of {@link #LEVELS} levels climbed in order. Every level raises one {@link Stat}; some also give a {@link Skill} or a
 * {@link Modifier}. Nothing in a style is bought by itself, only the next level, for one level earned by fighting ({@link SkillPools#free}).
 * Skills gate the player's own combat moves only, never a machine or a recipe (plan 0.1's guard).
 */
public record Style(String style, Half half, int order, List<Level> levels) {

    /** How many levels a style has. */
    public static final int LEVELS = 20;
    /** How far a style may be climbed without it being its half's main one. */
    public static final int SIDE_LEVEL = 6;
    /** How many styles of one half may be begun at once. */
    public static final int STYLES_PER_HALF = 2;

    /** Which side of a fighter a style is: how they avoid dying, or how they kill. */
    public enum Half implements StringRepresentable {
        DEFENCE, OFFENCE;

        static final Codec<Half> CODEC = StringRepresentable.fromEnum(Half::values);
        static final StreamCodec<ByteBuf, Half> STREAM = ByteBufCodecs.idMapper(i -> values()[i], Half::ordinal);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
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
     * What a level teaches: the move {@code id}.
     * {@code rearm}: the rule that rearms it once it has fired.
     * {@code needsFeature}: a physical feature ({@link Features}) the thing in hand must have for this skill to work. The skill
     * is still owned and slottable without it; it just does nothing in the wrong hands. Only a skill may ask this, never a style.
     * {@code needs}, {@code leaves}, {@code consumes}: the fight states a move declares: which it needs on its target (any one of them),
     * which it leaves and whether it ends the one it needed; read through {@code combat/cast/StateMoves}.
     * {@code movesYou}: the move carries the fighter (a charge, a leap); what Ironfoot refuses.
     * {@code opens}: the skills this one opens to whoever knows it and has the gear their {@code needsFeature} asks for. No level
     * teaches them: each is a skill of its own, owned with this one.
     */
    public record Skill(String id, Rearm rearm, Optional<String> needsFeature, List<FightState> needs, List<FightState> leaves,
            boolean consumes, boolean movesYou, List<Skill> opens) {
        static final Codec<Skill> CODEC = Codec.recursive("Skill", self -> RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Skill::id),
                Rearm.CODEC.fieldOf("rearm").forGetter(Skill::rearm),
                Codec.STRING.optionalFieldOf("needs_feature").forGetter(Skill::needsFeature),
                FightState.CODEC.listOf().optionalFieldOf("needs", List.of()).forGetter(Skill::needs),
                FightState.CODEC.listOf().optionalFieldOf("leaves", List.of()).forGetter(Skill::leaves),
                Codec.BOOL.optionalFieldOf("consumes", false).forGetter(Skill::consumes),
                Codec.BOOL.optionalFieldOf("moves_you", false).forGetter(Skill::movesYou),
                self.listOf().optionalFieldOf("opens", List.of()).forGetter(Skill::opens)).apply(i, Skill::new)));
        // Eight fields: past StreamCodec.composite's six, so written out.
        static final StreamCodec<ByteBuf, Skill> STREAM = StreamCodec.of(Skill::write, Skill::read);

        private static void write(ByteBuf buf, Skill s) {
            ByteBufCodecs.STRING_UTF8.encode(buf, s.id);
            Rearm.STREAM.encode(buf, s.rearm);
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).encode(buf, s.needsFeature);
            FightState.STREAM.apply(ByteBufCodecs.list()).encode(buf, s.needs);
            FightState.STREAM.apply(ByteBufCodecs.list()).encode(buf, s.leaves);
            ByteBufCodecs.BOOL.encode(buf, s.consumes);
            ByteBufCodecs.BOOL.encode(buf, s.movesYou);
            ByteBufCodecs.VAR_INT.encode(buf, s.opens.size());
            s.opens.forEach(o -> write(buf, o));
        }

        private static Skill read(ByteBuf buf) {
            return new Skill(ByteBufCodecs.STRING_UTF8.decode(buf), Rearm.STREAM.decode(buf),
                    ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).decode(buf),
                    FightState.STREAM.apply(ByteBufCodecs.list()).decode(buf),
                    FightState.STREAM.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.BOOL.decode(buf), readOpens(buf));
        }

        private static List<Skill> readOpens(ByteBuf buf) {
            int n = ByteBufCodecs.VAR_INT.decode(buf);
            List<Skill> opens = new java.util.ArrayList<>(n);
            for (int i = 0; i < n; i++)
                opens.add(read(buf));
            return List.copyOf(opens);
        }
    }

    /** One level: the raise of one attribute every level gives, and what else comes with it. */
    public record Level(Stat stat, float amount, Optional<Skill> skill, Optional<Modifier> modifier) {
        static final Codec<Level> CODEC = RecordCodecBuilder.create(i -> i.group(
                Stat.CODEC.fieldOf("stat").forGetter(Level::stat),
                Codec.FLOAT.fieldOf("amount").forGetter(Level::amount),
                Skill.CODEC.optionalFieldOf("skill").forGetter(Level::skill),
                Modifier.CODEC.optionalFieldOf("modifier").forGetter(Level::modifier)).apply(i, Level::new));
        static final StreamCodec<ByteBuf, Level> STREAM = StreamCodec.composite(
                Stat.STREAM, Level::stat,
                ByteBufCodecs.FLOAT, Level::amount,
                ByteBufCodecs.optional(Skill.STREAM), Level::skill,
                ByteBufCodecs.optional(Modifier.STREAM), Level::modifier,
                Level::new);
    }

    public static final Codec<Style> CODEC = RecordCodecBuilder.<Style>create(i -> i.group(
            Codec.STRING.fieldOf("style").forGetter(Style::style),
            Half.CODEC.fieldOf("half").forGetter(Style::half),
            Codec.INT.optionalFieldOf("order", 0).forGetter(Style::order),
            Level.CODEC.listOf().fieldOf("levels").forGetter(Style::levels)).apply(i, Style::new))
            .validate(s -> s.levels.size() == LEVELS ? DataResult.success(s)
                    : DataResult.error(() -> "style " + s.style + " has " + s.levels.size() + " levels, not " + LEVELS));

    public static final StreamCodec<ByteBuf, Style> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Style::style,
            Half.STREAM, Style::half,
            ByteBufCodecs.VAR_INT, Style::order,
            Level.STREAM.apply(ByteBufCodecs.list()), Style::levels,
            Style::new);

    /** What level {@code n} (from 1) gives. */
    public Level level(int n) {
        return levels.get(n - 1);
    }
}

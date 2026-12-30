// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;


import io.github.soundgoodizerfan.feedback.Feedback;


/**
 * Loads every {@link Style} from {@code data/<ns>/style/*.json}. The loaded list is also what
 * the client holds after the table sync (the client needs it to predict a roll and to draw
 * the screen); on a single-player world both sides share this JVM and the same data.
 */
public class Styles extends io.github.soundgoodizerfan.feedback.core.DataTable<Style> {


    private static final Styles INSTANCE = new Styles();


    /**
     * Where a move is taught: the style, the level (from 1) and the skill, found by the move's id. {@code from} is the id of the skill
     * that opens this one ({@link Style.Skill#opens}), empty for a skill the level itself teaches; an opened skill has its parent's
     * style and level.
     */
    public record Unlocker(Style style, int level, Style.Skill skill, Optional<String> from) {
    }

    /** One level's raise of a stat. */
    public record Raise(Style style, int level, float amount) {
    }

    private Map<String, List<Unlocker>> byMove = Map.of();
    private Map<Stat, List<Raise>> byStat = Map.of();
    private List<Unlocker> opened = List.of();

    private Styles() {
        super("style", Style.CODEC, Style.CODEC, "styles");
    }

    public static Styles get() {
        return INSTANCE;
    }

    @Override
    protected boolean mirrored() {
        return true;
    }

    @Override
    protected java.util.Comparator<Style> order() {
        return Comparator.comparing(Style::half).thenComparingInt(Style::order).thenComparing(Style::style);
    }

    @Override
    protected void loaded(List<Style> rows) {
        index(rows);
        checkKeys();
    }

    private void index(List<Style> styles) {
        Map<String, List<Unlocker>> moves = new java.util.HashMap<>();
        Map<Stat, List<Raise>> stats = new java.util.EnumMap<>(Stat.class);
        List<Unlocker> opens = new ArrayList<>();
        for (Style s : styles)
            for (int n = 1; n <= s.levels().size(); n++) {
                Style.Level l = s.level(n);
                int level = n;
                l.skill().ifPresent(k -> teach(moves, opens, new Unlocker(s, level, k, Optional.empty())));
                stats.computeIfAbsent(l.stat(), x -> new ArrayList<>()).add(new Raise(s, level, l.amount()));
            }
        byMove = Map.copyOf(moves);
        byStat = Map.copyOf(stats);
        opened = List.copyOf(opens);
    }

    /** Files {@code u} under its move, and under theirs every skill it opens. */
    private static void teach(Map<String, List<Unlocker>> moves, List<Unlocker> opens, Unlocker u) {
        moves.computeIfAbsent(u.skill().id(), x -> new ArrayList<>()).add(u);
        if (u.from().isPresent())
            opens.add(u);
        for (Style.Skill k : u.skill().opens())
            teach(moves, opens, new Unlocker(u.style(), u.level(), k, Optional.of(u.skill().id())));
    }

    /** Logs every {@link SkillKey} that no level teaches (and no gear-only list names): a renamed skill would otherwise fail silently. */
    private void checkKeys() {
        for (java.lang.reflect.Field field : SkillKey.class.getFields()) {
            if (field.getType() != String.class)
                continue;
            try {
                String id = (String) field.get(null);
                if (!byMove.containsKey(id) && !SkillKey.GEAR_ONLY.contains(id))
                    Feedback.LOGGER.error("SkillKey.{} = \"{}\" is taught by no style", field.getName(), id);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** The levels that teach {@code move}, cached: asked on every move check. */
    public List<Unlocker> unlockers(String move) {
        return byMove.getOrDefault(move, List.of());
    }

    /** Every skill another one opens, a parent before what it opens. */
    public List<Unlocker> opened() {
        return opened;
    }

    /** The levels that raise {@code stat}, cached likewise. */
    public List<Raise> raising(Stat stat) {
        return byStat.getOrDefault(stat, List.of());
    }

    public List<Style> styles() {
        return entries();
    }

    public Optional<Style> find(String style) {
        return entries().stream().filter(t -> t.style().equals(style)).findFirst();
    }
}

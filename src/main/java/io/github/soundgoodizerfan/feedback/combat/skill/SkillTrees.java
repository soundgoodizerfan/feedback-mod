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
 * Loads every {@link SkillTree} from {@code data/<ns>/skill_tree/*.json}. The loaded list is also what
 * the client holds after the table sync (the client needs it to predict a roll and to draw
 * the screen); on a single-player world both sides share this JVM and the same data.
 */
public class SkillTrees extends io.github.soundgoodizerfan.feedback.core.DataTable<SkillTree> {


    private static final SkillTrees INSTANCE = new SkillTrees();


    /** What a node that unlocks a move is: the tree it sits in and the node, found by the move's id. */
    public record Unlocker(SkillTree tree, SkillTree.Node node) {
    }

    private Map<String, List<Unlocker>> byUnlock = Map.of();
    private Map<Stat, List<Unlocker>> byStat = Map.of();

    private SkillTrees() {
        super("skill_tree", SkillTree.CODEC, SkillTree.CODEC, "skill trees");
    }

    public static SkillTrees get() {
        return INSTANCE;
    }

    @Override
    protected boolean mirrored() {
        return true;
    }

    @Override
    protected java.util.Comparator<SkillTree> order() {
        return Comparator.comparing(SkillTree::half).thenComparingInt(SkillTree::order).thenComparing(SkillTree::tree);
    }

    @Override
    protected void loaded(List<SkillTree> rows) {
        index(rows);
        checkKeys();
    }

    private void index(List<SkillTree> trees) {
        Map<String, List<Unlocker>> map = new java.util.HashMap<>();
        Map<Stat, List<Unlocker>> stats = new java.util.EnumMap<>(Stat.class);
        for (SkillTree t : trees)
            for (SkillTree.Node n : t.nodes()) {
                n.effect().unlock().ifPresent(move -> map.computeIfAbsent(move, k -> new ArrayList<>()).add(new Unlocker(t, n)));
                n.effect().stat().ifPresent(stat -> stats.computeIfAbsent(stat, k -> new ArrayList<>()).add(new Unlocker(t, n)));
            }
        byUnlock = Map.copyOf(map);
        byStat = Map.copyOf(stats);
    }

    /** Logs every {@link SkillKey} that no node unlocks (and no gear-only list names): a renamed skill would otherwise fail silently. */
    private void checkKeys() {
        for (java.lang.reflect.Field field : SkillKey.class.getFields()) {
            if (field.getType() != String.class)
                continue;
            try {
                String id = (String) field.get(null);
                if (!byUnlock.containsKey(id) && !SkillKey.GEAR_ONLY.contains(id))
                    Feedback.LOGGER.error("SkillKey.{} = \"{}\" is unlocked by no skill tree node", field.getName(), id);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** The nodes that unlock {@code move}, cached: asked on every move check. */
    public List<Unlocker> unlockers(String move) {
        return byUnlock.getOrDefault(move, List.of());
    }

    /** The attribute nodes that raise {@code stat}, cached likewise. */
    public List<Unlocker> raising(Stat stat) {
        return byStat.getOrDefault(stat, List.of());
    }

    public List<SkillTree> trees() {
        return entries();
    }

    public Optional<SkillTree> find(String tree) {
        return entries().stream().filter(t -> t.tree().equals(tree)).findFirst();
    }
}

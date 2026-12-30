// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashSet;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.combat.skill.Modifier;
import io.github.soundgoodizerfan.feedback.combat.skill.Modifiers;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** The kinds of disorder a skill leaves a target in; each pays once per target, less as it repeats. */
public final class Disorder {

    public enum Kind { BURNING, BLINDED }

    private Disorder() {
    }

    /** How long what {@code p}'s cast leaves on a body lasts, for something of {@code ticks}. */
    static int lasts(ServerPlayer p, int ticks) {
        return Math.round(ticks * (1 + Stats.of(p, Stat.AFFLICTION_TIME)) * (Modifiers.equipped(p, Modifier.HANDS_OFF) ? AfflictTuning.HANDS_TIME : 1f));
    }

    /** The bodies already paid for in game tick {@link #paidAt}, as caster and body: one that a cast both staggers and blinds pays once. */
    private static final Set<Long> PAID = new HashSet<>();
    private static long paidAt;
    /** While an act runs, what its bodies give back: paid once the cast's own cost is spent, or a full bar would swallow it. NaN outside an act. */
    private static float owed = Float.NaN;

    /** {@code p}'s cast has staggered or disordered {@code target}: what that gives back. */
    static void afflicted(ServerPlayer p, LivingEntity target) {
        Affliction.caught(p, target);
        float back = Stats.of(p, Stat.AFFLICTION_STAMINA);
        if (back <= 0f)
            return;
        long now = p.level().getGameTime();
        if (now != paidAt)
            PAID.clear();
        paidAt = now;
        if (!PAID.add((long) p.getId() << 32 | target.getId()))
            return;
        if (Float.isNaN(owed))
            Stamina.gain(p, back); // a beat after the act: the cost is long spent
        else
            owed += back;
    }

    /** An act begins. @return what the act it interrupts was owed, for {@link #settle}. */
    static float open() {
        float before = owed;
        owed = 0f;
        return before;
    }

    /** The act that {@link #open} began has ended. @return what its bodies give back. */
    static float settle(float before) {
        float back = owed;
        owed = before;
        return back;
    }

    /** {@code p} left {@code target} in a {@code kind} of disorder. */
    public static void note(ServerPlayer p, LivingEntity target, Kind kind) {
        afflicted(p, target);
        SkillEarning.disorder(p, target, kind.name());
    }
}

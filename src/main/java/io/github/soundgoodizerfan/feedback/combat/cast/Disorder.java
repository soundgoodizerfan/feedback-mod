// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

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
        return Math.round(ticks * (1 + Stats.of(p, Stat.AFFLICTION_TIME)));
    }

    /** {@code p}'s cast has staggered or disordered a body: what that gives back. */
    static void afflicted(ServerPlayer p) {
        float back = Stats.of(p, Stat.AFFLICTION_STAMINA);
        if (back > 0f)
            Stamina.gain(p, back);
    }

    /** {@code p} left {@code target} in a {@code kind} of disorder. */
    public static void note(ServerPlayer p, LivingEntity target, Kind kind) {
        afflicted(p);
        SkillEarning.disorder(p, target, kind.name());
    }
}

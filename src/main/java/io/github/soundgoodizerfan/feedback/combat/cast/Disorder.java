// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** The kinds of disorder a skill leaves a target in; each pays once per target, less as it repeats. */
public final class Disorder {

    public enum Kind { BURNING, BLINDED }

    private Disorder() {
    }

    /** {@code p} left {@code target} in a {@code kind} of disorder. */
    public static void note(ServerPlayer p, LivingEntity target, Kind kind) {
        SkillEarning.disorder(p, target, kind.name());
    }
}

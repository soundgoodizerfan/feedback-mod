// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.cast.Casts.Cast;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The opened casts for the fighter's own side. {@link Casts#ALL} takes them in. */
final class TeamCasts {

    private TeamCasts() {
    }

    static final List<Cast> ALL = List.of(
            new Cast(SkillKey.SPRINGBOARD, 15, Springboard::act, Springboard.HOLD),
            new Cast(SkillKey.TOW, 15, Tow::act),
            new Cast(SkillKey.JUMP_LEAD, 5, JumpLead::act, JumpLead.HOLD),
            new Cast(SkillKey.RESUPPLY, 15, Resupply::act),
            new Cast(SkillKey.LONG_BALL, 30, LongBall::act),
            new Cast(SkillKey.CLOUD_NINE, 25, CloudNine::act),
            new Cast(SkillKey.MUSTER, 25, Muster::act));

    /** The casts a second press finishes, free and with no rearm, and whether that is what a press would do now. */
    static final Map<String, Predicate<ServerPlayer>> FINISH = Map.of();
}

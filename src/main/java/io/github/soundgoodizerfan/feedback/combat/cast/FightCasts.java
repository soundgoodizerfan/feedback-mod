// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.cast.Casts.Cast;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The opened casts of gun mounts, blades, springs, masks and thrusters, and the last of those that need no suit. {@link Casts#ALL} takes them in. */
final class FightCasts {

    private FightCasts() {
    }

    static final List<Cast> ALL = List.of(
            new Cast(SkillKey.RETURN_SALVO, 20, ReturnSalvo::act),
            new Cast(SkillKey.BROADSIDE, 25, Broadside::act),
            new Cast(SkillKey.SPLIT_FIRE, 25, SplitFire::act),
            new Cast(SkillKey.SCISSOR, 20, Scissor::act),
            new Cast(SkillKey.MINCER, 30, Mincer::act),
            new Cast(SkillKey.REAPER, 25, Reaper::act),
            new Cast(SkillKey.POGO, 20, Pogo::act, Pogo.HOLD),
            new Cast(SkillKey.SPRING_HEEL, 15, SpringHeel::act),
            new Cast(SkillKey.WARM_BODY, 20, WarmBody::act),
            new Cast(SkillKey.DOGFIGHT, 20, Dogfight::act),
            new Cast(SkillKey.METEOR, 25, Meteor::act),
            new Cast(SkillKey.BACKBLAST, 20, Backblast::act),
            new Cast(SkillKey.RODEO, 20, Rodeo::act, Rodeo.HOLD),
            new Cast(SkillKey.EVERYTHING_MUST_GO, 30, EverythingMustGo::act),
            new Cast(SkillKey.TOLL, 25, Toll::act));

    /** The casts a second press finishes, free and with no rearm, and whether that is what a press would do now. */
    static final Map<String, Predicate<ServerPlayer>> FINISH = Map.of();
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.cast.Casts.Cast;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The opened casts that set somebody up, or are seen across the field. {@link Casts#ALL} takes them in. */
final class ShowCasts {

    private ShowCasts() {
    }

    static final List<Cast> ALL = List.of(
            new Cast(SkillKey.SKEWER, 25, Skewer::act),
            new Cast(SkillKey.HARPOON, 20, Harpoon::act),
            new Cast(SkillKey.FUNGO, 20, Fungo::act),
            new Cast(SkillKey.POWDER_KEG, 25, PowderKeg::act));

    /** The casts a second press finishes, free and with no rearm, and whether that is what a press would do now. */
    static final Map<String, Predicate<ServerPlayer>> FINISH = Map.of(SkillKey.HARPOON, Harpoon::waiting);
}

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
            new Cast(SkillKey.POWDER_KEG, 25, PowderKeg::act),
            new Cast(SkillKey.CHAIN_REACTION, 30, ChainReaction::act),
            new Cast(SkillKey.SPILL, 20, Spill::act),
            new Cast(SkillKey.FAN, 15, Fan::act),
            new Cast(SkillKey.TRIPLINE, 20, Tripline::act),
            new Cast(SkillKey.GRAVE, 25, Grave::act),
            new Cast(SkillKey.OVERDRIVE, 30, Overdrive::act),
            new Cast(SkillKey.EMPLACEMENT, 20, Emplacement::act),
            new Cast(SkillKey.LIGHTNING_ROD, 20, LightningRod::act, LightningRod.HOLD),
            new Cast(SkillKey.BANK_SHOT, 25, BankShot::act),
            new Cast(SkillKey.THROUGH_THE_FLOOR, 35, ThroughTheFloor::act),
            new Cast(SkillKey.LISTEN, 5, Listen::act, Listen.HOLD),
            new Cast(SkillKey.SPOTLIGHT, 10, Spotlight::act, Spotlight.HOLD),
            new Cast(SkillKey.CROSSFIRE, 25, Crossfire::act));

    /** The casts a second press finishes, free and with no rearm, and whether that is what a press would do now. */
    static final Map<String, Predicate<ServerPlayer>> FINISH = Map.of(SkillKey.HARPOON, Harpoon::waiting, SkillKey.OVERDRIVE, Overdrive::running,
            SkillKey.EMPLACEMENT, Emplacement::standing);
}

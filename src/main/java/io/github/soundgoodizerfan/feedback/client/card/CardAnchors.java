// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;

import net.minecraft.network.chat.Component;

/** The vanilla things a figure is read against on a {@link CardScale}, and the hover each unit gives; one place so the cards agree. */
public final class CardAnchors {

    private CardAnchors() {
    }

    /** Heat: a campfire and lava, the two fires every player has stood beside. */
    public static List<CardScale.Mark> heat() {
        return List.of(
                new CardScale.Mark(FTuning.FIRE_TU_CAMPFIRE.value(), Component.translatable("feedback.jei.anchor.campfire", Math.round(FTuning.FIRE_TU_CAMPFIRE.value()))),
                new CardScale.Mark(ThermalTuning.FIRE_TU_LAVA.value(), Component.translatable("feedback.jei.anchor.lava", Math.round(ThermalTuning.FIRE_TU_LAVA.value()))));
    }

    /** What {@code Tu} measures, with an anchor. */
    public static List<Component> unitTu() {
        return List.of(Component.translatable("feedback.jei.unit.tu", Math.round(FTuning.FIRE_TU_CAMPFIRE.value()), Math.round(ThermalTuning.FIRE_TU_LAVA.value())));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import io.github.soundgoodizerfan.feedback.core.unit.Mb;

/** Figures for other mods' heating implements on Feedback's thermal model. */
public final class ForeignHeatTuning {

    private ForeignHeatTuning() {
    }

    /** Placeholder (invented). Air a Thaumaturge Arcane Bellows puts into a fire it faces, each of its two-tick beats. */
    public static final Mb ARCANE_BELLOWS_AIR = new Mb(1f);

    /** Placeholder (invented). Air one whole squeeze of a Botania Manatide Bellows puts into a fire it faces. */
    public static final Mb MANATIDE_BELLOWS_AIR = new Mb(10f);
}

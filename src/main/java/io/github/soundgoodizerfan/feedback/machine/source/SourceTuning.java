// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.source;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;

/** Figures of the Ars Nouveau interop blocks (Source Hearth). Proposals, tuned in play. */
public final class SourceTuning {

    private SourceTuning() {
    }

    /**
     * How hot a Source flame burns: clean and steady, hotter than charcoal in open air and under lava (1200 Tu), so a hearth cooks and melts
     * the soft metals and never reaches steel.
     */
    public static final Tu HEARTH_TU = new Tu(1000f);

    /** Source taken from the store beside it for one burn. */
    public static final int HEARTH_SOURCE_PER_BURN = 20;

    /** Ticks one draw of {@link #HEARTH_SOURCE_PER_BURN} keeps the flame lit (a Source a 5 t (0.25 s)). */
    public static final int HEARTH_BURN_TICKS = 100;

    /** The flame is only fed while the thing it faces is this far under its own temperature, so a vessel at heat costs no Source. */
    public static final float HEARTH_MARGIN_TU = 5f;
}

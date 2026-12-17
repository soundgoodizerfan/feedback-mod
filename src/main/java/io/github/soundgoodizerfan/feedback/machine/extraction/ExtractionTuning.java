// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.extraction;

/** Tuning for the extraction column. Every figure is invented. */
public final class ExtractionTuning {

    private ExtractionTuning() {
    }

    /** The acid the feed holds (mB), what a rod takes (the vessel row's figure), and the ticks a rod takes to dissolve. */
    public static final int ACID_TANK_MB = 4000, ACID_MB_PER_ROD = 500, EXTRACTION_TICKS = 400;

    /** The plutonium nuggets a rod holds: stages recover {@code 1 - 0.5^stages} of them (one stage is the vessel row's three). */
    public static final int NUGGETS_PER_ROD = 6;
}

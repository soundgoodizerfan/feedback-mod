// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

/** Figures of the Goety interop blocks. All STAND-INS, authored at the same poor rate on purpose: souls are Goety's currency, not a fuel. */
public final class GoetyTuning {

    private GoetyTuning() {
    }

    /** The flame temperature of a Soul Coil, in Tu: a bright fire, short of a blast furnace. */
    public static final float SOUL_COIL_TU = 850f;
    /** Souls drawn from the Cursed Cage below every {@link #SOUL_COIL_BEAT} ticks while the coil heats. */
    public static final int SOUL_COIL_DRAW = 4;
    public static final int SOUL_COIL_BEAT = 20;
    /** Ticks the coil stays lit after a draw: a little over the beat, so a drawn beat is unbroken heat. */
    public static final int SOUL_COIL_LIT_TICKS = 24;
    /** What a Soul Gauge reads as a full cage when the cage has no ceiling of its own (a linked Arca). */
    public static final int GAUGE_FULL_SOULS = 1000;
}

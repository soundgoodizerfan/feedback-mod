// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;

/** Figures of Feedback's work on Ars Nouveau's spells; Amplify and Dampen count as the cast's net amplification. All invented. */
final class ArsTuning {

    /** Speed Magnetize gives a thing as diamagnetic as bismuth. */
    static final float DIAMAGNET_PUSH = 0.35f;
    /** Work a heat Smelt delivers, shared among its targets; each net Amplify adds as much again, each Dampen divides it. */
    static final float HEAT_WORK = 3000f;
    /** The spell flame's temperature with no augment, and what each Amplify adds, up to the cap. Nothing is heated past its flame. */
    static final Tu HEAT_FLAME_TU = new Tu(800f);
    static final Tu HEAT_FLAME_PER_AMP_TU = new Tu(300f);
    static final Tu HEAT_FLAME_MAX_TU = new Tu(2300f);
    /** How far under the room one level of an inverted heat Smelt can take a body. */
    static final Tu CHILL_TU = new Tu(100f);
    /** A loose stack's thermal mass, Work per Tu: a base for the first piece and a share for each more. */
    static final float LOOSE_MASS = 2f;
    static final float LOOSE_MASS_PER_ITEM = 0.125f;
    /** The flame that lights flammable blocks. */
    static final Tu IGNITION_TU = new Tu(500f);

    /** Lava, as a heat a siphon can draw on. */
    static final Tu LAVA_TU = new Tu(1200f);
    /** A body left over this by a siphon catches; under it, one that lost heat freezes. */
    static final Tu BURNS_TU = new Tu(60f);

    private ArsTuning() {
    }

    /** Invented. The most torque (Su) a rotation-kick spell can put on a run in the one tick it acts, before amplification: a heavy run is nudged, a light one is thrown. */
    public static final float TORQUE_KICK_BOUND_SU = 500f;

    /** {@code base} scaled by a cast's net amplification: each Amplify adds it again, each Dampen divides it. */
    static float scaled(double amp, float base) {
        return amp >= 0 ? base * (float) (1 + amp) : base / (float) (1 - amp);
    }
}

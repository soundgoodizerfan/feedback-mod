// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

/** Figures of Feedback's work on Ars Nouveau's spells; Amplify and Dampen count as the cast's net amplification. All invented. */
final class ArsTuning {

    /** Work a heat Smelt delivers, shared among its targets; each net Amplify adds as much again, each Dampen divides it. */
    static final float HEAT_WORK = 3000f;
    /** The spell flame's temperature with no augment, and what each Amplify adds, up to the cap. Nothing is heated past its flame. */
    static final float HEAT_FLAME_TU = 800f;
    static final float HEAT_FLAME_PER_AMP_TU = 300f;
    static final float HEAT_FLAME_MAX_TU = 2300f;
    /** How far under the room one level of an inverted heat Smelt can take a body. */
    static final float CHILL_TU = 100f;
    /** A loose stack's thermal mass, Work per Tu: a base for the first piece and a share for each more. */
    static final float LOOSE_MASS = 2f;
    static final float LOOSE_MASS_PER_ITEM = 0.125f;
    /** The flame that lights flammable blocks. */
    static final float IGNITION_TU = 500f;

    private ArsTuning() {
    }

    /** {@code base} scaled by a cast's net amplification: each Amplify adds it again, each Dampen divides it. */
    static float scaled(double amp, float base) {
        return amp >= 0 ? base * (float) (1 + amp) : base / (float) (1 - amp);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

/** Figures for other mods' heating implements on Feedback's thermal model. */
public final class ForeignHeatTuning {

    private ForeignHeatTuning() {
    }

    /** Placeholder (invented). Air a Thaumaturge Arcane Bellows puts into a fire it faces, each of its two-tick beats. */
    public static final Mb ARCANE_BELLOWS_AIR = new Mb(1f);

    /** Placeholder (invented). Air one whole squeeze of a Botania Manatide Bellows puts into a fire it faces. */
    public static final Mb MANATIDE_BELLOWS_AIR = new Mb(10f);

    /** Placeholder (invented). The heat a Goety Burrowing spell with burning puts on what it digs. */
    public static final Tu BURROW_TU = new Tu(900f);

    /** Placeholder (invented). The heat the Botania Rod of the Molten Core puts on the block it points at. */
    public static final Tu MOLTEN_CORE_TU = new Tu(1100f);

    /** Placeholder (invented). The heat Malum's Rite of Smelting puts on a block. */
    public static final Tu SMELTING_RITE_TU = new Tu(1000f);
}

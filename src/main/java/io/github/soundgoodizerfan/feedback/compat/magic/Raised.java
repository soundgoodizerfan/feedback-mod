// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import net.minecraft.world.entity.LivingEntity;

/** A body a nuclear spell raised, whichever mod's: radiation feeds it, and its raiser's spells never hurt it. */
public interface Raised {

    boolean raisedBy(LivingEntity caster);

    /** Takes a dose in, Ru x s. */
    void soak(float dose);
}

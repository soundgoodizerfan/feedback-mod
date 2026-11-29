// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.thaumaturge;

import net.minecraft.world.item.Item;

/**
 * The seam between the mixin on Thaumaturge's index build and the code that names Thaumaturge's types: plain objects here, so
 * the mixin compiles without the API jar.
 */
public final class AspectAdjust {

    public interface Adjuster {
        /** The aspect list {@code item} should have, given what the index made of it and the index being built. */
        Object adjust(Item item, Object current, Object index);
    }

    public static volatile Adjuster adjuster;

    private AspectAdjust() {
    }
}

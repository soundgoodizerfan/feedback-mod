// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import net.neoforged.bus.api.IEventBus;

/**
 * Everything of Feedback's that names a Goety type at compile time, loaded only through {@link #init} (called by reflection from
 * {@code Feedback} when {@code goety} is loaded; compile-only against a local copy of the Goety jar in {@code libs/}). The rest of
 * {@code compat/goety} needs no jar.
 */
public final class GoetyApi {

    private GoetyApi() {
    }

    public static void init(IEventBus modBus) {
        GoetyEntities.register(modBus);
        GoetyFoci.register(modBus);
        GoetySpellGun.init();
    }
}

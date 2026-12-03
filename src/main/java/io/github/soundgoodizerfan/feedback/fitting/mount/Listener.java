// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.mount;

import net.minecraft.core.Holder;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/** A mounted instrument that is told of things as they happen, instead of looking: it costs nothing while nothing happens. */
public interface Listener {

    /** A game event (a step, a block broken) at {@code from}. */
    default void heard(Mount mount, Holder<GameEvent> event, GameEvent.Context context, Vec3 from) {
    }

    /** A soul was freed at {@code at}: a death a soul weapon marked. */
    default void soulFreed(Mount mount, Vec3 at) {
    }
}

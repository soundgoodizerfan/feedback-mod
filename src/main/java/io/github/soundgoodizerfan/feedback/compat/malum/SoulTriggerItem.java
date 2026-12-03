// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.malum;

import io.github.soundgoodizerfan.feedback.fitting.mount.Listener;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.world.phys.Vec3;


/**
 * The Soul Trigger: gives a controller a pulse on channel 0 when a soul shatters within its reach (Malum present; nothing without).
 * Senses only.
 */
public class SoulTriggerItem extends MountedInstrumentItem implements Listener {

    public SoulTriggerItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return false;
    }

    @Override
    public float resolution(Quantity quantity) {
        return 1f;
    }

    @Override
    public boolean channelled() {
        return true;
    }

    @Override
    public boolean worldReader() {
        return true;
    }

    private static final int REACH_BLOCKS = 16;
    private static final int PULSE_TICKS = 10;

    @Override
    public float channel(Mount mount, int channel) {
        Long until = mount.memory(Long.class);
        return channel == 0 && until != null && mount.level().getGameTime() < until ? 1f : 0f;
    }

    @Override
    public void soulFreed(Mount mount, Vec3 at) {
        if (Vec3.atCenterOf(mount.ahead()).distanceToSqr(at) <= REACH_BLOCKS * REACH_BLOCKS)
            mount.remember(mount.level().getGameTime() + PULSE_TICKS);
    }
}

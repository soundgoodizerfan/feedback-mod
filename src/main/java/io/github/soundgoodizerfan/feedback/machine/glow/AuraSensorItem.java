// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.glow;

import io.github.soundgoodizerfan.feedback.compat.thaumaturge.ThaumaturgeFlux;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

/**
 * The Aura Sensor: a pickup coil reporting the aura of the chunk it is in (Thaumaturge present; none without). Channel 0 is the vis
 * share, channel 1 the flux saturation, channels 2 to 15 switch on as flux passes each fourteenth of saturation.
 */
public class AuraSensorItem extends MountedInstrumentItem {

    public AuraSensorItem(Properties properties) {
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
    public boolean worldReader() {
        return true;
    }

    @Override
    public boolean channelled() {
        return true;
    }

    @Override
    public float channel(Mount mount, int channel) {
        if (channel <= 0)
            return Math.min(1f, ThaumaturgeFlux.visShare(mount.level(), mount.ahead()));
        float flux = Math.min(1f, ThaumaturgeFlux.saturation(mount.level(), mount.ahead()));
        return channel == 1 ? flux : (flux * 14f >= channel - 1 ? 1f : 0f);
    }
}

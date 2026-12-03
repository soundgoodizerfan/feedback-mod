// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.glow;

import io.github.soundgoodizerfan.feedback.compat.occultism.OccultismStorage;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;


/**
 * The Matrix Tally: an attuned gem that listens to a storage actuator and reports how full its matrix is (Occultism present; none
 * without). Channel 0 is the share of item types used, channel 1 of item capacity, channels 2 to 15 switch on along the types.
 */
public class MatrixTallyItem extends MountedInstrumentItem {

    public MatrixTallyItem(Properties properties) {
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
    public float channel(Mount mount, int channel) {
        if (channel <= 0)
            return OccultismStorage.typeShare(mount.level(), mount.subject());
        if (channel == 1)
            return OccultismStorage.countShare(mount.level(), mount.subject());
        return OccultismStorage.typeShare(mount.level(), mount.subject()) * 14f >= channel - 1 ? 1f : 0f;
    }
}

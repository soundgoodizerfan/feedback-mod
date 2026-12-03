// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.ward;

import io.github.soundgoodizerfan.feedback.compat.irons.IronsCompat;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.world.entity.player.Player;


/**
 * The Ward Gauge: reads the mana pool of the nearest caster (Iron's Spells present; nothing without). Channel 0 is the fill in
 * tenths, channel 1 whether anyone is there.
 */
public class WardGaugeItem extends MountedInstrumentItem {

    public WardGaugeItem(Properties properties) {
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

    private static final double REACH = 6;
    private static final int STEPS = 10;

    @Override
    public float channel(Mount mount, int channel) {
        var at = mount.ahead();
        Player near = mount.level().getNearestPlayer(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, REACH, false);
        if (near == null)
            return 0f;
        return channel <= 0 ? Math.round(IronsCompat.fill(near) * STEPS) / (float) STEPS : channel == 1 ? 1f : 0f;
    }
}

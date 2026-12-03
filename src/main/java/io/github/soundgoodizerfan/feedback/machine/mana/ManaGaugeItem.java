// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.mana;

import io.github.soundgoodizerfan.feedback.compat.botania.BotaniaMana;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.world.level.block.entity.BlockEntity;


/**
 * The Mana Gauge: reads how full the mana pool it is on or against is (Botania present; nothing without). Channel 0 is the share,
 * channel 1 whether it is full, channels 2 to 15 switch on as the share passes each fourteenth.
 */
public class ManaGaugeItem extends MountedInstrumentItem {

    public ManaGaugeItem(Properties properties) {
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
        BlockEntity pool = pool(mount);
        if (pool == null)
            return 0f;
        float fill = BotaniaMana.fill(pool);
        if (channel <= 0)
            return fill;
        if (channel == 1)
            return fill >= 0.999f ? 1f : 0f;
        return fill * 14f >= channel - 1 ? 1f : 0f;
    }

    @Override
    protected boolean claims(Mount mount) {
        return BotaniaMana.isPool(mount.level().getBlockEntity(mount.subject()));
    }

    private static BlockEntity pool(Mount mount) {
        BlockEntity own = mount.level().getBlockEntity(mount.subject());
        return BotaniaMana.isPool(own) ? own : BotaniaMana.adjacentPool(mount.level(), mount.subject());
    }
}

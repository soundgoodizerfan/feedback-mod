// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;


/**
 * The Soul Gauge: reads how full the Goety Cursed Cage it is on or against is (Goety present; nothing without). Channel 0 is the
 * share, channel 1 whether it holds any, channels 2 to 15 switch on as the share passes each fourteenth.
 */
public class SoulGaugeItem extends MountedInstrumentItem {

    public SoulGaugeItem(Properties properties) {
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
        float share = share(mount);
        if (channel <= 0)
            return share;
        if (channel == 1)
            return share > 0f ? 1f : 0f;
        return share * 14f >= channel - 1 ? 1f : 0f;
    }

    @Override
    protected boolean claims(Mount mount) {
        return GoetyLink.isCage(mount.level().getBlockEntity(mount.subject()));
    }

    private static float share(Mount mount) {
        BlockEntity cage = mount.level().getBlockEntity(mount.subject());
        for (Direction d : Direction.values()) {
            if (GoetyLink.isCage(cage))
                break;
            cage = mount.level().getBlockEntity(mount.subject().relative(d));
        }
        if (!GoetyLink.isCage(cage))
            return 0f;
        int souls = GoetyLink.cageSouls(cage);
        int ceiling = GoetyLink.cageMax(cage);
        return Math.min(1f, souls / (float) (ceiling > 0 ? ceiling : GoetyTuning.GAUGE_FULL_SOULS));
    }
}

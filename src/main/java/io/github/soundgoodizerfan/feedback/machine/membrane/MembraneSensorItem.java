// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.membrane;

import io.github.soundgoodizerfan.feedback.core.hazard.FumeCloud;
import io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.phys.Vec3;


/**
 * The Membrane Sensor: a phantom membrane film reading how sleepless the players near it are, for a controller. Channel 0 is that
 * share, 1 whether anyone is near, 2 the strength of the worst gas in reach and 3 whether that gas is heavy.
 */
public class MembraneSensorItem extends MountedInstrumentItem {

    public MembraneSensorItem(Properties properties) {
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

    @Override
    public float channel(Mount mount, int channel) {
        if (!(mount.level() instanceof ServerLevel server))
            return 0f;
        BlockPos at = mount.ahead();
        float reach = MachineTuning.MEMBRANE_REACH;
        if (channel >= 2) {
            var gas = FumeCloud.strongest(server, Vec3.atCenterOf(at), reach);
            if (gas == null)
                return 0f;
            return channel == 2 ? Math.min(1f, gas.level() / (float) HazardTuning.FUME_READING_FULL_LEVEL) : gas.heavy() ? 1f : 0.5f;
        }
        int tired = 0;
        boolean near = false;
        for (ServerPlayer p : server.players()) {
            if (p.isSpectator() || p.distanceToSqr(Vec3.atCenterOf(at)) > reach * reach)
                continue;
            near = true;
            tired = Math.max(tired, p.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)));
        }
        return channel == 1 ? (near ? 1f : 0f) : Math.min(1f, tired / (float) MachineTuning.MEMBRANE_PHANTOM_TICKS);
    }
}

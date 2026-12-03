// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.sculk;

import io.github.soundgoodizerfan.feedback.core.Awards;
import io.github.soundgoodizerfan.feedback.fitting.mount.Listener;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.machine.ElectricMachineTuning;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.GameEventTags;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;


/**
 * The Data Sensor: a sculk ear. Mounted, it hears vibrations within reach as a sculk sensor does (a careful step is not heard, wool
 * muffles) and holds the last one briefly: channel 0 is its frequency over fifteen, channels 1 to 15 switch on for that frequency.
 */
public class DataSensorItem extends MountedInstrumentItem implements Listener {

    public DataSensorItem(Properties properties) {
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
        Heard heard = mount.memory(Heard.class);
        if (heard == null || mount.level().getGameTime() - heard.at > ElectricMachineTuning.DATA_SENSOR_HOLD_TICKS)
            return 0f;
        return channel == 0 ? heard.frequency / 15f : (heard.frequency == channel ? 1f : 0f);
    }

    @Override
    public void heard(Mount mount, Holder<GameEvent> event, GameEvent.Context context, Vec3 from) {
        Vec3 to = Vec3.atCenterOf(mount.ahead());
        if (!event.is(GameEventTags.VIBRATIONS) || from.distanceToSqr(to) > ElectricMachineTuning.DATA_SENSOR_RADIUS * ElectricMachineTuning.DATA_SENSOR_RADIUS)
            return;
        if (context.sourceEntity() != null && context.sourceEntity().isSteppingCarefully() && event.is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING))
            return;
        if (muffled(mount, from, to))
            return;
        mount.remember(new Heard(VibrationSystem.getGameEventFrequency(event), mount.level().getGameTime()));
        Awards.near((ServerLevel) mount.level(), mount.pos(), "progress/deepdark/listen");
    }

    private static boolean muffled(Mount mount, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        int steps = (int) Math.ceil(d.length() * 2.0);
        for (int i = 1; i < steps; i++) {
            BlockPos p = BlockPos.containing(from.add(d.scale((double) i / steps)));
            if (!p.equals(mount.ahead()) && !p.equals(mount.pos()) && mount.level().getBlockState(p).is(BlockTags.DAMPENS_VIBRATIONS))
                return true;
        }
        return false;
    }

    private record Heard(int frequency, long at) {
    }
}

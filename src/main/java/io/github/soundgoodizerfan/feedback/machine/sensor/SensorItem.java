// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.sensor;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.process.Circuit;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The cheap banded sensors: each sends a fraction from 0 to 1 cut into a few bands on channel 0, or a bare yes or no. A circuit
 * built into one cuts the reading finer ({@code Circuit.stepFactor}). Sensing only, nothing here controls anything.
 */
public class SensorItem extends MountedInstrumentItem {

    private final SensorKind kind;

    public SensorItem(SensorKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public SensorKind kind() {
        return kind;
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
        return kind == SensorKind.PRESENCE;
    }

    @Override
    public boolean channelled() {
        return true;
    }

    @Override
    public float channel(Mount mount, int channel) {
        return kind.read(mount, this);
    }

    @Override
    protected boolean claims(Mount mount) {
        return kind.claims(mount);
    }

    @Override
    public int samplePeriod() {
        return kind == SensorKind.OBSERVER ? 1 : 0;
    }

    @Override
    public void sample(Mount mount) {
        BlockState now = mount.subjectState();
        Seen seen = mount.memory(Seen.class);
        if (seen == null) {
            mount.remember(new Seen(now));
            return;
        }
        if (!seen.state.equals(now))
            seen.pulse = SensorKind.PULSE_TICKS;
        else if (seen.pulse > 0)
            seen.pulse--;
        seen.state = now;
    }

    /** The bands a reading is cut into: {@code base}, or more when the stack carries a quiet circuit. */
    int bands(ItemStack stack, int base) {
        ItemStack built = io.github.soundgoodizerfan.feedback.process.BuiltCircuit.stackOf(stack.get(FDataComponents.CIRCUIT_STACK.get()));
        return built == null ? base : Math.max(base, Math.round(base / Circuit.of(built).stepFactor()));
    }

    /** What the observer remembers between ticks. */
    static final class Seen {
        BlockState state;
        int pulse;

        Seen(BlockState state) {
            this.state = state;
        }
    }
}

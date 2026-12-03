// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.mount;

import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;

/**
 * An instrument item that can be left on a block face and wired: the instrument is the fitting. Sneak-use mounts it, a pry face
 * takes it off, and a linked Controller asks it for a figure at the instrument's own step. A carried reading goes through the same
 * methods on a {@link Mount} that is never stored, so a mounted and a held instrument cannot disagree.
 * <p>
 * The reading follows what it is placed on ({@link Mount#find}): the block under it when that block has the figure, the cell in
 * front of it when the block is a bare carrier (a Machine Casing or a controller), and otherwise the surroundings. A
 * {@link #worldReader} reads nothing of a block at all, so it goes only on a carrier.
 * <p>
 * An item offers figures ({@link #offers}, one signal each, read by {@link #truth}) or numbered channels of fractions
 * ({@link #channelled}, the one {@code control} signal, read by {@link #channel}), or both.
 */
public interface Mountable extends Instrument {

    /** Whether this reads only the world around it, never the block under it: it mounts only on a carrier. */
    default boolean worldReader() {
        return false;
    }

    /** Whether it may be left here, beyond the world reader's rule (a contact probe refuses a sealed vessel). */
    default boolean mountsOn(Mount mount) {
        return true;
    }

    /** The figures it sends from this mount: by default every quantity it can read that has something to read here. */
    default List<Quantity> offers(Mount mount) {
        List<Quantity> out = new ArrayList<>(2);
        for (Quantity quantity : Quantity.values())
            if (canRead(quantity) && reads(mount, quantity))
                out.add(quantity);
        return out;
    }

    /** Whether {@code quantity} has something to read at this mount. */
    default boolean reads(Mount mount, Quantity quantity) {
        return true;
    }

    /** The world's own figure for {@code quantity} here, or NaN where there is nothing to read. {@code channel} picks among several. */
    default float truth(Mount mount, Quantity quantity, int channel) {
        return Float.NaN;
    }

    /** Whether it offers numbered channels of fractions (a program's {@code control} signal). */
    default boolean channelled() {
        return false;
    }

    /** The reading on {@code channel}, already cut to the instrument's bands. */
    default float channel(Mount mount, int channel) {
        return 0f;
    }

    /** What it says when asked by hand: one line per figure it offers here, or that there is nothing. */
    default Component report(Mount mount) {
        if (channelled())
            return Instruments.signed(mount.self(), Component.translatable("feedback.sensor.reads", Math.round(channel(mount, 0) * 100)));
        MutableComponent out = null;
        for (Quantity quantity : offers(mount)) {
            float shown = mount.value(quantity, 0);
            Component figure = Float.isNaN(shown) ? Component.translatable("feedback.readout.faint")
                    : figure(mount, quantity, shown);
            out = out == null ? Component.empty().append(figure) : out.append(", ").append(figure);
        }
        return Instruments.signed(mount.self(), out == null ? Component.translatable("feedback.readout.nothing") : out);
    }

    /** One quantised figure as words with its unit. */
    default Component figure(Mount mount, Quantity quantity, float shown) {
        String key = "feedback.readout.mounted." + quantity.getSerializedName();
        float step = mount.self().resolution(quantity);
        if (quantity == Quantity.BAND) {
            VoltageBand[] bands = VoltageBand.values();
            return Component.translatable(key, Component.translatable(bands[Math.clamp(Math.round(shown), 0, bands.length - 1)].key()));
        }
        // The fractions are said in percent.
        float scale = switch (quantity) {
            case CONDITION, CHARGE, COOK, CHAR, MOISTURE, FLUX, RESPONSE -> 100f;
            default -> 1f;
        };
        return Component.translatable(key, Instruments.format(shown * scale, step * scale));
    }

    /** Ticks between calls of {@link #sample} while mounted; 0 for an instrument that only answers when asked. */
    default int samplePeriod() {
        return 0;
    }

    /** Looks at the world again; keeps what it needs in {@link Mount#memory}. Server only. */
    default void sample(Mount mount) {
    }

    /** Steps to the next of this instrument's modes, if it has any; the mode rides on the stack. Returns whether it did. */
    default boolean cycleMode(Mount mount, Player player) {
        return false;
    }

    /** Asked for by an empty hand on a carrier; returns true when it showed something of its own instead of the plain report. */
    default boolean opens(Mount mount, Player player) {
        return false;
    }
}

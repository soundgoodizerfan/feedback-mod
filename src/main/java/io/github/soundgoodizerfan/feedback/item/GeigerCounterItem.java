// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mountable;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/**
 * The Geiger counter: reads the dose rate in Ru, and says so out loud. It does
 * nothing in the hand but listen -- the clicks and the figure both come from {@code client/GeigerClient},
 * counted from the same random clicks, so the number is as steady as the clicks sound. It reads the
 * field at the player, before their armour: it tells you why to put lead on, not how much got through.
 */
public class GeigerCounterItem extends Item implements Mountable {

    private final float resolution, floor;
    private final String key;

    public GeigerCounterItem(Properties properties) {
        this(properties, ItemTuning.GEIGER_RESOLUTION, ItemTuning.GEIGER_FLOOR_RU, "geiger_counter");
    }

    /** A radiation counter of another make: its step, the faintest field it answers to, and its name. */
    public GeigerCounterItem(Properties properties, float resolution, float floor, String key) {
        super(properties);
        this.resolution = resolution;
        this.floor = floor;
        this.key = key;
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.RADIATION;
    }

    @Override
    public float resolution(Quantity quantity) {
        return resolution;
    }

    @Override
    public float floor(Quantity quantity) {
        return floor;
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument." + key);
    }

    // --- mounted --------------------------------------------------------------------------------

    /** Mounted, the field in the cell in front: walls between it and the source cut what it sees. */
    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        return io.github.soundgoodizerfan.feedback.machine.glow.RadiationField.at(mount.level(), mount.ahead());
    }
}

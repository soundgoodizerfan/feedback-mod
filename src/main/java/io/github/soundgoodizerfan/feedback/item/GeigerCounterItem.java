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
 * The Geiger counter: reads the dose rate in Ru, and says so out loud. Held, it listens -- the clicks and the HUD figure both come from
 * {@code client/GeigerClient}, counted from the same random clicks, so the number is as steady as the clicks sound -- and a use
 * reads the field once to its step. It reads the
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

    /**
     * A use in the hand reads the field where the holder stands, before any armour ({@link io.github.soundgoodizerfan.feedback.core.hazard.Radiation#rate}),
     * to this counter's step; a field fainter than its circuit's gain can resolve reads as too faint. The clicks and the HUD figure
     * come from {@code client/GeigerClient} while it is held; sneak-use mounts it ({@code fitting/mount/InstrumentEvents}).
     */
    @Override
    public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(net.minecraft.world.level.Level level,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide)
            return net.minecraft.world.InteractionResultHolder.success(stack);
        float rate = io.github.soundgoodizerfan.feedback.core.hazard.Radiation.rate(player,
                io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials());
        Instrument self = io.github.soundgoodizerfan.feedback.instrument.Instruments.fitted(stack, this, level);
        float gain = io.github.soundgoodizerfan.feedback.process.Circuit.of(stack, level).gain();
        if (!io.github.soundgoodizerfan.feedback.instrument.Instruments.readable(this, Quantity.RADIATION, rate, gain)) {
            io.github.soundgoodizerfan.feedback.net.AimPayloads.dial(player, self, Component.translatable("feedback.readout.faint"), Quantity.RADIATION, 0f);
        } else {
            float shown = self.shown(Quantity.RADIATION, rate);
            io.github.soundgoodizerfan.feedback.net.AimPayloads.dial(player, self, Component.translatable("feedback.readout.mounted.radiation",
                    io.github.soundgoodizerfan.feedback.instrument.Instruments.format(shown, self.resolution(Quantity.RADIATION))), Quantity.RADIATION, shown);
        }
        return net.minecraft.world.InteractionResultHolder.success(stack);
    }

    // --- mounted --------------------------------------------------------------------------------

    /** Mounted, the field in the cell in front: walls between it and the source cut what it sees. */
    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        return io.github.soundgoodizerfan.feedback.machine.glow.RadiationField.at(mount.level(), mount.ahead());
    }
}

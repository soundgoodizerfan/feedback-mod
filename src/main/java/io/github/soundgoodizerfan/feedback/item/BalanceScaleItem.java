// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mountable;
import io.github.soundgoodizerfan.feedback.machine.WorkpieceHolder;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/**
 * Puts a figure on how heavy a made thing is. Carried, like the calipers: owning it is enough to
 * read the mass of any modular item on its tooltip ({@code client/ModularReadings}). The tooltip
 * says "head-heavy" for free; how many kilograms of head needs the scale (spec 6). Calipers are
 * left to dimensions and condition.
 */
public class BalanceScaleItem extends Item implements Mountable {

    private final float resolution;
    private final String key;

    public BalanceScaleItem(Properties properties) {
        this(properties, ModularTuning.BALANCE_RESOLUTION, "balance_scale");
    }

    /** A balance of another make: its step and its name. */
    public BalanceScaleItem(Properties properties, float resolution, String key) {
        super(properties);
        this.resolution = resolution;
        this.key = key;
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.MASS;
    }

    @Override
    public float resolution(Quantity quantity) {
        return resolution;
    }

    /** Held against a made item in the other hand: stamps its mass and balance on it, exact. */
    @Override
    public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(net.minecraft.world.level.Level level,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        return io.github.soundgoodizerfan.feedback.modular.bench.Measured.apply(io.github.soundgoodizerfan.feedback.modular.bench.Measured.Kind.BALANCE, level, player, hand);
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument." + key);
    }

    // --- mounted --------------------------------------------------------------------------------

    @Override
    public boolean reads(Mount mount, Quantity quantity) {
        return mount.find(WorkpieceHolder.class) != null;
    }

    /** On a station, the mass of the piece on it. */
    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        return Station.mass(mount);
    }
}

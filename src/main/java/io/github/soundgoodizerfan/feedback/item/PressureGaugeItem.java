// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mountable;
import io.github.soundgoodizerfan.feedback.core.hazard.PressureHolder;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A glass face, a copper plate and a bent tube: the thermometer's sibling for the other thing
 * that kills a boiler. Pressure is as invisible as temperature was, and the Boiler's danger line
 * is a cliff the player could not otherwise see coming.
 * <p>
 * Read-only by construction, like every instrument: {@link #onItemUseFirst} reads any {@link
 * PressureHolder} the player clicks and shows one action-bar line. It cannot vent, and it
 * does not lock anything; it only turns "the safety is about to matter" into a number.
 */
public class PressureGaugeItem extends Item implements Mountable {

    private final float resolution;
    private final String key;

    public PressureGaugeItem(Properties properties) {
        this(properties, ItemTuning.PRESSURE_GAUGE_RESOLUTION_PU.value(), "pressure_gauge");
    }

    /** A pressure instrument of another make: its step and its name. */
    public PressureGaugeItem(Properties properties, float resolution, String key) {
        super(properties);
        this.resolution = resolution;
        this.key = key;
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.PRESSURE;
    }

    @Override
    public float resolution(Quantity quantity) {
        return resolution;
    }

    /** Held against a made item in the other hand: prints a gun's charge pressure and chamber rating on it. */
    @Override
    public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(net.minecraft.world.level.Level level,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        return io.github.soundgoodizerfan.feedback.modular.bench.Measured.apply(io.github.soundgoodizerfan.feedback.modular.bench.Measured.Kind.GAUGE, level, player, hand);
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument." + key);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null)
            return InteractionResult.PASS;
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof PressureHolder holder))
            return InteractionResult.PASS;

        if (!level.isClientSide) {
            Instrument self = Instruments.fitted(stack, this, level);
            float truth = holder.getPressure().value();
            float shown = self.shown(Quantity.PRESSURE, truth);
            io.github.soundgoodizerfan.feedback.net.AimPayloads.dial(player, context.getClickedPos(), self, Component.translatable("feedback.unit.pu",
                    Instruments.format(shown, self.resolution(Quantity.PRESSURE))), Quantity.PRESSURE, shown);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // --- mounted --------------------------------------------------------------------------------

    @Override
    public boolean reads(Mount mount, Quantity quantity) {
        return mount.find(PressureHolder.class) != null;
    }

    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        PressureHolder holder = mount.find(PressureHolder.class);
        return holder == null ? Float.NaN : holder.getPressure().value();
    }
}

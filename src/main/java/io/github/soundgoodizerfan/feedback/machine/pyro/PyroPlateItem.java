// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.pyro;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A plate of a pyroelectric crystal (tourmaline works best): it answers only to change. Mounted, it looks every
 * {@link PyroTuning#SAMPLE_INTERVAL_TICKS} ticks at the temperature of the block it is on and keeps how fast it moved since last
 * time (a steady hot body gives nothing), quantised to a step its crystal sets: coarser for a weaker pyroelectric. The material rides
 * on the stack as {@code GearBuild.Fill}. A held plate has no past to compare with, so it reads nothing in the hand.
 */
public class PyroPlateItem extends MountedInstrumentItem {

    public static final String FORM = "pyro_plate";

    public PyroPlateItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(ResourceLocation material) {
        ItemStack stack = new ItemStack(FItems.PYRO_PLATE.get());
        stack.set(FModular.FILL.get(), GearBuild.Fill.stock(material, FORM, 1));
        return stack;
    }

    /** 0 to 1: the pyroelectric coupling of the plate's crystal. */
    public static float coupling(ItemStack stack) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        var material = made == null ? null : MaterialTable.get().materials().get(made.material());
        return material == null ? 0f : material.electrical().pyroCoupling().orElse(0f);
    }

    @Override
    public Component getName(ItemStack stack) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        return made == null ? super.getName(stack) : io.github.soundgoodizerfan.feedback.item.FormBlock.name(made.material(), FORM);
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.HEATING_RATE;
    }

    /** A weaker pyroelectric gives less charge for the same change, so it resolves it more coarsely. The coarser step is applied to the reading itself. */
    @Override
    public float resolution(Quantity quantity) {
        return PyroTuning.RESOLUTION_TU_PER_S;
    }

    @Override
    public boolean reads(Mount mount, Quantity quantity) {
        return mount.find(ThermalBody.class) != null;
    }

    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        float coupling = coupling(mount.stack());
        Change change = mount.memory(Change.class);
        if (coupling <= 0f || change == null)
            return 0f;
        float step = PyroTuning.RESOLUTION_TU_PER_S / Math.max(0.1f, coupling);
        return Math.round(change.rate / step) * step;
    }

    @Override
    public int samplePeriod() {
        return PyroTuning.SAMPLE_INTERVAL_TICKS;
    }

    @Override
    public void sample(Mount mount) {
        ThermalBody body = mount.find(ThermalBody.class);
        if (body == null) {
            mount.remember(null);
            return;
        }
        float now = body.getTemperature().value();
        Change change = mount.memory(Change.class);
        if (change == null)
            mount.remember(new Change(now));
        else {
            change.rate = (now - change.last) / (PyroTuning.SAMPLE_INTERVAL_TICKS / FTuning.TICKS_PER_SECOND);
            change.last = now;
        }
    }

    private static final class Change {
        float last, rate;

        Change(float last) {
            this.last = last;
        }
    }
}

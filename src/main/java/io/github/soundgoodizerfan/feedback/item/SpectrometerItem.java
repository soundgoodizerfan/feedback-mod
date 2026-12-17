// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mountable;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Puts figures on what a sample is made of. Carried, like the calipers and the balance scale: owning it is enough to read, on the tooltip of any
 * alloy, its constituents and their shares, and of any ore the metals it bears ({@code client/tooltip/SpectrumTooltip}). A prism spreads the
 * light a sample gives off or passes into lines; a photocell reads how strong each is. With Thaumaturge the same lines list the aspects of the
 * sample the reader has discovered.
 */
public class SpectrometerItem extends io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem {

    public SpectrometerItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.COMPOSITION;
    }

    @Override
    public float resolution(Quantity quantity) {
        return ModularTuning.SPECTROMETER_RESOLUTION_PERCENT;
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument.spectrometer");
    }

    // --- mounted --------------------------------------------------------------------------------

    /** The share, in percent, of one constituent of what it looks at (a station's piece, else the block), the largest first: the channel picks which. */
    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        var holder = mount.find(io.github.soundgoodizerfan.feedback.machine.WorkpieceHolder.class);
        ItemStack sample = holder != null ? holder.getWorkpiece() : new ItemStack(mount.subjectState().getBlock());
        var found = Material.find(MaterialIngredient.materialsNow(), sample).orElse(null);
        if (found == null)
            return Float.NaN;
        var material = found.material();
        var parts = !material.get(MaterialFacets.COMPOSITION).isEmpty() ? material.get(MaterialFacets.COMPOSITION) : material.get(MaterialFacets.BEARS);
        if (parts.isEmpty())
            return channel == 0 ? 100f : 0f;
        var shares = parts.values().stream().map(Number::floatValue).sorted(java.util.Comparator.reverseOrder()).toList();
        return channel >= 0 && channel < shares.size() ? shares.get(channel) * 100f : 0f;
    }
}

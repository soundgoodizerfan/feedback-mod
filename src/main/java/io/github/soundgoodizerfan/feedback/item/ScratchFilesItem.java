// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mountable;
import io.github.soundgoodizerfan.feedback.machine.WorkpieceHolder;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/**
 * A set of files, each harder than the last. Drawn across an edge, the first that bites is the
 * first harder than it, so the reading is a ladder -- "between file 10 and file 20" -- and never a
 * figure finer than the files themselves (an instrument may not claim more than it can stand
 * behind, philosophy 10). Carried, like the calipers; the files' hardnesses are
 * {@code ModularTuning.SCRATCH_FILES}.
 */
public class ScratchFilesItem extends Item implements Mountable {

    /** 0 for the files, whose reading is a rung; else a hardness instrument of another make and its step. */
    private final float step;
    private final String key;

    public ScratchFilesItem(Properties properties) {
        this(properties, 0f, "scratch_files");
    }

    public ScratchFilesItem(Properties properties, float step, String key) {
        super(properties);
        this.step = step;
        this.key = key;
    }

    /** The files answer with the hardest of themselves that the surface is not scratched by, never a figure between two. */
    @Override
    public float shown(Quantity quantity, float truth) {
        if (step > 0f)
            return io.github.soundgoodizerfan.feedback.instrument.Instruments.quantise(truth, step);
        float rung = 0f;
        for (float file : io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.SCRATCH_FILES)
            if (truth >= file)
                rung = file;
        return rung;
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.HARDNESS;
    }

    /** The ladder has no resolution of its own to quantise by; its rungs are the files. */
    @Override
    public float resolution(Quantity quantity) {
        return step > 0f ? step : 1f;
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

    /** On a station, the hardness of the piece on it. */
    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        return Station.hardness(mount);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/** One side of an attunement element: the element itself, or its mirror, and which of the stuff holding it a school can draw on. */
public record SpellSide(AttunementElement element, boolean mirror, Source source) {

    /** Evocation and nuclear share thelema and part by where a material's hold on it comes from. */
    public enum Source {
        ANY,
        /** Drawn in full from anything but an emitter, and weakly from one. */
        WILLED,
        /** Drawn only from an emitter. */
        EMITTED
    }

    /** The capacity of {@code material} a school of this side can draw on. */
    public int capacity(Material material, Map<ResourceLocation, Material> materials) {
        int held = AttunementField.capacity(material, element, mirror, materials);
        if (source == Source.ANY)
            return held;
        boolean emits = material.get(MaterialFacets.RADIOACTIVITY).map(r -> r.raw() > 0f).orElse(false);
        int floor = Math.min(held, ModularTuning.ATTUNE_DERIVED_MIN);
        if (source == Source.EMITTED)
            return emits ? held : floor;
        return emits ? floor + Math.round((held - floor) * ModularTuning.ATTUNE_EVOCATION_FROM_EMITTER) : held;
    }
}

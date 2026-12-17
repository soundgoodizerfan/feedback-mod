// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons;

import com.mojang.serialization.Codec;
import io.github.soundgoodizerfan.feedback.process.MaterialFacet;

import java.util.Optional;

/** The material facets only Iron's Spells 'n Spellbooks cares about, declared when that mod is loaded ({@code MaterialFacets.init}). */
public final class IronsFacets {

    private IronsFacets() {
    }

    /**
     * How well the stuff carries a caster's mana when it lines a worn piece: above 0 it raises the wearer's mana regeneration (mithril), below 0 it
     * soaks a spell and raises spell resistance (arcane cloth). Absent for nearly everything. Without the mod the key is ignored.
     */
    public static final MaterialFacet<Optional<Float>> CONDUIT = new MaterialFacet<>("conduit", Codec.floatRange(-1f, 1f).optionalFieldOf("conduit"), Optional.empty());

    /** Declares the facets: called only when the mod is loaded, so a file's {@code conduit} key is read only then. */
    public static void register() {
        MaterialFacet.register(CONDUIT);
    }
}

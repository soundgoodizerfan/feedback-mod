// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * One built part as a ranged spec ({@link LauncherSpec}, {@link CasterSpec}, {@link ElectricGunSpec}) reads it, so the same physics
 * reads a build.
 */
public interface SpecPart {

    /** The role or socket name the spec switches on ({@code barrel}, {@code seat}). */
    String name();

    /** What kind of part it is, as a gun option names its form ({@code suppressor}); empty when the old design gives none. */
    String form();

    /** The part's main material. */
    Material material();

    /** The variant's name, empty for none. */
    Optional<String> variant();

    /** The variant's params, empty for no variant. */
    Optional<Map<String, Float>> variantParams();

    float axis(String name);

    /** An axis of that name, else the variant's param, else {@code fallback}. */
    float param(String name, float fallback);

    /** The quantity {@code name} the part declares, else its socket's default, else {@code fallback}. */
    float quantity(String name, float fallback);

    float mass();

    float volume();

    /** The material of the part's named material {@code name}, or null when the part has none by that name. */
    Material slot(String name);

    /** The parts of a build, or null when a part's socket or material is unknown. */
    static List<SpecPart> of(GearBuild build, GearType type, Map<ResourceLocation, Material> materials) {
        List<io.github.soundgoodizerfan.feedback.modular.schema.Placed> placed =
                io.github.soundgoodizerfan.feedback.modular.schema.Placed.all(build, type, GearData.known(), materials);
        if (placed == null)
            return null;
        List<SpecPart> out = new ArrayList<>();
        for (io.github.soundgoodizerfan.feedback.modular.schema.Placed p : placed)
            out.add(p.spec(p.name(), materials));
        return out;
    }
}

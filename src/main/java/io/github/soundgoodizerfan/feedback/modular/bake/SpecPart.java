// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * One built part as a ranged spec ({@link LauncherSpec}, {@link CasterSpec}, {@link ElectricGunSpec}) reads it, so the same physics
 * reads a design of the old model and a build of the new one. shortcut: the old model's reader goes when the old model does.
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

    float mass();

    float volume();

    /** The material of the part's named material {@code name}, or null when the part has none by that name. */
    Material slot(String name);

    /** The parts of an old design, or null when a part's role or material is unknown. */
    static List<SpecPart> of(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials) {
        List<SpecPart> out = new ArrayList<>();
        for (ModularDesign.Part p : design.parts()) {
            ModularType.Role role = type.roles().get(p.role());
            Material m = materials.get(p.material());
            if (role == null || m == null)
                return null;
            out.add(new SpecPart() {
                public String name() {
                    return role.name();
                }

                public String form() {
                    return p.kind();
                }

                public Material material() {
                    return m;
                }

                public Optional<String> variant() {
                    return role.variant(p).map(ModularType.Variant::name);
                }

                public Optional<Map<String, Float>> variantParams() {
                    return role.variant(p).map(ModularType.Variant::params);
                }

                public float axis(String name) {
                    return role.axis(p, name);
                }

                public float param(String name, float fallback) {
                    return role.paramOf(p, name, fallback);
                }

                public float mass() {
                    return ModularBake.mass(role, p, m);
                }

                public float volume() {
                    return role.volume(p);
                }

                public Material slot(String name) {
                    return ModularBake.slotMaterial(role, p, name, materials);
                }
            });
        }
        return out;
    }
}

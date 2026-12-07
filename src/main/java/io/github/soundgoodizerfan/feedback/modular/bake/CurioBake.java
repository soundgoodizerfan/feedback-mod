// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import java.util.Map;

import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign.Part;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.process.Material;

/**
 * The bake of a modular curio (families {@code ACCESSORY}, {@code JEWEL}, {@code ORNAMENT}): what a worn
 * thing gives, read off its parts by role name. A jewel's stone and an ornament give no figure of their own;
 * what a jewel does is its attunement.
 */
final class CurioBake {

    private CurioBake() {
    }

    /** Writes {@code design}'s figures into {@code f}; false when the parts cannot make the thing (a belt with no buckle). */
    static boolean bake(ModularDesign design, ModularType type, Map<String, Material> by, Map<Fig, Float> f, float worn) {
        float total = 0;
        for (Part p : design.parts())
            total += ModularBake.mass(type.roles().get(p.role()), p, by.get(p.role()));
        f.put(Fig.MASS, total);
        Made main = made(design, type, by, type.primary());
        if (main == null)
            return false;
        switch (main.role().name()) {
            case "waist_band" -> {
                return belt(design, type, by, f, main, worn);
            }
            case "bracer_shell" -> bracer(f, main, worn);
            case "backplate_slab" -> {
                f.put(Fig.WATER_DRAG, CurioTuning.BACKPLATE_WATER_DRAG * main.share("span") * worn);
                f.put(Fig.CARRIED_MASS, Math.min(GearTuning.MAX_MASS, GearTuning.BACK_MU_PER_DENSITY
                    * CurioTuning.BACKPLATE_REF_PLATES * main.material().density().muPerMb()
                    * main.role().volumeScale(main.part()) * main.role().kept(main.part())));
            }
            case "cloak_cloth" -> cloak(design, type, by, f, main, total, worn);
            case "scarf_cloth" -> {
                float length = main.share("scarf_length");
                float weave = main.axis("weave");
                f.put(Fig.HEAT_KEPT, CurioTuning.SCARF_HEAT * insulation(main.material()) * (0.5f + length) * main.role().kept(main.part()) * worn);
                f.put(Fig.FUME_CUT, CurioTuning.SCARF_FUME * main.share("weave") * worn);
                f.put(Fig.BREATH_DRAG, CurioTuning.SCARF_DRAG * Math.max(0f, weave - CurioTuning.SCARF_FREE_WEAVE) / (10f - CurioTuning.SCARF_FREE_WEAVE));
            }
            case "spectacle_frame" -> {
                Made lens = named(design, type, by, "spectacle_lens");
                if (lens == null)
                    return false;
                float index = lens.material().refractiveIndex().orElse(1.5f);
                float bend = Math.max(0f, Math.min(1f, (index - 1f) / (CurioTuning.SPECTACLE_FULL_INDEX - 1f)));
                f.put(Fig.MAGNIFICATION, 1f + CurioTuning.SPECTACLE_ZOOM * lens.share("focal") * bend * main.param("zoom", 1f) * worn);
                f.put(Fig.GLARE_CUT, CurioTuning.SPECTACLE_GLARE * lens.share("tint"));
            }
            case "quiver_case" -> {
                float room = main.axis("quiver_capacity") * main.param("room", 1f);
                f.put(Fig.QUIVER_SLOTS, (float) Math.max(1, Math.min(9, Math.round(room))));
                f.put(Fig.QUIVER_DRAW, CurioTuning.QUIVER_DRAW * (1f - main.share("quiver_capacity")) * worn);
                f.put(Fig.SLOW, CurioTuning.CLOAK_SLOW_PER_MU * main.share("quiver_capacity") * 4f);
            }
            case "pendant_setting" -> {
                Made chain = named(design, type, by, "pendant_chain");
                if (chain != null && named(design, type, by, "pendant_locket") != null) {
                    float share = chain.share("chain_length");
                    boolean choker = share <= CurioTuning.CHOKER_SHARE;
                    f.put(Fig.AREA_REACH, choker ? 0f : CurioTuning.LOCKET_REACH * share * worn);
                    f.put(Fig.AREA_HEIGHT, choker ? 1f : 0f);
                }
            }
            case "mask_shell" -> {
                float cover = main.axis("coverage") / 100f;
                f.put(Fig.HEAT_KEPT, CurioTuning.MASK_HEAT * insulation(main.material()) * cover * worn);
                f.put(Fig.BREATH_DRAG, CurioTuning.MASK_DRAG * main.share("coverage"));
                f.put(Fig.SPLASH_GUARD, CurioTuning.MASK_SPLASH * cover * worn);
            }
            default -> { }
        }
        return true;
    }

    private static boolean belt(ModularDesign design, ModularType type, Map<String, Material> by, Map<Fig, Float> f, Made band, float worn) {
        Made buckle = named(design, type, by, "waist_buckle");
        // Only a knotted sash holds itself shut.
        if (buckle == null && !band.shape().equals("knotted_sash"))
            return false;
        float width = band.share("band_width") - 0.5f;
        // Only a knotted sash has a tail to draw, so only it has the axis; the other bands sit at its middle and drag nothing.
        boolean tailed = band.shape().equals("knotted_sash");
        float tail = tailed ? band.share("tail") : 0.5f;
        float tough = GearTuning.saturate(toughness(band.material()), GearTuning.TOUGHNESS_HALF);
        Made fastening = buckle == null ? band : buckle;
        float light = 1f - GearTuning.saturate(fastening.material().density().muPerMb(), GearTuning.DENSITY_HALF);
        f.put(Fig.ROLL_DISTANCE, GearTuning.SASH_DISTANCE * light * (1f - CurioTuning.BELT_WIDTH_SWING * 2f * width)
                * band.param("distance", 1f) * worn);
        f.put(Fig.ROLL_RECOVERY, GearTuning.SASH_RECOVERY * tough * (1f + CurioTuning.BELT_WIDTH_SWING * 2f * width)
                * (1f - CurioTuning.BELT_TAIL_SHAVE + 2f * CurioTuning.BELT_TAIL_SHAVE * tail) * band.param("recovery", 1f) * worn);
        f.put(Fig.ROLL_DODGE, buckle == null ? 0f : GearTuning.SASH_I_FRAMES * light
                * 2f * GearTuning.saturate(buckle.material().hardness().value(), GearTuning.HARDNESS_HALF) * worn);
        f.put(Fig.SNEAK_SLOW, CurioTuning.BELT_TAIL_SNEAK * (tailed ? tail : 0f));
        return true;
    }

    private static void bracer(Map<Fig, Float> f, Made shell, float worn) {
        float hard = GearTuning.saturate(shell.material().hardness().value(), GearTuning.HARDNESS_HALF);
        float tough = GearTuning.saturate(toughness(shell.material()), GearTuning.TOUGHNESS_HALF);
        float length = shell.share("bracer_length");
        float flare = shell.share("flare");
        float reach = 1f - CurioTuning.BRACER_LENGTH_SWING + 2f * CurioTuning.BRACER_LENGTH_SWING * length;
        f.put(Fig.PARRY_WINDOW, GearTuning.BRACER_WINDOW * hard * shell.param("window", 1f) * worn);
        f.put(Fig.WEAPON_JOINT, GearTuning.BRACER_JOINT * Math.max(tough, hard * 0.5f) * shell.param("joint", 1f)
                * reach * (1f + CurioTuning.BRACER_FLARE_JOINT * flare) * worn);
        f.put(Fig.ARMOUR, GearTuning.GLOVE_ARMOUR * CurioTuning.BRACER_ARMOUR_SHARE * hard * shell.param("armour", 0f) * reach * worn);
        f.put(Fig.SWING_DRAG, CurioTuning.BRACER_LONG_DRAG * length);
        // Ticks off a roll's recovery, here below nothing: a flared elbow snags.
        f.put(Fig.ROLL_RECOVERY, -CurioTuning.BRACER_FLARE_SNAG * flare);
    }

    private static void cloak(ModularDesign design, ModularType type, Map<String, Material> by, Map<Fig, Float> f, Made cloth,
                              float total, float worn) {
        float length = cloth.share("cloak_length");
        float flare = cloth.share("flare");
        float cover = cloth.param("cover", 1f);
        Made lining = named(design, type, by, "cloak_lining");
        float kept = CurioTuning.CLOAK_HEAT * insulation(cloth.material()) * cover * (0.5f + length)
                + (lining == null ? 0f : CurioTuning.CLOAK_LINING * insulation(lining.material()) * cover);
        f.put(Fig.HEAT_KEPT, Math.min(CurioTuning.CLOAK_HEAT_MAX, kept) * worn);
        f.put(Fig.FALL_SOFTEN, CurioTuning.CLOAK_FALL * flare * (0.5f + 0.5f * length) * Math.min(1f, cover) * worn);
        f.put(Fig.SLOW, Math.min(CurioTuning.CLOAK_SLOW_MAX, CurioTuning.CLOAK_LONG_SLOW * length + CurioTuning.CLOAK_SLOW_PER_MU * total));
        // Cloth that takes up water (porous, or fibrous at 0.6) is heavier wet; one that burns carries a flame risk; waxed hide and the like shed rain.
        float absorbs = cloth.material().traits().contains(Material.Trait.POROUS) ? 1f : cloth.material().traits().contains(Material.Trait.FIBROUS) ? 0.6f : 0f;
        f.put(Fig.WET_WEIGHT, CurioTuning.CLOAK_WET * (0.5f + length) * absorbs);
        f.put(Fig.FLAME_RISK, cloth.material().traits().contains(Material.Trait.FLAMMABLE) ? 1f : 0f);
    }

    /** 1 for a material that passes no heat, one half at the reference lining's conductivity; one that states none is taken as the reference. */
    private static float insulation(Material m) {
        float conducts = m.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(ModularTuning.LINING_REF_CONDUCTIVITY);
        return ModularTuning.LINING_REF_CONDUCTIVITY / (ModularTuning.LINING_REF_CONDUCTIVITY + conducts);
    }

    private static float toughness(Material m) {
        return m.mechanical().toughness().map(t -> t.value()).orElse(0f);
    }

    /** One part with its role and material. */
    private record Made(ModularType.Role role, Part part, Material material) {
        float axis(String name) {
            return role.axis(part, name);
        }

        /** Where the axis sits in its range, 0 to 1. */
        float share(String name) {
            ModularType.Axis a = role.axesFor(part).get(name);
            return a == null || a.max() <= a.min() ? 0f : (role.axis(part, name) - a.min()) / (a.max() - a.min());
        }

        float param(String name, float fallback) {
            return role.paramOf(part, name, fallback);
        }

        String shape() {
            return role.variant(part).map(ModularType.Variant::name).orElse("");
        }
    }

    private static Made made(ModularDesign design, ModularType type, Map<String, Material> by, String key) {
        Part p = design.part(key);
        return p == null ? null : new Made(type.roles().get(key), p, by.get(key));
    }

    private static Made named(ModularDesign design, ModularType type, Map<String, Material> by, String name) {
        for (Part p : design.parts())
            if (type.roles().get(p.role()).name().equals(name))
                return new Made(type.roles().get(p.role()), p, by.get(p.role()));
        return null;
    }
}

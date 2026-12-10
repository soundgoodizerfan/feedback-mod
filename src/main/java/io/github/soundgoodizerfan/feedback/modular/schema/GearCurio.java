// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.CurioTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * The {@code accessory}, {@code jewel} and {@code ornament} behaviours: what a curio does, read off its parts by socket name. A jewel's
 * stone and an ornament give no figure of their own; their magic is attunement and passives.
 */
final class GearCurio {

    private GearCurio() {
    }

    /** Writes the build's figures into {@code f}; false when the parts cannot make the thing (a belt with no buckle). */
    static boolean bake(GearType type, List<Placed> placed, Map<ResourceLocation, Material> table, Map<String, Float> f, float worn) {
        float total = 0;
        for (Placed p : placed)
            total += p.view().mass(p.socket(), table);
        f.put("mass", total);
        String primary = GearBake.carry(type.carry()).has("primary") ? GearBake.carry(type.carry()).get("primary").getAsString() : "";
        Made main = named(placed, table, primary);
        if (main == null)
            return false;
        switch (main.name()) {
            case "waist_band" -> {
                return belt(placed, table, f, main, worn);
            }
            case "bracer_shell" -> bracer(f, main, worn);
            case "backplate_slab" -> {
                f.put("water_drag", CurioTuning.BACKPLATE_WATER_DRAG * main.share("span") * worn);
                f.put("carried_mass", Math.min(GearTuning.MAX_MASS, GearTuning.BACK_MU_PER_DENSITY
                    * CurioTuning.BACKPLATE_REF_PLATES * main.material().density().muPerMb()
                    * main.view().volumeScale() * main.kept()));
            }
            case "cloak_cloth" -> garment(placed, table, f, main, total, worn, "cloak_length", "flare", "cloak_lining",
                    CurioTuning.CLOAK_HEAT, CurioTuning.CLOAK_LINING, CurioTuning.CLOAK_HEAT_MAX, CurioTuning.CLOAK_FALL, CurioTuning.CLOAK_LONG_SLOW);
            case "cowl_cloth" -> garment(placed, table, f, main, total, worn, "neck", null, "cowl_lining",
                    CurioTuning.COWL_HEAT, CurioTuning.COWL_LINING, CurioTuning.COWL_HEAT_MAX, 0f, 0f);
            case "overgarment_cloth" -> garment(placed, table, f, main, total, worn, "garment_length", null, "overgarment_lining",
                    CurioTuning.OVERGARMENT_HEAT, CurioTuning.OVERGARMENT_LINING, CurioTuning.OVERGARMENT_HEAT_MAX, 0f, CurioTuning.OVERGARMENT_LONG_SLOW);
            case "scarf_cloth" -> {
                float length = main.share("scarf_length");
                float weave = main.axis("weave");
                f.put("heat_kept", CurioTuning.SCARF_HEAT * insulation(main.material()) * (0.5f + length) * main.kept() * worn);
                f.put("fume_cut", CurioTuning.SCARF_FUME * main.share("weave") * worn);
                f.put("breath_drag", CurioTuning.SCARF_DRAG * Math.max(0f, weave - CurioTuning.SCARF_FREE_WEAVE) / (10f - CurioTuning.SCARF_FREE_WEAVE));
            }
            case "spectacle_frame" -> {
                Made lens = named(placed, table, "spectacle_lens");
                if (lens == null)
                    return false;
                float index = lens.material().refractiveIndex().orElse(1.5f);
                float bend = Math.max(0f, Math.min(1f, (index - 1f) / (CurioTuning.SPECTACLE_FULL_INDEX - 1f)));
                f.put("magnification", 1f + CurioTuning.SPECTACLE_ZOOM * lens.share("focal") * bend * main.param("zoom", 1f) * worn);
                f.put("glare_cut", CurioTuning.SPECTACLE_GLARE * lens.share("tint"));
            }
            case "quiver_case" -> {
                float room = main.axis("quiver_capacity") * main.param("room", 1f);
                f.put("quiver_slots", (float) Math.max(1, Math.min(9, Math.round(room))));
                f.put("quiver_draw", CurioTuning.QUIVER_DRAW * (1f - main.share("quiver_capacity")) * worn);
                f.put("slow", CurioTuning.CLOAK_SLOW_PER_MU * main.share("quiver_capacity") * 4f);
            }
            case "pendant_setting" -> {
                Made chain = named(placed, table, "pendant_chain");
                if (chain != null && named(placed, table, "pendant_locket") != null) {
                    float share = chain.share("chain_length");
                    boolean choker = share <= CurioTuning.CHOKER_SHARE;
                    f.put("area_reach", choker ? 0f : CurioTuning.LOCKET_REACH * share * worn);
                    f.put("area_height", choker ? 1f : 0f);
                }
            }
            case "mask_shell" -> {
                float cover = main.axis("coverage") / 100f;
                f.put("heat_kept", CurioTuning.MASK_HEAT * insulation(main.material()) * cover * worn);
                f.put("breath_drag", CurioTuning.MASK_DRAG * main.share("coverage"));
                f.put("splash_guard", CurioTuning.MASK_SPLASH * cover * worn);
            }
            default -> { }
        }
        return true;
    }

    private static boolean belt(List<Placed> placed, Map<ResourceLocation, Material> table, Map<String, Float> f, Made band, float worn) {
        Made buckle = named(placed, table, "waist_buckle");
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
        f.put("roll_distance", GearTuning.SASH_DISTANCE * light * (1f - CurioTuning.BELT_WIDTH_SWING * 2f * width)
                * band.param("distance", 1f) * worn);
        f.put("roll_recovery", GearTuning.SASH_RECOVERY * tough * (1f + CurioTuning.BELT_WIDTH_SWING * 2f * width)
                * (1f - CurioTuning.BELT_TAIL_SHAVE + 2f * CurioTuning.BELT_TAIL_SHAVE * tail) * band.param("recovery", 1f) * worn);
        f.put("roll_dodge", buckle == null ? 0f : GearTuning.SASH_I_FRAMES * light
                * 2f * GearTuning.saturate(buckle.material().hardness().value(), GearTuning.HARDNESS_HALF) * worn);
        f.put("sneak_slow", CurioTuning.BELT_TAIL_SNEAK * (tailed ? tail : 0f));
        return true;
    }

    private static void bracer(Map<String, Float> f, Made shell, float worn) {
        float hard = GearTuning.saturate(shell.material().hardness().value(), GearTuning.HARDNESS_HALF);
        float tough = GearTuning.saturate(toughness(shell.material()), GearTuning.TOUGHNESS_HALF);
        float length = shell.share("bracer_length");
        float flare = shell.share("flare");
        float reach = 1f - CurioTuning.BRACER_LENGTH_SWING + 2f * CurioTuning.BRACER_LENGTH_SWING * length;
        f.put("parry_window", GearTuning.BRACER_WINDOW * hard * shell.param("window", 1f) * worn);
        f.put("weapon_joint", GearTuning.BRACER_JOINT * Math.max(tough, hard * 0.5f) * shell.param("joint", 1f)
                * reach * (1f + CurioTuning.BRACER_FLARE_JOINT * flare) * worn);
        f.put("armour", GearTuning.GLOVE_ARMOUR * CurioTuning.BRACER_ARMOUR_SHARE * hard * shell.param("armour", 0f) * reach * worn);
        f.put("swing_drag", CurioTuning.BRACER_LONG_DRAG * length);
        // Ticks off a roll's recovery, here below nothing: a flared elbow snags.
        f.put("roll_recovery", -CurioTuning.BRACER_FLARE_SNAG * flare);
    }

    /**
     * A hung cloth garment (cloak, cowl, overgarment): heat kept from the cloth's insulation, cover and length plus its lining's and a
     * cloak hood's; a fall softened by its flare ({@code fall} 0 for none); walking speed from its length and mass; weight when wet and
     * a flame risk from the cloth.
     */
    private static void garment(List<Placed> placed, Map<ResourceLocation, Material> table, Map<String, Float> f, Made cloth,
                                float total, float worn, String lengthAxis, String flareAxis, String liningRole,
                                float heat, float liningHeat, float heatMax, float fall, float longSlow) {
        float length = cloth.share(lengthAxis);
        float flare = flareAxis == null ? 0f : cloth.share(flareAxis);
        float cover = cloth.param("cover", 1f);
        Made lining = named(placed, table, liningRole);
        Made hood = named(placed, table, "cloak_hood");
        float kept = heat * insulation(cloth.material()) * cover * (0.5f + length)
                + (lining == null ? 0f : liningHeat * insulation(lining.material()) * cover)
                + (hood == null ? 0f : CurioTuning.CLOAK_HOOD * insulation(hood.material()));
        f.put("heat_kept", Math.min(heatMax, kept) * worn);
        if (fall > 0f)
            f.put("fall_soften", fall * flare * (0.5f + 0.5f * length) * Math.min(1f, cover) * worn);
        f.put("slow", Math.min(CurioTuning.CLOAK_SLOW_MAX, longSlow * length + CurioTuning.CLOAK_SLOW_PER_MU * total));
        // Cloth that takes up water (porous, or fibrous at 0.6) is heavier wet; one that burns carries a flame risk; waxed hide and the like shed rain.
        float absorbs = cloth.material().traits().contains(Material.Trait.POROUS) ? 1f : cloth.material().traits().contains(Material.Trait.FIBROUS) ? 0.6f : 0f;
        f.put("wet_weight", CurioTuning.CLOAK_WET * (0.5f + length) * absorbs);
        f.put("flame_risk", cloth.material().traits().contains(Material.Trait.FLAMMABLE) ? 1f : 0f);
    }

    /** 1 for a material that passes no heat, one half at the reference lining's conductivity; one that states none is taken as the reference. */
    private static float insulation(Material m) {
        float conducts = m.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(ModularTuning.LINING_REF_CONDUCTIVITY);
        return ModularTuning.LINING_REF_CONDUCTIVITY / (ModularTuning.LINING_REF_CONDUCTIVITY + conducts);
    }

    private static float toughness(Material m) {
        return m.mechanical().toughness().map(t -> t.value()).orElse(0f);
    }

    /** One part as a curio reads it: its socket's name, its view and its material. */
    private record Made(String name, GearBake.View view, Material material) {
        float axis(String name) {
            return view.axis(name);
        }

        /** Where the axis sits between its least and most, 0 to 1. */
        float share(String name) {
            var a = view.axes().get(name);
            return a == null || a.max() <= a.min() ? 0f : (view.axis(name) - a.min()) / (a.max() - a.min());
        }

        float param(String name, float fallback) {
            return view.param(name, fallback);
        }

        String shape() {
            return view.variant().map(GearPart.Variant::name).orElse("");
        }

        float kept() {
            return GearBake.number(view.shape(), "mass", 1f) * view.fill().built();
        }
    }

    private static Made named(List<Placed> placed, Map<ResourceLocation, Material> table, String name) {
        for (Placed p : placed)
            if (p.name().equals(name))
                return new Made(p.name(), p.view(), p.body(table));
        return null;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign.Part;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.modular.item.ModularRespirator;
import io.github.soundgoodizerfan.feedback.modular.item.ModularTelescope;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBed;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;

import net.minecraft.resources.ResourceLocation;

/**
 * Which parts a figure comes from, for the tooltip's "why" (philosophy 10: a figure shown with its
 * cause). It mirrors {@link ModularBake}, which stays the one place the arithmetic lives: where the
 * bake reads the wearing edge, this names it; where the bake sums every part's mass, this names the
 * heaviest. Silent Gear's tooltip shows a stat with its reason the same way (idea only, spec 9).
 * Nothing here reads an item id: a part is found by its role, a weakest or heaviest by the
 * material's own figures.
 */
public final class ModularCause {

    private ModularCause() {
    }

    /** The parts {@code fig} is down to, in the design's order; empty if it is not down to any one. */
    public static List<Part> of(Fig fig, ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials) {
        List<Part> out = new ArrayList<>();
        boolean bow = type.family() == ModularType.Family.BOW || type.family() == ModularType.Family.CROSSBOW;
        boolean air = type.family() == ModularType.Family.AIR_GUN || type.family() == ModularType.Family.ELECTRIC_GUN;
        for (Part p : design.parts()) {
            ModularType.Role role = type.roles().get(p.role());
            if (role == null)
                continue;
            boolean wearing = p.role().equals(type.wearRole()) || role.set();
            boolean named = switch (fig) {
                case HARDNESS, EDGE_TOUGHNESS, BITE, DURABILITY, ARMOUR_TOUGHNESS, CAPACITY -> wearing || (fig == Fig.DURABILITY && role.striker())
                        // fittings whose own metal moves it: a pauldron, a poleyn, a shield's rim, strap and boss, a pack's liner, bracket and bay
                        || (fig == Fig.ARMOUR_TOUGHNESS && ModularBake.fitting(role).equals("pauldron"))
                        || (fig == Fig.DURABILITY && "poleyn boss hard_liner lamp_bracket battery_fitting".contains(ModularBake.fitting(role)))
                        || (fig == Fig.CAPACITY && (role.name().equals("rim") || role.name().equals("strap")));
                case HARDNESS_OFF, EDGE_TOUGHNESS_OFF, DIG_SPEED_OFF -> p.role().equals("J");
                case HARDNESS_THIRD, EDGE_TOUGHNESS_THIRD, DIG_SPEED_THIRD -> p.role().equals("K");
                case DURABILITY_B -> p.role().equals("J");
                case DURABILITY_C -> p.role().equals("K");
                case ARMOUR -> type.family() == ModularType.Family.GLOVE ? p.role().equals(ModularGlove.PLATE) || role.name().equals("cuff") || role.name().equals("wrist_cuff") || role.name().equals("lining")
                        || role.name().equals("finger_plates") || role.name().equals("palm_boss")
                        : wearing || role.name().equals("underlayer") || role.name().equals("battery_bay") || role.name().equals("view")
                        || role.params().getOrDefault("armour_share", 0f) > 0f;
                case PIERCE_RESIST -> p.role().equals(type.wearRole()) || ModularBake.fitting(role).equals("collar") || role.name().equals("view");
                case FIRE_CONDUCT -> p.role().equals(type.wearRole()) || role.name().equals("fire_patch");
                case SEAL, REACTOR -> p.role().equals(type.wearRole());
                case KNOCKBACK_RESISTANCE -> p.role().equals(type.wearRole()) || role.name().equals("spurs") || ModularBake.fitting(role).equals("hobnails");
                case CORROSION -> p.role().equals(type.wearRole());
                case REACH -> role.rod();
                case DAMAGE, DIG_SPEED -> wearing || p.equals(heaviest(design, type, materials));
                case MASS, SLOW, BALANCE, SWING, ATTACK_SPEED, IMPACT -> p.equals(heaviest(design, type, materials));
                // a gun's: the barrel's metal and bore set what the chamber holds and how the bullet leaves; the round and the
                // charge set the rest, and no part is down to them
                case CHAMBER_RATING, MUZZLE_SPEED, MUZZLE_ENERGY, SPREAD -> p.role().equals("B");
                case KICK -> p.role().equals("G") || p.role().equals("R");
                case CYCLE -> p.role().equals("A") || p.role().equals("K");
                case REPORT, HEAT_FACTOR, SHED_FACTOR -> "MNQVH".contains(p.role());
                case FITTING_WEAR, FITTING_LIMIT -> "MNQVHZ".contains(p.role());
                case BRACE_KICK, BRACE_SPREAD, FOLDED_BRACE_KICK, FOLDED_BRACE_SPREAD -> p.role().equals("i") || p.role().equals("I");
                case PEAK_PRESSURE, BULLET_MASS, IMPULSE, OVERPRESSURE -> false;
                // a charge's: the filler's blend sets the burn, the casing holds it in
                case BLAST -> p.role().equals(type.wearRole()) || "FG".contains(p.role());
                case BURNED, PACKED -> "FG".contains(p.role());
                // a head's: its one part
                case STRIKE_ST -> true;
                // a glove's: the metacarpal plate punches, guards and weighs; the body and lining only pad
                // a backpack's: the strap carries it, the shell holds it
                case CARRY -> ModularBackpack.CARRY_ROLES.contains(p.role()) || p.role().equals(ModularBackpack.PAD) || p.role().equals(ModularBackpack.BUCKLE);
                case SLOTS, POINTS -> p.role().equals(ModularBackpack.SHELL) || p.role().equals(ModularBackpack.FRAME);
                case STORES -> ModularBackpack.STORE_ROLES.contains(p.role());
                case SUIT_LOSS -> role.name().equals("upgrade") || role.name().startsWith("upgrade_");
                case SUIT_GAUGE -> role.name().equals("gauge");
                case SUIT_SENSE -> role.name().equals("upgrade") || role.name().startsWith("upgrade_") || role.name().equals("thermal_sensor");
                case SUIT_BAY -> role.name().equals("battery_bay");
                case SUIT_ATT_1, SUIT_ATT_2, SUIT_ATT_3, SUIT_ATT_4, SUIT_POW_1, SUIT_POW_2, SUIT_POW_3, SUIT_POW_4,
                        SUIT_ARG_1, SUIT_ARG_2, SUIT_ARG_3, SUIT_ARG_4, SUIT_SUP_1, SUIT_SUP_2, SUIT_SUP_3, SUIT_SUP_4,
                        SUIT_WIR_1, SUIT_WIR_2, SUIT_WIR_3, SUIT_WIR_4, SUIT_XTR_1, SUIT_XTR_2, SUIT_XTR_3, SUIT_XTR_4 ->
                        role.name().equals("upgrade") || role.name().startsWith("upgrade_") || role.name().startsWith("module_") || role.name().equals("wiring");
                case SUIT_SLOTS -> p.role().equals(type.wearRole());
                case PLATE_POW, PLATE_ARG, PLATE_BIAS, PLATE_MASS -> role.name().equals("module_plating");
                case HEAT_POW, HEAT_ARG -> role.name().equals("module_thermal");
                case SPRING_POW, SPRING_ARG -> role.name().equals("module_spring");
                case TREAD_POW, TREAD_ARG -> role.name().equals("module_tread");
                case BED_POW, BED_ARG -> role.name().equals("filter");
                case CLIP, CLIP_FINE -> p.role().equals("B");
                // the head sets the point and the edge; the haft behind it sets how well it thrusts
                case STAB_FIT, SWING_FIT, HEAD_MASS, FACE_AREA, BENCH_KNIFE, BENCH_HAMMER -> p.role().equals(type.wearRole()) || (fig == Fig.STAB_FIT && role.rod());
                case COMFORT, WARMTH -> p.role().equals(ModularBed.MATTRESS) || p.role().equals(ModularBed.FRAME);
                case FIST -> p.role().equals(ModularGlove.PLATE) || role.name().equals("knuckle_plates") || role.name().equals("forearm_spike");
                case SWING_DRAG -> p.role().equals(ModularGlove.PLATE) || role.name().equals("bracer_shell") || role.name().equals("cuff") || role.name().equals("wrist_cuff");
                // a glove's hold is the body's and the lining's; its padding is the lining's, the plate's weight takes it back
                case GRIP -> (type.family() == ModularType.Family.GLOVE ? p.role().equals(ModularGlove.BODY) : p.role().equals(type.wearRole()))
                        || role.name().equals("lining") || role.name().equals("finger_plates");
                case PAD -> role.name().equals("lining") || p.role().equals(ModularGlove.PLATE) || role.name().equals("cuff");
                case ATTUNE -> p.role().equals(ModularGlove.PLATE);
                case HEAT_LEAK -> type.family() == ModularType.Family.GLOVE ? p.role().equals(ModularGlove.BODY) : p.role().equals(type.wearRole());
                // a curio's: the part that makes it, and the ones named for what they add
                case PARRY_WINDOW, WEAPON_JOINT -> role.name().equals("bracer_shell");
                case ROLL_DISTANCE, ROLL_DODGE -> role.name().equals("waist_buckle");
                case ROLL_RECOVERY, SNEAK_SLOW -> role.name().equals("waist_band") || role.name().equals("bracer_shell");
                case CARRIED_MASS, WATER_DRAG -> role.name().equals("backplate_slab");
                case WET_WEIGHT, FLAME_RISK -> role.name().equals("cloak_cloth") || role.name().equals("cowl_cloth") || role.name().equals("overgarment_cloth");
                case SPLASH_GUARD -> role.name().equals("mask_shell");
                case AREA_REACH, AREA_HEIGHT -> role.name().equals("pendant_chain");
                case QUIVER_DRAW -> role.name().equals("quiver_case");
                case HEAT_KEPT, FALL_SOFTEN -> role.name().equals("cloak_cloth") || role.name().equals("cloak_lining") || role.name().equals("cloak_hood")
                        || role.name().equals("cowl_cloth") || role.name().equals("cowl_lining")
                        || role.name().equals("overgarment_cloth") || role.name().equals("overgarment_lining")
                        || role.name().equals("scarf_cloth") || role.name().equals("mask_shell");
                case FUME_CUT -> role.name().equals("scarf_cloth");
                case QUIVER_SLOTS -> role.name().equals("quiver_case");
                case GLARE_CUT -> role.name().equals("spectacle_lens");
                case BREATH_FLOOR, FILTER_LIFE, BREATH_DRAG -> p.role().equals(ModularRespirator.FILTER);
                case AIR_CAPACITY -> p.role().equals(ModularRespirator.CYLINDER);
                case MAGNIFICATION, TELESCOPE_BLUR -> !p.role().equals(ModularTelescope.TUBE);
                case TUBE_EXPANSION -> p.role().equals(ModularTelescope.TUBE);
                // a dish's: the foods make the meal and carry its hazards, the container sets how much it holds
                case HUNGER, SATURATION, PATHOGEN, TOXIN, CHARRED, FAT, FIBRE -> !p.role().equals(type.primary()) || p.kind().isEmpty();
                case LITRES -> p.role().equals(type.primary());
                // a dish's profile is read live off the whole dish, no one part is down to it
                case DISH_COOK, DISH_MOISTURE, DISH_SALT, DISH_SMOKE, DISH_FRESH, DISH_WARMTH, SHARE_MEAT, SHARE_SEAFOOD, SHARE_PLANT, SHARE_STARCH,
                        CUISINE_ITALIAN, CUISINE_EAST_ASIAN, CUISINE_MEXICAN, CUISINE_EASTERN_EUROPEAN -> false;
                // a spring gun's: the spring stores it, the barrel and bore hand it on, the receiver is what the spring is rated against
                case SPRING_ENERGY -> role.name().equals(LauncherSpec.SPRING);
                case AIR_EFFICIENCY -> role.name().equals(LauncherSpec.BARREL);
                case SHOT_ENERGY -> role.name().equals(ElectricGunSpec.SEAT);
                // a caster's: the tank's walls hold the pressure and the room, the nozzle's bore (and a pump's head) set the stream
                case CASTER_CAPACITY, CASTER_RATING -> role.name().equals(CasterSpec.TANK);
                case CASTER_RESIST -> role.name().equals(CasterSpec.TANK) || role.name().equals(CasterSpec.VALVE) || role.name().equals(CasterSpec.NOZZLE);
                case CASTER_SERVICE -> role.name().equals(CasterSpec.TANK);
                case CASTER_PUMP_LOAD, CASTER_DRIVE -> role.name().equals(CasterSpec.DRIVE) || role.name().equals(CasterSpec.TANK);
                case CASTER_HEAD, CASTER_REACH, CASTER_FLOW -> role.name().equals(CasterSpec.NOZZLE) || role.name().equals(CasterSpec.DRIVE);
                case JOINT, DRAW, VELOCITY -> air
                        ? (fig == Fig.JOINT ? role.name().equals(LauncherSpec.RECEIVER) || role.name().equals(LauncherSpec.SPRING)
                        : fig == Fig.DRAW ? role.name().equals(LauncherSpec.SPRING)
                        : !role.name().equals(LauncherSpec.RECEIVER))
                        : bow
                        ? role.name().equals("string") || role.name().equals("limbs") || role.name().equals("prod")
                        : role.name().equals("binding") || p.equals(weakest(design, type, materials));
            };
            if (named)
                out.add(p);
        }
        return out;
    }

    /** The part with the most mass: what sets how the piece swings. */
    private static Part heaviest(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials) {
        Part best = null;
        float most = -1;
        for (Part p : design.parts()) {
            Material m = materials.get(p.material());
            ModularType.Role role = type.roles().get(p.role());
            if (m == null || role == null)
                continue;
            float mass = ModularBake.mass(role, p, m);
            if (mass > most) {
                most = mass;
                best = p;
            }
        }
        return best;
    }

    /** Of the handle and the wearing part, the one with the least strength: what the joint gives at. */
    private static Part weakest(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials) {
        Part best = null;
        float least = Float.MAX_VALUE;
        for (Part p : design.parts()) {
            Material m = materials.get(p.material());
            ModularType.Role role = type.roles().get(p.role());
            if (m == null || role == null || !(role.rod() || p.role().equals(type.wearRole())))
                continue;
            float strength = ModularBake.strength(m);
            if (strength < least) {
                least = strength;
                best = p;
            }
        }
        return best;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.modular.item.ModularRespirator;
import io.github.soundgoodizerfan.feedback.modular.item.ModularTelescope;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBed;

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

    /** The parts {@code fig} is down to, in the build's order; empty if it is not down to any one. */
    public static List<GearBuild.Fill> of(Fig fig, GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        List<GearBuild.Fill> out = new ArrayList<>();
        boolean bow = type.behaviour().equals("bow") || type.behaviour().equals("crossbow");
        boolean air = type.sockets().containsKey(LauncherSpec.SPRING);
        boolean glove = type.behaviour().equals("glove");
        String wear = type.wearing();
        GearBuild.Fill heavy = null, weak = null;
        if (fig == Fig.DAMAGE || fig == Fig.DIG_SPEED || fig == Fig.MASS || fig == Fig.SLOW || fig == Fig.BALANCE || fig == Fig.SWING || fig == Fig.ATTACK_SPEED
                || fig == Fig.IMPACT)
            heavy = heaviest(design, type, materials);
        if (fig == Fig.JOINT || fig == Fig.DRAW || fig == Fig.VELOCITY)
            weak = weakest(design, type, materials);
        for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet()) {
            GearType.Socket socket = type.sockets().get(e.getKey());
            if (socket == null)
                continue;
            String s = e.getKey();
            boolean rod = rod(socket);
            boolean striker = type.heads().contains(s);
            boolean set = GearBake.carry(socket.carry()).has("set");
            boolean wearing = s.equals(wear) || set;
            for (GearBuild.Fill p : e.getValue()) {
                boolean named = switch (fig) {
                    case HARDNESS, EDGE_TOUGHNESS, BITE, DURABILITY, ARMOUR_TOUGHNESS, CAPACITY -> wearing || (fig == Fig.DURABILITY && striker)
                            // fittings whose own metal moves it: a pauldron, a poleyn, a shield's rim, strap and boss, a pack's liner, bracket and bay
                            || (fig == Fig.ARMOUR_TOUGHNESS && ModularBake.fitting(s).equals("pauldron"))
                            || (fig == Fig.DURABILITY && "poleyn boss hard_liner lamp_bracket battery_fitting".contains(ModularBake.fitting(s)))
                            || (fig == Fig.CAPACITY && (s.equals("rim") || s.equals("strap")));
                    case HARDNESS_OFF, EDGE_TOUGHNESS_OFF, DIG_SPEED_OFF -> s.equals(face(type, 1));
                    case HARDNESS_THIRD, EDGE_TOUGHNESS_THIRD, DIG_SPEED_THIRD -> s.equals(face(type, 2));
                    case DURABILITY_B -> s.equals(face(type, 1));
                    case DURABILITY_C -> s.equals(face(type, 2));
                    case ARMOUR -> glove ? s.equals(ModularGlove.PLATE) || s.equals("cuff") || s.equals("wrist_cuff") || s.equals("lining")
                            || s.equals("finger_plates") || s.equals("palm_boss")
                            : wearing || s.equals("underlayer") || s.equals("battery_bay") || s.equals("view")
                            || ModularBake.param(type, p, "armour_share", 0f) > 0f;
                    case PIERCE_RESIST -> s.equals(wear) || ModularBake.fitting(s).equals("collar") || s.equals("view");
                    case FIRE_CONDUCT -> s.equals(wear) || s.equals("fire_patch");
                    case SEAL, REACTOR -> s.equals(wear);
                    case KNOCKBACK_RESISTANCE -> s.equals(wear) || s.equals("spurs") || ModularBake.fitting(s).equals("hobnails");
                    case CORROSION -> s.equals(wear);
                    case REACH -> rod;
                    case DAMAGE, DIG_SPEED -> wearing || p == heavy;
                    case MASS, SLOW, BALANCE, SWING, ATTACK_SPEED, IMPACT -> p == heavy;
                    // a gun's: the barrel's metal and bore set what the chamber holds and how the bullet leaves; the round and the
                    // charge set the rest, and no part is down to them
                    case CHAMBER_RATING, MUZZLE_SPEED, MUZZLE_ENERGY, SPREAD -> s.equals("barrel");
                    case KICK -> s.equals("grip") || s.equals("receiver");
                    case CYCLE -> s.equals("A") || s.equals(face(type, 2));
                    case REPORT, HEAT_FACTOR, SHED_FACTOR -> List.of("suppressor", "muzzle_brake", "eddy_sleeve", "vent", "shroud").contains(s);
                    case FITTING_WEAR, FITTING_LIMIT -> List.of("suppressor", "muzzle_brake", "eddy_sleeve", "vent", "shroud", "thermal_sleeve").contains(s);
                    case BRACE_KICK, BRACE_SPREAD, FOLDED_BRACE_KICK, FOLDED_BRACE_SPREAD -> s.equals("stock") || s.equals("bipod");
                    case PEAK_PRESSURE, BULLET_MASS, IMPULSE, OVERPRESSURE -> false;
                    // a charge's: the filler's blend sets the burn, the casing holds it in
                    case BLAST -> s.equals(wear) || (s.equals("filler") || s.equals("filler_b"));
                    case BURNED, PACKED -> (s.equals("filler") || s.equals("filler_b"));
                    // a head's: its one part
                    case STRIKE_ST -> true;
                    // a glove's: the metacarpal plate punches, guards and weighs; the body and lining only pad
                    // a backpack's: the strap carries it, the shell holds it
                    case CARRY -> ModularBackpack.CARRY_ROLES.contains(s) || s.equals(ModularBackpack.PAD) || s.equals(ModularBackpack.BUCKLE);
                    case SLOTS, POINTS -> s.equals(ModularBackpack.SHELL) || s.equals(ModularBackpack.FRAME);
                    case STORES -> ModularBackpack.STORE_ROLES.contains(s);
                    case SUIT_LOSS -> s.equals("upgrade") || s.startsWith("upgrade_");
                    case SUIT_GAUGE -> s.equals("gauge");
                    case SUIT_SENSE -> s.equals("upgrade") || s.startsWith("upgrade_") || s.equals("thermal_sensor");
                    case SUIT_BAY -> s.equals("battery_bay");
                    case SUIT_ATT_1, SUIT_ATT_2, SUIT_ATT_3, SUIT_ATT_4, SUIT_POW_1, SUIT_POW_2, SUIT_POW_3, SUIT_POW_4,
                            SUIT_ARG_1, SUIT_ARG_2, SUIT_ARG_3, SUIT_ARG_4, SUIT_SUP_1, SUIT_SUP_2, SUIT_SUP_3, SUIT_SUP_4,
                            SUIT_WIR_1, SUIT_WIR_2, SUIT_WIR_3, SUIT_WIR_4, SUIT_XTR_1, SUIT_XTR_2, SUIT_XTR_3, SUIT_XTR_4 ->
                            s.equals("upgrade") || s.startsWith("upgrade_") || s.startsWith("module_") || s.equals("wiring");
                    case SUIT_SLOTS -> s.equals(wear);
                    case PLATE_POW, PLATE_ARG, PLATE_BIAS, PLATE_MASS -> s.equals("module_plating");
                    case HEAT_POW, HEAT_ARG -> s.equals("module_thermal");
                    case SPRING_POW, SPRING_ARG -> s.equals("module_spring");
                    case TREAD_POW, TREAD_ARG -> s.equals("module_tread");
                    case BED_POW, BED_ARG -> s.equals("filter");
                    case CLIP, CLIP_FINE -> s.equals("barrel");
                    case HEAD_MASS, FACE_AREA, BENCH_KNIFE, BENCH_HAMMER -> s.equals(wear);
                    case COMFORT, WARMTH -> s.equals(ModularBed.MATTRESS) || s.equals(ModularBed.FRAME);
                    case FIST -> s.equals(ModularGlove.PLATE) || s.equals("knuckle_plates") || s.equals("forearm_spike");
                    // every part of an arm or hand piece weighs on the swing at its lever
                    case SWING_DRAG -> GearBake.number(GearBake.carry(socket.carry()), "lever", GearBake.number(GearBake.carry(type.carry()), "lever", 0f)) > 0f;
                    // a glove's hold is the body's and the lining's; its padding is the lining's, the plate's weight takes it back
                    case GRIP -> (glove ? s.equals(ModularGlove.BODY) : s.equals(wear))
                            || s.equals("lining") || s.equals("finger_plates");
                    case PAD -> s.equals("lining") || s.equals(ModularGlove.PLATE) || s.equals("cuff");
                    case ATTUNE -> s.equals(ModularGlove.PLATE);
                    case HEAT_LEAK -> glove ? s.equals(ModularGlove.BODY) : s.equals(wear);
                    // a curio's: the part that makes it, and the ones named for what they add
                    case PARRY_WINDOW, WEAPON_JOINT -> s.equals("bracer_shell");
                    case ROLL_DISTANCE, ROLL_DODGE -> s.equals("waist_buckle");
                    case ROLL_RECOVERY, SNEAK_SLOW -> s.equals("waist_band") || s.equals("bracer_shell");
                    case CARRIED_MASS, WATER_DRAG -> s.equals("backplate_slab");
                    case WET_WEIGHT, FLAME_RISK -> s.equals("cloak_cloth") || s.equals("cowl_cloth") || s.equals("overgarment_cloth");
                    case SPLASH_GUARD -> s.equals("mask_shell");
                    case AREA_REACH, AREA_HEIGHT -> s.equals("pendant_chain");
                    case QUIVER_DRAW -> s.equals("quiver_case");
                    case HEAT_KEPT, FALL_SOFTEN -> s.equals("cloak_cloth") || s.equals("cloak_lining") || s.equals("cloak_hood")
                            || s.equals("cowl_cloth") || s.equals("cowl_lining")
                            || s.equals("overgarment_cloth") || s.equals("overgarment_lining")
                            || s.equals("scarf_cloth") || s.equals("mask_shell");
                    case FUME_CUT -> s.equals("scarf_cloth");
                    case QUIVER_SLOTS -> s.equals("quiver_case");
                    case GLARE_CUT -> s.equals("spectacle_lens");
                    case PUNCH_RATING, PUNCH_RETURN, PUNCH_RECOVERY, CHAMBER_PRESSURE, SHOCK_RADIUS, SHOCK_CHARGES, LINE_REACH ->
                            s.equals("bracer_fitting");
                    case BREATH_FLOOR, FILTER_LIFE, BREATH_DRAG -> s.equals(ModularRespirator.FILTER);
                    case AIR_CAPACITY -> s.equals(ModularRespirator.CYLINDER);
                    case MAGNIFICATION, TELESCOPE_BLUR -> !s.equals(ModularTelescope.TUBE);
                    // a dish's: the foods make the meal and carry its hazards, the container sets how much it holds
                    case HUNGER, SATURATION, PATHOGEN, TOXIN, CHARRED, FAT, FIBRE -> !s.equals(type.primary());
                    case LITRES -> s.equals(type.primary());
                    // a dish's profile is read live off the whole dish, no one part is down to it
                    case DISH_COOK, DISH_MOISTURE, DISH_SALT, DISH_SMOKE, DISH_FRESH, DISH_WARMTH, SHARE_MEAT, SHARE_SEAFOOD, SHARE_PLANT, SHARE_STARCH,
                            CUISINE_ITALIAN, CUISINE_EAST_ASIAN, CUISINE_MEXICAN, CUISINE_EASTERN_EUROPEAN -> false;
                    // a spring gun's: the spring stores it, the barrel and bore hand it on, the receiver is what the spring is rated against
                    case SPRING_ENERGY -> s.equals(LauncherSpec.SPRING);
                    case AIR_EFFICIENCY -> s.equals(LauncherSpec.BARREL);
                    case SHOT_ENERGY -> s.equals(ElectricGunSpec.SEAT);
                    // a caster's: the tank's walls hold the pressure and the room, the nozzle's bore (and a pump's head) set the stream
                    case CASTER_CAPACITY, CASTER_RATING -> s.equals(CasterSpec.TANK);
                    case CASTER_RESIST -> s.equals(CasterSpec.TANK) || s.equals(CasterSpec.VALVE) || s.equals(CasterSpec.NOZZLE);
                    case CASTER_SERVICE -> s.equals(CasterSpec.TANK);
                    case CASTER_PUMP_LOAD, CASTER_DRIVE -> s.equals(CasterSpec.DRIVE) || s.equals(CasterSpec.TANK);
                    case CASTER_HEAD, CASTER_REACH, CASTER_FLOW -> s.equals(CasterSpec.NOZZLE) || s.equals(CasterSpec.DRIVE);
                    case JOINT, DRAW, VELOCITY -> air
                            ? (fig == Fig.JOINT ? s.equals(LauncherSpec.RECEIVER) || s.equals(LauncherSpec.SPRING)
                            : fig == Fig.DRAW ? s.equals(LauncherSpec.SPRING)
                            : !s.equals(LauncherSpec.RECEIVER))
                            : bow
                            ? s.equals("string") || s.equals("limbs") || s.equals("prod")
                            : s.equals("binding") || p == weak;
                };
                if (named)
                    out.add(p);
            }
        }
        return out;
    }

    /** The mount socket of the face at this index of the type's heads (0 front), or none. */
    private static String face(GearType type, int index) {
        List<String> heads = type.heads();
        return index < heads.size() ? heads.get(index) : "";
    }

    /** Whether the socket is swung as a rod: the haft, which has a length. */
    private static boolean rod(GearType.Socket socket) {
        return GearBake.number(GearBake.carry(socket.carry()), "length", 0f) > 0f;
    }

    /** The part with the most mass: what sets how the piece swings. */
    private static GearBuild.Fill heaviest(GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        GearBuild.Fill best = null;
        float most = -1;
        GearData data = GearData.known();
        for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet()) {
            GearType.Socket socket = type.sockets().get(e.getKey());
            for (GearBuild.Fill p : e.getValue()) {
                if (socket == null || !p.held().isEmpty() || materials.get(GearBake.main(p, data)) == null)
                    continue;
                float mass = ModularBake.mass(socket, p, materials);
                if (mass > most) {
                    most = mass;
                    best = p;
                }
            }
        }
        return best;
    }

    /** Of the handle and the wearing part, the one with the least strength: what the joint gives at. */
    private static GearBuild.Fill weakest(GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        GearBuild.Fill best = null;
        float least = Float.MAX_VALUE;
        GearData data = GearData.known();
        for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet()) {
            GearType.Socket socket = type.sockets().get(e.getKey());
            for (GearBuild.Fill p : e.getValue()) {
                Material m = p.held().isEmpty() ? materials.get(GearBake.main(p, data)) : null;
                if (socket == null || m == null || !(rod(socket) || e.getKey().equals(type.wearing())))
                    continue;
                float strength = ModularBake.strength(m);
                if (strength < least) {
                    least = strength;
                    best = p;
                }
            }
        }
        return best;
    }
}

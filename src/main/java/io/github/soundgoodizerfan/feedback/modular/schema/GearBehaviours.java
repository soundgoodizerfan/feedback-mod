// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * The bake of the new model, by behaviour: what a build's stats are, by name. Each behaviour is Java shared by every type that names it;
 * the type gives its sockets and numbers, the parts their quantities. The shared start of every behaviour but armour is {@link #base}.
 */
public final class GearBehaviours {

    private GearBehaviours() {
    }

    /** The behaviours {@link #bake} knows. */
    public static final List<String> KNOWN = List.of("swung", "shears", "armour", "bow", "crossbow", "shield", "hand", "respirator",
            "telescope", "backpack", "bed", "head", "robot", "spellbook", "staff", "glove", "accessory", "jewel", "ornament", "held_module", "ranged", "charge",
            "cell", "machine", "element", "tube", "belt", "vessel", "engine", "gearbox", "propeller", "pressure", "block");

    /**
     * The stats of {@code build}, by name; empty when the build is not one its behaviour can make, or its behaviour is not ported.
     * {@code drawing} is a blueprint's prediction, which holds no components: a support a part needs reads at a drawn grade. A thread baking a
     * drawing ({@link io.github.soundgoodizerfan.feedback.modular.bake.ModularBake#drawing()}) bakes one whatever its caller passed.
     */
    public static Map<String, Float> bake(GearBuild build, GearData data, Map<ResourceLocation, Material> table, int step, Edge edge,
                                          boolean drawing) {
        drawing |= io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.drawing();
        GearType type = data.any(build.type());
        if (type == null)
            return Map.of();
        return switch (type.behaviour()) {
            // a dish's figures are its meal: empty with no food in it, so the table refuses an empty bowl
            case GearType.DISH -> io.github.soundgoodizerfan.feedback.modular.prep.DishBake.of(build, data, table).map(d -> {
                Map<String, Float> f = new LinkedHashMap<>();
                f.put("hunger", d.hunger());
                f.put("saturation", d.saturation());
                f.put("pathogen", d.pathogen());
                f.put("toxin", d.toxin());
                f.put("charred", d.charred());
                f.put("fat", d.fat());
                f.put("fibre", d.fibre());
                f.put("litres", d.litres());
                return (Map<String, Float>) f;
            }).orElse(Map.of());
            case "swung", "shears" -> GearSwung.bake(build, data, table, step, edge);
            case "armour" -> GearWorn.bake(build, data, table, step);
            // a powder gun's figures are all its physics' own; a launcher, caster or electric gun (a seat or a tank) wears like any tool too
            case "ranged" -> {
                List<Placed> placed = Placed.all(build, type, data, table);
                if (placed == null)
                    yield Map.of();
                if (io.github.soundgoodizerfan.feedback.weapon.GunKind.POWDER.is(type))
                    yield GearRanged.bake(type, placed, table);
                Map<String, Float> f = new LinkedHashMap<>();
                Base b = base(type, placed, table, step, f);
                yield b != null && GearRanged.spec(build, type, placed, b.worn(), table, f) ? f : Map.of();
            }
            case "charge" -> {
                List<Placed> placed = Placed.all(build, type, data, table);
                yield placed == null ? Map.of() : charge(build, placed, table);
            }
            default -> {
                List<Placed> placed = Placed.all(build, type, data, table);
                Map<String, Float> f = new LinkedHashMap<>();
                Base b = placed == null ? null : base(type, placed, table, step, f);
                if (b == null || !runs(type, build, data, table) || !small(type, placed, b, table, f, drawing))
                    yield Map.of();
                yield f;
            }
        };
    }

    /**
     * The wear of a build: its wearing part, the zone it wears at (its edge with a {@code set} piece, a tip, mixed in) and how worn it is.
     *
     * @param front the wearing part.
     * @param zone  the wear zone, as thick and as flawed as forged.
     * @param worn  {@link ModularTuning#WEAR_FACTOR} at the build's wear step.
     */
    record Base(Placed front, ModularBake.Zone zone, float worn) {
    }

    /**
     * The start every behaviour but armour shares: the wear zone of the wearing part with a set piece (a tip) mixed into it, and the
     * corrosion, durability, hardness and edge toughness it gives. Null when the build has no wearing part.
     */
    static Base base(GearType type, List<Placed> placed, Map<ResourceLocation, Material> table, int step, Map<String, Float> f) {
        Placed front = placed.stream().filter(p -> p.socket().wears()).findFirst().orElse(null);
        if (front == null)
            return null;
        Material body = front.body(table);
        Placed set = placed.stream().filter(p -> p.carry().has("set")).findFirst().orElse(null);
        ModularBake.Zone zone = edge(front, set, table);
        f.put("corrosion", ModularBake.corrosion(body, table));
        f.put("durability", (float) Math.max(1, Math.round(ModularTuning.DURABILITY_K * zone.wear() * wearLitres(type))));
        f.put("hardness", zone.hardness());
        f.put("edge_toughness", zone.toughness());
        return new Base(front, zone, ModularTuning.WEAR_FACTOR[Math.min(step, ModularTuning.WEAR_FACTOR.length - 1)]);
    }

    /** The wear zone of {@code front}: its edge with a {@code set} piece (a tip, or null) mixed in and the stack's coat over it, as thick and as flawed as forged. */
    static ModularBake.Zone edge(Placed front, Placed set, Map<ResourceLocation, Material> table) {
        Material body = front.body(table);
        ModularBake.Zone zone = ModularBake.mix(front.view().edgeZone(table), body, set == null ? null : set.body(table), 1f, ModularTuning.TIP_SHARE);
        return ModularBake.section(ModularBake.coated(zone, body, ModularBake.coat(), table),
                front.view().section() * (set == null ? 1f : set.view().section()), flaw(front));
    }

    /** The flaws {@code p} bakes with: its own and what its attunements add or buy back. */
    static int flaw(Placed p) {
        return Math.max(0, Math.min(ForgeRhythm.MAX_FLAW, p.view().fill().flawed() + p.flawShift()));
    }

    static float wearLitres(GearType type) {
        return GearBake.number(GearBake.carry(type.carry()), "wear_litres", 0.375f);
    }

    static float strike(GearType type) {
        return GearBake.number(GearBake.carry(type.carry()), "strike", 1f);
    }

    /** The part in the type's primary socket, else the wearing part. */
    private static Placed primary(GearType type, List<Placed> placed, Base b) {
        String name = GearBake.carry(type.carry()).has("primary") ? GearBake.carry(type.carry()).get("primary").getAsString() : "";
        Placed p = at(placed, name);
        return p == null ? b.front() : p;
    }

    /** The first part in socket {@code name}, or null. */
    private static Placed at(List<Placed> placed, String name) {
        return placed.stream().filter(p -> p.name().equals(name)).findFirst().orElse(null);
    }

    /** The first part that answers to {@code word}, or null. */
    private static Placed answering(List<Placed> placed, String word) {
        return placed.stream().filter(p -> p.view().part().answers().contains(word)).findFirst().orElse(null);
    }

    /** Whether what the build becomes would work once placed: a machine whose own design refuses the parts is no build. True for a behaviour with no such design. */
    private static boolean runs(GearType type, GearBuild build, GearData data, Map<ResourceLocation, Material> table) {
        return switch (type.behaviour()) {
            case "cell" -> ModularBake.cell(build, data, table).isPresent();
            case "machine" -> ModularBake.machine(build, data, table).isPresent();
            case "block" -> io.github.soundgoodizerfan.feedback.modular.bake.BlockFigures.of(build, data, table).isPresent();
            case "pressure" -> ModularBake.tank(build, data, table).isPresent();
            case "element" -> io.github.soundgoodizerfan.feedback.modular.bake.ElementDesign.of(build, data, table).isPresent();
            case "tube" -> io.github.soundgoodizerfan.feedback.modular.bake.TubeDesign.of(build, data, table).isPresent();
            case "belt" -> ModularBake.belt(build, data, table).isPresent();
            case "vessel" -> ModularBake.xpStore(build, data, table, null).isPresent();
            case "engine" -> ModularBake.engine(build, data, table).isPresent();
            case "gearbox" -> ModularBake.gearbox(build, data, table).isPresent();
            case "propeller" -> ModularBake.propeller(build, data, table).isPresent();
            default -> true;
        };
    }

    /** The behaviours with no more than a few lines of physics each. False when the build is refused. */
    private static boolean small(GearType type, List<Placed> placed, Base b, Map<ResourceLocation, Material> table, Map<String, Float> f,
                                 boolean drawing) {
        float total = 0;
        for (Placed p : placed)
            total += p.view().mass(p.socket(), table);
        f.put("mass", total);
        float worn = b.worn();
        switch (type.behaviour()) {
            case "bow", "crossbow" -> bow(placed, b, total, table, f, type);
            case "shield" -> {
                float held = 1f, boss = 0;
                for (Placed p : placed) {
                    // A stiff rim keeps the face from dishing, a strong strap keeps it on the arm, a boss soaks the blows' centre.
                    switch (p.name()) {
                        case "rim" -> held *= 1f + ModularTuning.RIM_STRENGTH_CAPACITY * ModularBake.strong(p.body(table));
                        case "strap" -> held *= 1f + ModularTuning.STRAP_STRENGTH_CAPACITY * ModularBake.strong(p.body(table));
                        case "boss" -> boss = held(ModularBake.competence(p.body(table)));
                        default -> { }
                    }
                    GearBake.View v = p.view();
                    held *= v.axes().containsKey("rim_width") ? 1f + ModularTuning.RIM_CAPACITY_PER_WIDTH * (v.axis("rim_width") - 1f) : v.param("capacity_mult", 1f);
                    // a part may state its own multiple (a boss is a weak spot, a strap carries the weight)
                    held *= v.part().params().getOrDefault("capacity_mult", 1f);
                }
                f.put("capacity", (ModularTuning.SHIELD_BASE_CAPACITY + b.zone().bite() * worn) * held);
                f.put("durability", (float) Math.max(1, Math.round(f.get("durability") * (1f + ModularTuning.BOSS_DURABILITY * boss))));
            }
            case "hand" -> {
                // The handle is the weak link of a hand tool: its yield strength against wood's moves the tool's life.
                for (Placed p : placed)
                    if (p != b.front()) {
                        float life = Math.max(1f - ModularTuning.HANDLE_LIFE_SPAN, Math.min(1f + ModularTuning.HANDLE_LIFE_SPAN,
                                1f - ModularTuning.HANDLE_LIFE_SPAN + ModularTuning.HANDLE_LIFE_SPAN * ModularBake.strength(p.body(table)) / ModularTuning.HANDLE_REF_YIELD));
                        f.put("durability", (float) Math.max(1, Math.round(f.get("durability") * life)));
                    }
                // A heavier, harder, tougher head lands a harder blow; a worn one has lost some of it.
                f.put("strike_st", ModularTuning.HAND_ST_PER_MU_COMPETENCE * total * b.zone().wear() * worn * strike(type)
                        * primary(type, placed, b).view().strike());
            }
            case "respirator" -> {
                // a cylinder needs no floor, so a mask without a filter bakes none; only a filter sets one
                f.put("durability", (float) ModularTuning.RESPIRATOR_BASE_DURABILITY);
                GearWorn.respire(f, placed, worn, table);
                if (answering(placed, "filter_cartridge") != null)
                    // One point of wear a second of thin air breathed through it: the bed is the life.
                    f.put("durability", (float) Math.max(1, Math.round(f.get("filter_life") / 20f)));
            }
            case "telescope" -> telescope(placed, table, f);
            case "backpack" -> {
                return backpack(placed, worn, table, f);
            }
            case "bed" -> bed(placed, worn, table, f);
            case "accessory", "jewel", "ornament" -> {
                return GearCurio.bake(type, placed, table, f, worn);
            }
            case "held_module" -> {
                return GearModule.bake(placed, table, f, drawing);
            }
            case "glove" -> {
                return glove(type, placed, worn, table, f);
            }
            case "head" -> {
                // The type's scale sets what a blow of the head's stock is worth to its machine, a variant's strike trades it, and the
                // head's axes move it as its `axis_exp` says (a wider roll carries more, a wider die bore leaves a thinner wall).
                GearBake.View v = b.front().view();
                float axisShare = 1f, axisExp = v.part().params().getOrDefault("axis_exp", 0f);
                if (axisExp != 0f)
                    for (Map.Entry<String, GearAxis> a : v.axes().entrySet())
                        axisShare *= (float) Math.pow(v.axis(a.getKey()) / a.getValue().def(), axisExp);
                f.put("strike_st", ModularTuning.HEAD_ST_PER_MU_COMPETENCE * total * b.zone().wear() * strike(type) * v.strike() * axisShare);
            }
            // An engine, gearbox or propeller weighs what its design weighs, one formula each, so the bar and the vehicle carry the same number.
            case "engine" -> {
                Placed block = at(placed, "engine_block"), pistons = at(placed, "pistons"), crank = at(placed, "crankshaft"),
                        head = at(placed, "cylinder_head");
                f.put("mass", io.github.soundgoodizerfan.feedback.vehicle.engine.EngineDesign.massMu(Math.round(pistons.view().param("cylinders", 4f)),
                        Math.round(pistons.view().axis("bore")), Math.round(crank.view().axis("stroke")),
                        meanDensity(table, block, crank, head), block.view().param("mass", 1f)));
            }
            case "propeller" -> {
                Placed hub = at(placed, "prop_hub"), blades = at(placed, "prop_blades");
                int count = Math.round(hub.view().param("blades", 3f));
                f.put("mass", io.github.soundgoodizerfan.feedback.vehicle.air.PropDesign.massMu(count, Math.round(blades.view().axis("diameter")),
                        meanDensity(table, hub, blades), 1f + ModularTuning.PROP_HUB_MASS_PER_BLADE * (count - ModularTuning.PROP_HUB_MASS_REF_BLADES)));
            }
            case "gearbox" -> {
                Placed gears = at(placed, "gear_set"), synchro = at(placed, "synchro"), box = at(placed, "gearbox_case");
                f.put("mass", io.github.soundgoodizerfan.feedback.vehicle.transmission.TransmissionDesign.massMu(Math.round(gears.view().param("gears", 4f)),
                        meanDensity(table, gears, synchro, box), synchro.view().param("mass", 1f) * box.view().param("mass", 1f)));
            }
            default -> { }
        }
        return true;
    }

    /**
     * A charge: its filler a blend of propellants by count, its casing holding the gas, read by {@link io.github.soundgoodizerfan.feedback.weapon.Blast}.
     * Empty when the filler is no propellant or more than a charge holds, so the bench refuses a charge of sugar.
     */
    private static Map<String, Float> charge(GearBuild build, List<Placed> placed, Map<ResourceLocation, Material> table) {
        List<io.github.soundgoodizerfan.feedback.weapon.Blast.Piece> pieces = new java.util.ArrayList<>();
        List<io.github.soundgoodizerfan.feedback.weapon.Cartridge.Charge> filler = new java.util.ArrayList<>();
        float mass = 0;
        for (Placed p : placed) {
            GearBake.View v = p.view();
            String job = p.socket().wears() ? io.github.soundgoodizerfan.feedback.weapon.Blast.CASING
                    : switch (p.name()) {
                        case "fuse", "primer", "payload" -> p.name();
                        default -> io.github.soundgoodizerfan.feedback.weapon.Blast.FILLER;
                    };
            ResourceLocation material = GearBake.material(v.part(), v.fill(), v.part().materials().keySet().iterator().next());
            pieces.add(new io.github.soundgoodizerfan.feedback.weapon.Blast.Piece(job, material, v.fill().count(),
                    v.variant().map(GearPart.Variant::params).orElse(Map.of()), v.axes().containsKey("scoring") ? v.axis("scoring") : 50f,
                    v.param("ticks", (float) io.github.soundgoodizerfan.feedback.weapon.GunTuning.DEMO_FUSE_TICKS)));
            if (job.equals(io.github.soundgoodizerfan.feedback.weapon.Blast.FILLER))
                filler.add(new io.github.soundgoodizerfan.feedback.weapon.Cartridge.Charge(material, v.fill().count()));
            mass += v.mass(p.socket(), table);
        }
        var read = io.github.soundgoodizerfan.feedback.weapon.Blast.read(pieces,
                io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.attunements(build), table);
        var blend = io.github.soundgoodizerfan.feedback.weapon.Cartridge.Blend.of(table, filler);
        if (read.isEmpty() || blend.isEmpty() || blend.get().total() > io.github.soundgoodizerfan.feedback.weapon.GunTuning.DEMO_FILLER_MAX)
            return Map.of();
        Map<String, Float> f = new LinkedHashMap<>();
        f.put("blast", read.get().power());
        f.put("burned", blend.get().burned());
        f.put("packed", (float) blend.get().total());
        f.put("mass", mass);
        return f;
    }

    /** The density of {@code parts} together, each by its stock cells. */
    private static float meanDensity(Map<ResourceLocation, Material> table, Placed... parts) {
        float have = 0, cells = 0;
        for (Placed p : parts) {
            int c = p.view().stock();
            have += c * GearBake.density(p.view().part(), p.view().fill(), table);
            cells += c;
        }
        return cells == 0 ? 0f : have / cells;
    }

    private static void bow(List<Placed> placed, Base b, float total, Map<ResourceLocation, Material> table, Map<String, Float> f, GearType type) {
        float drive = 0, string = 0, bind = 0, drag = 0, limbMass = 0;
        for (Placed p : placed) {
            Material m = p.body(table);
            if (p.name().equals("limbs") || p.name().equals("prod"))
                limbMass += p.view().mass(p.socket(), table);
            switch (p.name()) {
                case "binding" -> bind = ModularBake.strong(m);
                case "magazine" -> drag = ModularBake.friction(m);
                case "string" -> string = ModularBake.strength(m);
                // A laminated limb (a bone back on a wood core) is as stiff as its layers together, each by its share.
                case "limbs", "prod" -> drive = blend(p, table);
                default -> { }
            }
        }
        float held = Math.min(drive, ModularTuning.STRING_SHARE * string);
        float ratio = held / ModularTuning.DRAW_REFERENCE_STRENGTH;
        float limbDrag = (float) Math.sqrt((1f + ModularTuning.LIMB_MASS_SHARE) / (1f + ModularTuning.LIMB_MASS_SHARE * limbMass / ModularTuning.LIMB_REF_MU));
        f.put("velocity", net.minecraft.util.Mth.clamp((float) Math.pow(ratio, ModularTuning.VELOCITY_EXPONENT) * limbDrag * b.worn(), ModularTuning.VELOCITY_MIN, ModularTuning.VELOCITY_MAX));
        f.put("draw", net.minecraft.util.Mth.clamp(ModularTuning.DRAW_REFERENCE_TICKS * (float) Math.sqrt(ratio), ModularTuning.DRAW_MIN_TICKS, ModularTuning.DRAW_MAX_TICKS)
                * (1f + ModularTuning.MAGAZINE_DRAW_PER_FRICTION * drag));
        // A binding that holds the limbs to the riser takes load off the joint; a strong one takes more.
        f.put("joint", string > 0 ? drive / (ModularTuning.STRING_SHARE * string) * (1f - ModularTuning.BINDING_JOINT_RELIEF * bind) : 0f);
        // A crossbow wears at its lock and at its prod: each metal's wear takes its share of the life.
        Placed prod = at(placed, "prod");
        if (prod != null)
            f.put("durability", (float) Math.max(1, Math.round(net.minecraft.util.Mth.lerp(ModularTuning.PROD_DURABILITY_SHARE, f.get("durability"),
                    ModularTuning.DURABILITY_K * ModularBake.zone(prod.body(table), null, 1f, 1f).wear() * wearLitres(type)))));
    }

    /** A figure of a part read across its materials, each by its share (strength, for a laminated limb). */
    private static float blend(Placed p, Map<ResourceLocation, Material> table) {
        GearPart part = p.view().part();
        if (part.materials().size() < 2)
            return ModularBake.strength(p.body(table));
        float total = 0f, sum = 0f;
        for (GearPart.Material m : part.materials().values())
            total += m.share();
        for (Map.Entry<String, GearPart.Material> m : part.materials().entrySet()) {
            Material mat = table.get(GearBake.material(part, p.view().fill(), m.getKey()));
            sum += m.getValue().share() / total * ModularBake.strength(mat == null ? p.body(table) : mat);
        }
        return sum;
    }

    private static void telescope(List<Placed> placed, Map<ResourceLocation, Material> table, Map<String, Float> f) {
        f.put("durability", ModularTuning.TELESCOPE_BASE_DURABILITY);
        Placed objective = at(placed, "objective_lens"), eyepiece = at(placed, "eyepiece_lens");
        if (objective == null || eyepiece == null)
            return;
        // The objective sets the power; the eyepiece and tube are fixed. More power is softer, and a lens that bends light more
        // (higher refractive index) holds a sharp view at a higher power: blur = power / (SHARP_POWER_PER_BEND * (n - 1)).
        float power = Math.max(1f, objective.view().axis("magnification"));
        f.put("magnification", power);
        float n = objective.body(table).get(MaterialFacets.REFRACTIVE_INDEX).orElse(1.5f);
        f.put("telescope_blur", Math.min(ModularTuning.TELESCOPE_BLUR_MAX, power / (ModularTuning.TELESCOPE_SHARP_POWER_PER_BEND * Math.max(0.05f, n - 1f))));
    }

    /** Fittings each take mounting points from the shell; how many items each store holds. */
    private static final Map<String, Integer> STORES = Map.of("holster", 1, "bottle_loops", 3, "lashing", 1, "bandolier", 3,
            "lamp_bracket", 1, "battery_fitting", 1);

    private static boolean backpack(List<Placed> placed, float worn, Map<ResourceLocation, Material> table, Map<String, Float> f) {
        Placed shell = at(placed, "shell"), frame = at(placed, "pack_frame"), belt = at(placed, "hip_belt");
        float capacity = shell == null ? ModularTuning.PACK_REF_CELLS[1] : shell.view().stock();
        f.put("slots", (float) Math.round(ModularBake.interp(capacity, ModularTuning.PACK_REF_CELLS, ModularTuning.PACK_REF_SLOTS)));
        // Fittings take mounting points from the shell (and the frame, which gives more); a hip belt hangs from a frame.
        int budget = Math.round(ModularBake.interp(capacity, ModularTuning.PACK_REF_CELLS, ModularTuning.PACK_REF_POINTS))
                + (frame == null ? 0 : ModularTuning.PACK_FRAME_POINTS);
        int used = 0, stores = 0;
        for (Placed p : placed) {
            used += switch (p.name()) {
                case "shell", "strap", "pack_frame" -> 0;
                case "pad" -> ModularTuning.PACK_PAD_POINTS;
                default -> ModularTuning.PACK_FITTING_POINTS;
            };
            stores += STORES.getOrDefault(p.name(), 0);
        }
        if (used > budget || belt != null && frame == null)
            return false;
        f.put("points", (float) (budget - used));
        f.put("stores", (float) stores);
        Material strap = body(at(placed, "strap"), table), panel = body(at(placed, "panel"), table), pad = body(at(placed, "pad"), table),
                buckle = body(at(placed, "buckle"), table), liner = body(at(placed, "hard_liner"), table),
                bracket = body(at(placed, "lamp_bracket"), table), bay = body(at(placed, "battery_fitting"), table);
        float base = strap == null ? 0f : ModularBake.strength(strap) * ModularTuning.PACK_CARRY_PER_STRENGTH * worn;
        float carry = base;
        if (panel != null)
            carry += base * ModularTuning.PACK_PANEL_GAIN * ModularBake.soft(panel);
        if (frame != null)
            carry += ModularBake.strength(frame.body(table)) * ModularTuning.PACK_FRAME_CARRY;
        if (belt != null)
            carry += ModularBake.strength(belt.body(table)) * ModularTuning.PACK_BELT_CARRY * worn;
        // A rigid pad spreads the load; a weak buckle gives first. A hard liner guards the shell, but a conductive lamp bracket leads
        // the lantern's heat into it and a conductive battery plate sheds the cell's heat away from it.
        if (pad != null)
            carry += ModularBake.strength(pad) * ModularTuning.PACK_PAD_CARRY * worn;
        if (buckle != null)
            carry *= 1f - ModularTuning.PACK_BUCKLE_SPAN * (1f - ModularBake.strong(buckle));
        f.put("carry", carry);
        float dur = 1f;
        if (liner != null)
            dur += ModularTuning.PACK_LINER_DURABILITY * ModularBake.tough(liner);
        if (bracket != null)
            dur -= ModularTuning.PACK_BRACKET_HEAT * GearTuning.saturate(conductivity(bracket), ModularTuning.FITTING_CONDUCTIVITY_HALF);
        if (bay != null)
            dur += ModularTuning.PACK_BATTERY_DURABILITY * GearTuning.saturate(conductivity(bay), ModularTuning.FITTING_CONDUCTIVITY_HALF);
        f.put("durability", (float) Math.max(1, Math.round(f.get("durability") * dur)));
        // What a fire patch lets through to the shell (conductivity times its volume); the pack scorches by it.
        Placed patch = at(placed, "fire_patch");
        if (patch != null)
            f.put("fire_conduct", conductivity(patch.body(table)) * patch.view().volume());
        return true;
    }

    private static void bed(List<Placed> placed, float worn, Map<ResourceLocation, Material> table, Map<String, Float> f) {
        // Softness of what you lie on and of the padding under it (the padding counts most); the mattress's thickness and the frame's
        // lift raise it. Warmth is how little the padding passes the sleeper's heat, thicker the better.
        Placed mattress = at(placed, "mattress"), frame = at(placed, "bed_frame");
        Material padding = null, cover = body(mattress, table);
        if (mattress != null && mattress.view().part().materials().containsKey("padding"))
            padding = table.get(GearBake.material(mattress.view().part(), mattress.view().fill(), "padding"));
        float comfort = mattress == null ? 0f : mattress.view().param("comfort", 1f);
        float thick = mattress == null ? 1f : mattress.view().param("thick", 1f);
        float lift = frame == null ? 0f : frame.view().param("lift", 1f);
        float soft = 0.7f * (padding == null ? 0f : ModularBake.soft(padding)) + 0.3f * (cover == null ? 0f : ModularBake.soft(cover));
        // A frame of low strength sags under the sleeper; a strong one makes the bed last more nights.
        float sag = 0f;
        if (frame != null) {
            float strong = ModularBake.strong(frame.body(table));
            sag = ModularTuning.BED_FRAME_SAG * (1f - strong);
            f.put("durability", (float) Math.max(1, Math.round(f.get("durability") * (1f + ModularTuning.BED_FRAME_LIFE * strong))));
        }
        f.put("comfort", worn * soft * comfort * (1f + ModularTuning.BED_LIFT_COMFORT * lift) * (1f - sag));
        float pass = padding == null ? ModularTuning.BED_WARM_HALF_CONDUCTIVITY * 10f
                : padding.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(ModularTuning.BED_WARM_HALF_CONDUCTIVITY * 10f);
        float keeps = ModularTuning.BED_WARM_HALF_CONDUCTIVITY / (ModularTuning.BED_WARM_HALF_CONDUCTIVITY + pass);
        f.put("warmth", net.minecraft.util.Mth.clamp(worn * keeps * (float) Math.sqrt(thick) * (1f + ModularTuning.BED_LIFT_COMFORT * lift), 0f, 1f));
    }

    /**
     * A glove: the metacarpal plate (an exo glove's frame) hits and guards, the body (an exo underglove) grips and keeps the weather out,
     * a lining pads, a cuff guards the wrist, and an exo glove's addons add fist and armour and hold suit modules in its upgrade sockets.
     */
    private static boolean glove(GearType type, List<Placed> placed, float worn, Map<ResourceLocation, Material> table, Map<String, Float> f) {
        Placed plateOn = at(placed, "metacarpal") != null ? at(placed, "metacarpal") : at(placed, "frame");
        Placed bodyOn = at(placed, "body") != null ? at(placed, "body") : at(placed, "underglove");
        // an exo frame says how many of its upgrade sockets work; a module past them is refused
        List<String> upgrades = type.sockets().keySet().stream().filter(n -> n.startsWith("upgrade")).toList();
        float frameSlots = plateOn == null ? 0f : plateOn.view().param("upgrades", upgrades.size());
        for (Placed p : placed) {
            int slot = upgrades.indexOf(p.name());
            if (slot + 1 > Math.round(frameSlots))
                return false;
            GearWorn.module(f, p, slot);
        }
        if (!upgrades.isEmpty() && frameSlots > 0f)
            f.put("suit_slots", Math.min((float) upgrades.size(), frameSlots));
        // The metacarpal plate does it all; a bare glove has none. Hard and dense both hit harder: a light hard plate or a heavy soft one is half as good.
        if (plateOn != null) {
            Material plate = plateOn.body(table);
            float hard = ModularBake.hard(plate);
            float cover = plateOn.view().variant().map(v -> v.params().get("armour")).orElse(1f);
            f.put("fist", GearTuning.GLOVE_FIST * worn * plateOn.view().strike() * (hard + GearTuning.saturate(plate.density().muPerMb(), GearTuning.DENSITY_HALF)) / 2f);
            f.put("armour", GearTuning.GLOVE_ARMOUR * worn * cover * held(ModularBake.competence(plate)));
            // The weather reaches the plate as well as the body: each resists for its share of the glove's volume.
            if (bodyOn != null) {
                float shell = bodyOn.view().volume(), set = plateOn.view().volume();
                if (shell + set > 0)
                    f.put("corrosion", (f.getOrDefault("corrosion", 0f) * shell
                            + (plateOn.socket().wears() ? ModularBake.corrosion(plate, table) : plate.corrosionResistance().orElse(0f)) * set) / (shell + set));
            }
        }
        // A lining pads the blow by its competence (as armour's underlayer does); a forearm cuff is armour and weight beside the plate.
        float pad = 0f;
        boolean fingers = false;
        for (Placed p : placed) {
            Material pm = p.body(table);
            float hard = ModularBake.hard(pm);
            switch (p.name()) {
                case "lining" -> {
                    f.merge("armour", GearTuning.GLOVE_ARMOUR * ModularTuning.GLOVE_LINING_ARMOUR_SHARE * held(ModularBake.competence(pm)) * worn, Float::sum);
                    pad = GearTuning.GLOVE_PAD_SOFT * ModularBake.soft(pm);
                }
                case "cuff", "wrist_cuff" -> {
                    float cuffMass = p.view().mass(p.socket(), table);
                    f.merge("armour", GearTuning.GLOVE_ARMOUR * worn * held(ModularBake.competence(pm)) * Math.min(1f, cuffMass * GearTuning.GLOVE_CUFF_ARMOUR_PER_MU), Float::sum);
                }
                // the exo glove's addons: plates over the knuckles and fingers, a seat in the palm, a fixed spike on the forearm
                case "knuckle_plates" -> f.merge("fist", GearTuning.GLOVE_FIST * ModularTuning.KNUCKLE_PLATES_FIST * hard * worn, Float::sum);
                case "forearm_spike" -> f.merge("fist", GearTuning.GLOVE_FIST * ModularTuning.FOREARM_SPIKE_FIST * hard * worn, Float::sum);
                case "finger_plates" -> {
                    f.merge("armour", GearTuning.GLOVE_ARMOUR * ModularTuning.FINGER_PLATES_ARMOUR * held(ModularBake.competence(pm)) * worn, Float::sum);
                    fingers = true;
                }
                case "palm_boss" -> f.merge("armour", GearTuning.GLOVE_ARMOUR * ModularTuning.PALM_BOSS_ARMOUR * hard * worn, Float::sum);
                default -> { }
            }
        }
        // Grip is the body's friction, a lining's on top; plates over the fingers stiffen the hold.
        if (bodyOn != null) {
            float grip = ModularBake.grip(bodyOn.body(table));
            for (Placed p : placed)
                if (p.name().equals("lining"))
                    grip = grip * (1f - GearTuning.GLOVE_LINING_GRIP_SHARE) + ModularBake.grip(p.body(table)) *GearTuning.GLOVE_LINING_GRIP_SHARE;
            if (fingers)
                grip *= 1f - ModularTuning.FINGER_PLATES_GRIP_LOSS;
            f.put("grip", grip * worn);
        }
        // Everything the glove is made of hangs on the hand: its weight at the hand's lever costs attack speed.
        GearMass gear = GearMass.worn(placed, GearBake.carry(type.carry()), table);
        f.put("slow", GearTuning.LOAD_SLOW_PER_MU * gear.total());
        f.put("swing_drag", Math.min(GearTuning.ARM_DRAG_MAX, GearTuning.ARM_DRAG_PER_MU_M * gear.arm()));
        f.put("pad", Math.max(0f, pad - f.getOrDefault("swing_drag", 0f) * GearTuning.GLOVE_PAD_DRAG_TAKEN) * worn);
        // The plate's variant says how much of its attunement a blow carries; the body's how much heat leaks past it.
        if (plateOn != null)
            f.put("attune", plateOn.view().variant().map(v -> v.params().getOrDefault("attune", 1f)).orElse(1f));
        f.put("heat_leak", bodyOn == null ? 1f : bodyOn.view().variant().map(v -> v.params().getOrDefault("leak", 1f)).orElse(1f));
        return true;
    }

    private static Material body(Placed p, Map<ResourceLocation, Material> table) {
        return p == null ? null : p.body(table);
    }

    private static float conductivity(Material m) {
        return m.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f);
    }

    static float held(float c) {
        return ModularTuning.armourShare(c);
    }

}

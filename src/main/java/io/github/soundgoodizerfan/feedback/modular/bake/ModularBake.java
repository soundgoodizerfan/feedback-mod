// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricRules;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.core.xp.XpStore;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.vehicle.VehicleTuning;
import io.github.soundgoodizerfan.feedback.process.Plating;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBehaviours;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularNest;

import net.minecraft.resources.ResourceLocation;

/**
 * A design and the material table in, figures out: a pure function, run once when an item is
 * assembled or changes and stored on the stack (the gun's {@code GunDesign.bake}; Silent Gear's
 * {@code GearData.recalculateGearData} and Tinkers' {@code ToolStack.rebuildStats} are the same
 * shape, taken). Nothing reads a stat table per material -- every figure is derived, and each
 * pulls on the others (spec 2.1):
 *
 * <ul>
 *   <li>mass is each part's volume times its material's density;</li>
 *   <li>how fast it swings falls with the inertia about the hand, which is mass and how far out
 *       it sits, and with the moment the arm has to hold out;</li>
 *   <li>a blow carries the striking mass at the tip's speed, so a heavier head hits harder and
 *       swings slower;</li>
 *   <li>bite is the edge's hardness against its strength, as it was ground;</li>
 *   <li>durability is the wearing edge's volume times that same competence;</li>
 *   <li>the joint carries the head's leverage on a handle and a binding of limited strength.</li>
 * </ul>
 *
 * <p>Two things from the spec are not here yet. Parts come out of the forge at their target size,
 * so there is no as-built geometry to read; and heat
 * treatment is the material (hardened steel is its own file), so there is no
 * treatment state either.
 */
public final class ModularBake {

    private ModularBake() {
    }

    /** The armour fittings a role's own metal works as, named by their trait wherever a role of another name carries one (an exo chin guard is a collar). */
    private static final java.util.Set<String> FITTINGS = java.util.Set.of("collar", "pauldron", "poleyn", "hobnails");

    /** The edge competence of a material: how hard it is and how well it holds that hardness. */
    public static float competence(Material m) {
        return (float) Math.sqrt(m.hardness().value() * strength(m));
    }

    /** Yield strength, else a tenth of toughness (a crystal states only that), else a small floor. */
    public static float strength(Material m) {
        return m.mechanical().yieldStrength().map(s -> s.value())
                .or(() -> m.mechanical().toughness().map(t -> t.value() * 0.1f))
                .orElse(ModularTuning.STRENGTH_FALLBACK);
    }

    /**
     * The one rule for how well a material holds in a hand, 0 to 1, whatever it is part of (a glove, a gun's grip or wrap, a foregrip):
     * its sliding {@link #friction}.
     */
    public static float grip(Material m) {
        return GearTuning.saturate(friction(m), GearTuning.GRIP_FRICTION_HALF);
    }

    /** Sliding friction, else the one guess for a material that states none. */
    public static float friction(Material m) {
        return m.mechanical().friction().orElse(GearTuning.FRICTION_FALLBACK);
    }

    /** The one rule for padding (a bed, a glove's lining, a gun stock's pad): 1 for a material that gives under the body, falling to 0 as it hardens. */
    public static float soft(Material m) {
        return 1f - hard(m);
    }

    /** The one rule for how hard a material is, 0 to 1. */
    public static float hard(Material m) {
        return GearTuning.saturate(m.hardness().value(), GearTuning.HARDNESS_HALF);
    }

    /** The one rule for how strong (and so how stiff) a material is, 0 to 1, on its {@link #strength}. */
    public static float strong(Material m) {
        return GearTuning.saturate(strength(m), GearTuning.STRENGTH_HALF);
    }

    /** The one rule for how tough a material is, 0 to 1, on its {@link #toughness}. */
    public static float tough(Material m) {
        return GearTuning.saturate(toughness(m), GearTuning.TOUGHNESS_HALF);
    }

    /**
     * The one rule for how fast a material can move before its own weight tears it (a flywheel's rim, a rotor, a propeller's tip, a piston):
     * the root of its strength over its density. Each part multiplies it by its own speed.
     */
    public static float spin(Material m) {
        return (float) Math.sqrt(strength(m) / m.density().muPerMb());
    }

    /** Toughness, else the strength it would have stood on. */
    public static float toughness(Material m) {
        return m.mechanical().toughness().map(t -> t.value()).orElse(strength(m));
    }

    /**
     * How much of its competence a piece made whole keeps against cracking, a smooth curve of its
     * toughness against its hardness: {@code 1 - exp(-(t / h / FRACTURE_SCALE)^2)}. A tough metal keeps
     * practically all of it, a brittle one (diamond, quartz, cast iron) keeps a fraction, and one near
     * the line pays a little instead of falling off a cliff. Brittleness costs chipping, never slow wear: a hard brittle edge lasts long
     * against ordinary use and chips on a block harder than its toughness holds ({@code ModularStacks.cleanHardness}). A whole-diamond blade is therefore possible, bites well and chips in use --
     * bad, never forbidden (philosophy 8); a diamond set in tougher metal ({@link #zone}) is not
     * whole, so does not pay it.
     */
    static float fracture(Material m) {
        return fracture(toughness(m), m.hardness().value());
    }

    /** {@link #fracture(Material)} on bare figures: what share of its competence a piece of this toughness and hardness keeps against cracking. */
    public static float fracture(float toughness, float hardness) {
        float r = toughness / (Math.max(0.01f, hardness) * ModularTuning.FRACTURE_SCALE);
        return 1f - (float) Math.exp(-r * r);
    }

    /**
     * The wearing zone: what bites, what chips and what lasts.
     *
     * @param hardness gates what it can dig.
     * @param toughness decides what it chips on.
     * @param bite     the competence its bite reads, hardness against the strength behind it.
     * @param wear     the competence its durability reads.
     */
    public record Zone(float hardness, float toughness, float bite, float wear) {}

    /**
     * The wearing zone of {@code body}, with {@code set} -- a tip or studs -- set into it if it is
     * harder. A hard piece on a tough body has the piece's hardness (as far as {@code hardnessShare}
     * of the zone is it) and the body's strength behind it, so it bites like the hard material
     * without being brittle like it: the diamond saw blade and the carbide insert. The piece
     * lends only {@code mixShare} of the zone's toughness and wear, because most of it is body.
     */
    public static Zone zone(Material body, Material set, float hardnessShare, float mixShare) {
        return mix(new Zone(body.hardness().value(), toughness(body), competence(body), competence(body)),
                body, set, hardnessShare, mixShare);
    }

    /** {@code zone} with a harder {@code set} mixed in, its bite still resting on {@code body}'s strength. */
    public static Zone mix(Zone zone, Material body, Material set, float hardnessShare, float mixShare) {
        if (set == null || set.hardness().value() <= zone.hardness())
            return zone;
        float h = zone.hardness() + (set.hardness().value() - zone.hardness()) * hardnessShare;
        return new Zone(h, zone.toughness() + (toughness(set) - zone.toughness()) * mixShare,
                (float) Math.sqrt(h * strength(body)), zone.wear() + (competence(set) - zone.wear()) * mixShare);
    }

    /**
     * How much of what a coat can do it does: it must have closed (thick enough), and a coat grown
     * burnt or mixed holds half as well. The same {@code Plating} the electrolytic cell grows, read
     * as properties of the metal that grew it -- no coating table of its own.
     */
    public static float coatHold(Plating coat) {
        float closed = Math.min(1f, coat.thickness() / FTuning.PLATING_POROUS_BELOW_QU) * coat.intact();
        return closed * (coat.quality() == Plating.Quality.BURNT || coat.quality() == Plating.Quality.MIXED
                ? ModularTuning.COAT_FAULTY_HOLD : 1f);
    }

    /**
     * Strain a coat of {@code m} takes before a hit chips it: the same {@link #fracture} test a whole part
     * is held to, so a brittle coat (glass) chips from the coat material's own toughness and a tough one
     * (zinc) never does.
     */
    public static float coatChipStrain(Material m) {
        return toughness(m) >= m.hardness().value() * ModularTuning.FRACTURE_RATIO ? Float.MAX_VALUE : toughness(m) * ModularTuning.CHIP_SLACK;
    }

    public static float bite(float competence, Edge edge) {
        float b = ModularTuning.BITE_BASE + ModularTuning.BITE_SLOPE * (float) Math.log(1 + competence);
        return Math.min(ModularTuning.BITE_MAX, Math.max(ModularTuning.BITE_MIN, b)) * edge.bite();
    }

    /** A material states what a battery electrode needs: its own cell figures, or a potential against which a gap is read. */
    public static boolean isElectrode(Material m) {
        return m.electrical().secondaryCell().isPresent() || m.electrical().electrodePotential().isPresent();
    }

    /** What a plate of no stated chemistry does: no cliff, acid, gassing, no runaway. Its capacity comes from the potential gap alone. */
    private static final Material.SecondaryCell PLAIN_PLATE = new Material.SecondaryCell(1f, Optional.empty(), 1f, FTuning.BATTERY_CHARGE_EFFICIENCY, true,
            Optional.empty(), Optional.empty(), 0f, false, Optional.empty());

    /** What a battery design is: its cell count, one cell's capacity in Eu, the plates' figures, the band the case rates the battery, and how well the worse of the two plates resists a corrosive electrolyte. */
    public record CellSpec(int cells, float capacity, Material.SecondaryCell plates, VoltageBand caseBand,
                           float runawayTu, float runawayHeat, boolean sealed, float chargeFloorTu, float plateResistance) {
    }

    /** A weighed metal: what an engine or gearbox part is cast from. */
    private static boolean engineMetal(Material m) {
        return m.kind().orElse(null) == Material.Kind.METAL && m.density().muPerMb() > 0;
    }


    /**
     * What a pressure vessel design is, read by the placed block.
     *
     * @param volumeMb   the room inside, in mB of air: the block's metre cube less the walls, times the shape's fill.
     * @param dangerPu   the pressure past which it starts to risk letting go.
     * @param criticalPu the pressure at which it lets go outright.
     * @param mass       the shell's weight against a plain one (the wall and the metal's density).
     * @param reliefMb   mB of air a relief valve lets out each tick once the pressure nears the danger line; 0 with no valve.
     */
    public record TankSpec(float volumeMb, float dangerPu, float criticalPu, float mass, float reliefMb) {
    }

    /**
     * What a dynamotor design is, read by the placed block.
     *
     * @param frameSu    the frame's torque ceiling, Su.
     * @param ratedRpm   the speed the winding is built for, with its band: the Su each amp costs the shaft there is {@code packet / (EU_PER_SU_RPM x ratedRpm)}.
     * @param ratedAmps  the current it carries: the frame's ceiling over the winding's figure, or the winding conductor's, whichever is less.
     * @param band       the band the winding puts on a line and is built for (a discrete choice of the winding).
     * @param mass       thermal mass of the frame, Work per Tu.
     * @param leak       the housing's shed to air, Work per tick per Tu (a finned one).
     * @param serviceTu  the hottest the housing runs before the machine wears.
     * @param windingDrop volts lost per amp over the whole winding (the conductor's drop times its length).
     * @param coreLoss   the share of throughput the core loses as heat.
     * @param jacketed   whether the housing is a water jacket.
     */
    public record MachineSpec(float frameSu, float ratedRpm, float ratedAmps, VoltageBand band, float mass, float leak,
                              float serviceTu, float windingDrop, float coreLoss, boolean jacketed) {
    }

    private static final ThreadLocal<Boolean> DRAWING = ThreadLocal.withInitial(() -> false);

    private static final ThreadLocal<Plating> COAT = new ThreadLocal<>();

    /** The coat of the stack this thread is baking, or null: a plated edge or plate wears the coat's skin over its body ({@link #coated}). */
    public static Plating coat() {
        return COAT.get();
    }

    /** Sets the coat of the stack this thread is baking; null for none. */
    public static void coat(Plating coat) {
        if (coat == null)
            COAT.remove();
        else
            COAT.set(coat);
    }

    /**
     * The zone with a plated coat's skin worked in: a coat harder than the zone lends {@link ModularTuning#COAT_SURFACE_SHARE} of its hardness and wear,
     * by how well the coat holds ({@link #coatHold}). A coat of its own softer material changes nothing.
     */
    public static Zone coated(Zone zone, Material body, Plating coat, Map<ResourceLocation, Material> table) {
        Material skin = coat == null ? null : table.get(coat.metal());
        if (skin == null)
            return zone;
        float share = ModularTuning.COAT_SURFACE_SHARE * coatHold(coat);
        return mix(zone, body, skin, share, share);
    }

    /** How much more the coat of the stack this thread is baking grips the ground than {@code body} does, by how well it holds; negative for a slicker one, 0 with none. */
    public static float coatGrip(Material body, Map<ResourceLocation, Material> table) {
        Plating coat = coat();
        Material skin = coat == null ? null : table.get(coat.metal());
        return skin == null ? 0f : coatHold(coat) * (friction(skin) - friction(body));
    }

    /** How well {@code body} resists water and acid under the coat of the stack this thread is baking: what the coat lets past meets the body. */
    public static float corrosion(Material body, Map<ResourceLocation, Material> table) {
        float own = body.corrosionResistance().orElse(0f);
        Plating coat = coat();
        Material skin = coat == null ? null : table.get(coat.metal());
        return skin == null ? own : 1f - (1f - own) * (1f - coatHold(coat) * skin.corrosionResistance().orElse(0f));
    }

    /** How much carbon the material takes into solution: its own figure, else its composition's share-weighted. */
    public static float carbonSolubility(Material m, Map<ResourceLocation, Material> table) {
        var own = m.get(MaterialFacets.CARBON_SOLUBILITY);
        if (own.isPresent())
            return own.get();
        float sum = 0f;
        for (var e : m.get(MaterialFacets.COMPOSITION).entrySet()) {
            Material part = table.get(e.getKey());
            if (part != null)
                sum += e.getValue() * part.get(MaterialFacets.CARBON_SOLUBILITY).orElse(0f);
        }
        return sum;
    }

    /** Whether this thread is baking a drawing, which holds no components, no kneaded dough and no ladled serving: the bake reads a reference for each. */
    public static boolean drawing() {
        return DRAWING.get();
    }

    /** Sets whether this thread is baking a drawing (a blueprint's prediction), which has no components fitted. */
    public static void drawing(boolean on) {
        DRAWING.set(on);
    }

    /** The index of the reference size in {@code xs} nearest {@code x}: a discrete choice, never a blend. */
    private static int nearest(float x, float[] xs) {
        int best = 0;
        for (int i = 1; i < xs.length; i++)
            if (Math.abs(xs[i] - x) < Math.abs(xs[best] - x))
                best = i;
        return best;
    }

    /** {@code x} on the piecewise-linear curve through ({@code xs}, {@code ys}), held flat past either end. */
    public static float interp(float x, float[] xs, float[] ys) {
        if (x <= xs[0])
            return ys[0];
        for (int i = 1; i < xs.length; i++)
            if (x <= xs[i])
                return ys[i - 1] + (ys[i] - ys[i - 1]) * (x - xs[i - 1]) / (xs[i] - xs[i - 1]);
        return ys[ys.length - 1];
    }

    // --- readers over the new model (GearBuild, GearType, GearBake.View) -------------------------------------------------------

    /** The socket names of the old role letters of the engine, propeller, pressure vessel, gearbox and dynamotor. */
    public static final String S_ENGINE_BLOCK = "engine_block", S_ENGINE_PISTONS = "pistons", S_ENGINE_CRANK = "crankshaft",
            S_ENGINE_HEAD = "cylinder_head", S_ENGINE_PLUG = "spark_plug", S_PROP_HUB = "prop_hub", S_PROP_BLADES = "prop_blades",
            S_PROP_SERVO = "pitch_linkage", S_TANK_BANDS = "reinforcing_bands", S_TANK_VALVE = "relief_valve",
            S_GEAR_SET = "gear_set", S_GEAR_SYNCHRO = "synchro", S_GEAR_CASE = "gearbox_case", S_MACHINE_FRAME = "frame",
            S_MACHINE_WINDING = "machine_winding", S_MACHINE_CORE = "core", S_MACHINE_HOUSING = "housing", S_MACHINE_BEARING = "bearing",
            S_MACHINE_COOLING = "cooling";

    private static GearBake.View view(GearBuild.Fill fill, GearData data) {
        return fill == null ? null : GearBake.View.of(fill, data);
    }

    /** The main material of {@code fill}, or null when it or its part is unknown. */
    private static Material mat(GearBuild.Fill fill, GearData data, Map<ResourceLocation, Material> materials) {
        ResourceLocation id = fill == null ? null : GearBake.main(fill, data);
        return id == null ? null : materials.get(id);
    }

    /** The cells of stock a part was shaped from: its shape's cells times what its scaling axes make of it, at least 1. */
    private static int stockCells(GearBake.View v) {
        return Math.max(1, Math.round(v.cells() * v.volumeScale()));
    }

    /** A shape param of {@code part}'s variant, else the part's own param of that name, else {@code fallback}. */
    public static float param(GearType type, GearBuild.Fill part, String name, float fallback) {
        GearBake.View v = view(part, GearData.known());
        return v == null ? fallback : v.param(name, v.part().params().getOrDefault(name, fallback));
    }

    /**
     * The material in slot {@code name} of {@code part}: what it was filled with apart from the main slot, else the main material;
     * null when the part has no such slot. {@code socket} is the socket the part sits in (unused: the part itself says its slots).
     */
    public static Material slotMaterial(String socket, GearBuild.Fill part, String name, Map<ResourceLocation, Material> materials) {
        GearData data = GearData.known();
        GearPart gp = data.parts().get(part.part());
        if (gp == null || !gp.materials().containsKey(name))
            return null;
        ResourceLocation id = GearBake.material(gp, part, name);
        return id == null ? null : materials.get(id);
    }

    /** The mass of one part, in the socket it sits in: its volume at its materials' density, its form's share and as forged (a held item weighs its own). */
    public static float mass(GearType.Socket socket, GearBuild.Fill part, Map<ResourceLocation, Material> materials) {
        if (!part.held().isEmpty()) {
            ModularFigures held = ModularNest.figures(part);
            return held == null ? 0f : held.get(Fig.MASS);
        }
        return GearBake.mass(part, socket, GearData.known(), materials);
    }

    /** Which armour fitting a socket is: its own name, or the fitting its name ends in (an exo chin guard is a collar). */
    public static String fitting(String socket) {
        if (FITTINGS.contains(socket))
            return socket;
        return FITTINGS.stream().filter(socket::endsWith).findFirst().orElse(socket);
    }

    private static String behaviour(GearType type) {
        if (type.behaviour().equals("ranged")) {
            var kind = io.github.soundgoodizerfan.feedback.weapon.GunKind.of(type);
            if (kind == null)
                return "gun";
            return switch (kind) {
                case LAUNCHER -> "air_gun";
                case CASTER -> "caster";
                case PULSE -> "electric_gun";
                case POWDER -> "gun";
            };
        }
        return type.behaviour();
    }

    /**
     * Whether {@code material} can fill {@code socket} of a {@code type} and still bake: a battery's plates must state a
     * {@code secondary_cell} and its case must insulate, a machine's winding must conduct and its housing state a conductivity, a vessel's body
     * must hold experience, a charge's filler must be a chemical propellant, a spring gun's barrel, piston and spring must be metal.
     */
    public static boolean suits(GearType type, String socket, Material material) {
        if (material.traits().contains(Material.Trait.ASSEMBLY))
            return false;
        boolean wear = socket.equals(type.wearing());
        String kind = behaviour(type);
        GearType.Socket sock = type.sockets().get(socket);
        // A gun fitting must state what its physics reads: a suppressor's baffles a conductivity, a sleeve a conductor.
        if ((kind.equals("gun") || kind.equals("electric_gun")) && sock != null && !sock.wants().held()) {
            var option = GearData.known().parts().entrySet().stream().filter(e -> e.getValue().answers().contains(sock.wants().word()) && !e.getValue().item().isEmpty())
                    .findFirst().flatMap(e -> io.github.soundgoodizerfan.feedback.weapon.GunOptions.ofForm(ResourceLocation.parse(e.getValue().item()).getPath()));
            if (option.isPresent() && !io.github.soundgoodizerfan.feedback.weapon.FittingPhysics.suits(option.get(), material))
                return false;
        }
        return switch (kind) {
            case "cell" -> wear ? isElectrode(material) : material.electrical().insulation().isPresent();
            case "machine" -> switch (socket) {
                case S_MACHINE_WINDING -> material.get(MaterialFacets.AMPACITY).isPresent();
                case S_MACHINE_HOUSING -> material.thermal().conductivity().isPresent();
                default -> true;
            };
            case "vessel" -> !wear || material.xpStore().isPresent();
            case "belt" -> !wear || (material.mechanical().friction().isPresent() && material.thermal().serviceTemperature().isPresent());
            case "engine" -> engineMetal(material) && (!(socket.equals(S_ENGINE_PISTONS) || socket.equals(S_ENGINE_CRANK)) || material.mechanical().yieldStrength().isPresent())
                    && (!socket.equals(S_ENGINE_PLUG) || material.thermal().meltingPoint().isPresent());
            case "gearbox" -> engineMetal(material);
            // a module's wiring must conduct; its casing and core take any material their shapes accept
            case "held_module" -> switch (socket) {
                case "wiring" -> material.get(MaterialFacets.AMPACITY).isPresent();
                case "module_heatpump", "module_mask" -> material.thermal().conductivity().isPresent();
                case "module_winch", "module_blade" -> material.mechanical().yieldStrength().isPresent();
                default -> true;
            };
            case "armour" -> switch (socket) {
                case "module_spring" -> material.mechanical().yieldStrength().isPresent();
                case "module_thermal" -> material.thermal().conductivity().isPresent();
                default -> true;
            };
            case "block" -> BlockFigures.suits(type, socket, material);
            case "pressure" -> engineMetal(material) && material.mechanical().yieldStrength().isPresent();
            case "tube" -> TubeDesign.suits(socket, material);
            case "element" -> ElementDesign.suits(socket, material);
            case "accessory" -> !socket.equals("spectacle_lens") || material.get(MaterialFacets.REFRACTIVE_INDEX).isPresent();
            case "telescope" -> !socket.endsWith("_lens") || material.get(MaterialFacets.REFRACTIVE_INDEX).isPresent();
            case "propeller" -> engineMetal(material) && (!socket.equals(S_PROP_BLADES) || material.mechanical().yieldStrength().isPresent());
            case "electric_gun" -> !socket.equals(ElectricGunSpec.SEAT) || material.get(MaterialFacets.AMPACITY).isPresent();
            case "air_gun" -> socket.equals(LauncherSpec.RECEIVER) || (engineMetal(material)
                    && (!socket.equals(LauncherSpec.SPRING) || material.mechanical().yieldStrength().isPresent()));
            case "caster" -> !socket.equals(CasterSpec.TANK) || material.mechanical().yieldStrength().isPresent();
            case "charge" -> wear || !io.github.soundgoodizerfan.feedback.weapon.Blast.isFiller(type, socket) || material.propellant().isPresent();
            default -> true;
        };
    }

    /** The empty XP store a vessel build makes: see the design overload. */
    public static Optional<XpStore> xpStore(GearBuild build, GearData data, Map<ResourceLocation, Material> materials, XpStore held) {
        GearType type = data.types().get(build.type());
        GearBuild.Fill p = build.fill(type.wearing());
        Material m = mat(p, data, materials);
        if (m == null || m.xpStore().isEmpty())
            return Optional.empty();
        GearBake.View v = view(p, data);
        float cells = v.cells() * v.volumeScale();
        Material.XpCapacity x = m.xpStore().get();
        XpStore empty = XpStore.empty(Math.max(1, Math.round(cells * x.capacitance())), x.topLevel());
        return Optional.of(held == null ? empty : empty.with(held.points()));
    }

    /** The battery a build makes: see the design overload. */
    public static Optional<CellSpec> cell(GearBuild build, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.types().get(build.type());
        GearBuild.Fill plates = build.fill(type.wearing());
        GearBuild.Fill shell = build.sockets().entrySet().stream().filter(e -> !e.getKey().equals(type.wearing())).flatMap(e -> e.getValue().stream()).findFirst().orElse(null);
        Material pm = mat(plates, data, materials), cm = mat(shell, data, materials);
        if (pm == null || cm == null || !isElectrode(pm) || cm.electrical().insulation().isEmpty())
            return Optional.empty();
        GearBake.View v = view(plates, data);
        int perCell = Math.max(1, Math.round(v.axis("cell_size")));
        int cells = Math.max(1, Math.round(v.axis("cell_count")));
        Material.SecondaryCell sc = pm.electrical().secondaryCell().orElse(PLAIN_PLATE);
        Material cathode = slotMaterial(type.wearing(), plates, "cathode", materials);
        if (cathode == null || !isElectrode(cathode))
            return Optional.empty();
        Material.SecondaryCell cc = cathode.electrical().secondaryCell().orElse(PLAIN_PLATE);
        java.util.Optional<Float> anodeV = sc.hostPotential().or(pm.electrical()::electrodePotential);
        float euPerIngot;
        if (sc.euPerIngot().isPresent() && cc.euPerIngot().isPresent())
            euPerIngot = (sc.euPerIngot().get() + cc.euPerIngot().get()) / 2f;
        else if (anodeV.isPresent() && cathode.electrical().electrodePotential().isPresent())
            euPerIngot = Math.abs(cathode.electrical().electrodePotential().get() - anodeV.get()) * io.github.soundgoodizerfan.feedback.machine.ElectricMachineTuning.BATTERY_EU_PER_INGOT_PER_VOLT;
        else
            return Optional.empty();
        if (euPerIngot <= 0f)
            return Optional.empty();
        float runawayTu = Math.min(sc.runawayTu().orElse(Float.MAX_VALUE), cc.runawayTu().orElse(Float.MAX_VALUE));
        float runawayHeat = Math.max(sc.runawayHeat(), cc.runawayHeat());
        float floor = Math.max(sc.chargeFloorTu().orElse(-Float.MAX_VALUE), cc.chargeFloorTu().orElse(-Float.MAX_VALUE));
        return Optional.of(new CellSpec(cells, euPerIngot * perCell, sc, cm.electrical().insulation().get(),
                runawayTu, runawayHeat, sc.sealed() || cc.sealed(), floor,
                Math.min(pm.corrosionResistance().orElse(1f), cathode.corrosionResistance().orElse(1f))));
    }

    /** The belt a build makes: see the design overload. */
    public static Optional<io.github.soundgoodizerfan.feedback.logistics.belt.BeltSpec> belt(GearBuild build, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.types().get(build.type());
        GearBuild.Fill band = build.fill(type.wearing());
        Material m = mat(band, data, materials);
        if (m == null || m.mechanical().friction().isEmpty() || m.thermal().serviceTemperature().isEmpty())
            return Optional.empty();
        GearBake.View v = view(band, data);
        float grip = v.param("grip", 1f);
        float heat = v.param("heat", 1f);
        List<GearBuild.Fill> others = build.sockets().entrySet().stream().filter(e -> !e.getKey().equals(type.wearing())).flatMap(e -> e.getValue().stream()).toList();
        boolean cleat = !others.isEmpty();
        // A cleat bites by its own metal's friction against the standard.
        Material cm = others.stream().map(p -> mat(p, data, materials)).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        float cleatGrip = cm == null ? 1f : Math.max(ModularTuning.CLEAT_GRIP_MIN, Math.min(ModularTuning.CLEAT_GRIP_MAX,
                friction(cm) / ModularTuning.CLEAT_REF_FRICTION));
        float friction = m.mechanical().friction().get() * grip + (cleat ? io.github.soundgoodizerfan.feedback.logistics.LogisticsTuning.CLEAT_GRIP * cleatGrip : 0f);
        return Optional.of(new io.github.soundgoodizerfan.feedback.logistics.belt.BeltSpec(GearBake.main(band, data), friction, m.thermal().serviceTemperature().get().value() * heat, cleat));
    }

    /** The mean density (Mu per mB) of the parts in {@code sockets}, each part's cells of stock weighted by its own density; 0 when none is there. */
    private static float meanDensity(GearBuild build, GearData data, Map<ResourceLocation, Material> materials, String... sockets) {
        float have = 0, cells = 0;
        for (String s : sockets) {
            GearBuild.Fill p = build.fill(s);
            GearBake.View v = view(p, data);
            if (v == null || mat(p, data, materials) == null)
                continue;
            int c = stockCells(v);
            have += c * GearBake.density(v.part(), p, materials);
            cells += c;
        }
        return cells == 0 ? 0f : have / cells;
    }

    private static boolean allSuit(GearBuild build, GearType type, GearData data, Map<ResourceLocation, Material> materials) {
        for (Map.Entry<String, List<GearBuild.Fill>> e : build.sockets().entrySet())
            for (GearBuild.Fill p : e.getValue()) {
                Material m = mat(p, data, materials);
                if (p.held().isEmpty() && (m == null || !suits(type, e.getKey(), m)))
                    return false;
            }
        return true;
    }

    /** The engine a build makes: see the design overload. */
    public static Optional<io.github.soundgoodizerfan.feedback.vehicle.engine.EngineDesign> engine(GearBuild build, GearData data,
                                                                                                     Map<ResourceLocation, Material> materials) {
        GearType type = data.types().get(build.type());
        GearBuild.Fill block = build.fill(S_ENGINE_BLOCK), pistons = build.fill(S_ENGINE_PISTONS), crank = build.fill(S_ENGINE_CRANK),
                head = build.fill(S_ENGINE_HEAD), plug = build.fill(S_ENGINE_PLUG);
        if (block == null || pistons == null || crank == null || head == null || plug == null || !allSuit(build, type, data, materials))
            return Optional.empty();
        Material pm = mat(pistons, data, materials), cm = mat(crank, data, materials);
        GearBake.View pv = view(pistons, data), cv = view(crank, data);
        int cylinders = Math.round(param(type, pistons, "cylinders", 4f));
        int bore = Math.round(pv.axis("bore"));
        int stroke = Math.round(cv.axis("stroke"));
        var compression = io.github.soundgoodizerfan.feedback.vehicle.engine.EngineDesign.Compression.values()[
                Math.max(0, Math.min(2, Math.round(param(type, head, "compression", 1f))))];
        float torque = param(type, block, "torque", 1f)
                * (ModularTuning.ENGINE_HEAD_TORQUE_LOW + ModularTuning.ENGINE_HEAD_TORQUE_PER_COMPRESSION * param(type, head, "compression", 1f));
        float rev = param(type, block, "rev", 1f) * param(type, crank, "rev", 1f);
        rev *= Math.min(1f, spin(cm) / spin(pm));
        float mass = io.github.soundgoodizerfan.feedback.vehicle.engine.EngineDesign.massMu(cylinders, bore, stroke,
                meanDensity(build, data, materials, S_ENGINE_BLOCK, S_ENGINE_CRANK, S_ENGINE_HEAD), param(type, block, "mass", 1f));
        Material em = mat(plug, data, materials);
        float life = Math.clamp(em.thermal().meltingPoint().get().value() / VehicleTuning.PLUG_REFERENCE_MELT_TU,
                VehicleTuning.PLUG_LIFE_RATIO[0], VehicleTuning.PLUG_LIFE_RATIO[1]) * VehicleTuning.PLUG_LIFE_TICKS;
        float foul = Math.clamp(em.thermal().conductivity().map(c -> c.workPerTickPerTu() / VehicleTuning.PLUG_REFERENCE_CONDUCTIVITY).orElse(1f),
                VehicleTuning.PLUG_FOUL_RATIO[0], VehicleTuning.PLUG_FOUL_RATIO[1]);
        return Optional.of(new io.github.soundgoodizerfan.feedback.vehicle.engine.EngineDesign(cylinders, bore, stroke, GearBake.main(pistons, data),
                compression, torque, rev, mass, life, foul));
    }

    /** The pressure vessel a build makes: see the design overload. */
    public static Optional<TankSpec> tank(GearBuild build, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.types().get(build.type());
        if (type == null)
            return Optional.empty();
        // the shell is the type's primary socket: vessel_shell, tank_shell or boiler_shell
        String shellSocket = type.primary();
        GearBuild.Fill shell = build.fill(shellSocket);
        if (shell == null)
            return Optional.empty();
        Material m = mat(shell, data, materials);
        if (m == null || !suits(type, shellSocket, m))
            return Optional.empty();
        float wall = view(shell, data).axis("wall");
        float inner = Math.max(1f, ModularTuning.TANK_HALF_CM - wall);
        float rating = param(type, shell, "rating", 1f);
        float fill = param(type, shell, "fill", 1f);
        float danger = ModularTuning.TANK_PU_PER_STRESS * m.mechanical().yieldStrength().get().value() * rating * wall / inner;
        float room = 2f * inner / (2f * ModularTuning.TANK_HALF_CM);
        float volume = ModularTuning.TANK_CUBE_MB * fill * room * room * room;
        float steel = m.density().muPerMb() * wall / ModularTuning.TANK_REF_WALL_CM;
        Material bm = mat(build.fill(S_TANK_BANDS), data, materials);
        if (bm != null && bm.mechanical().yieldStrength().isPresent()) {
            float shellYield = m.mechanical().yieldStrength().get().value(), bandYield = bm.mechanical().yieldStrength().get().value();
            danger *= 1f + ModularTuning.TANK_BANDS_GAIN * bandYield / (bandYield + shellYield);
        }
        Material vm = mat(build.fill(S_TANK_VALVE), data, materials);
        float relief = vm == null ? 0f : volume * ModularTuning.TANK_RELIEF_PER_ROOM
                * (1f - ModularTuning.VALVE_CORROSION_LOSS * (1f - vm.corrosionResistance().orElse(0.5f)));
        return Optional.of(new TankSpec(volume, danger, danger * ModularTuning.TANK_CRITICAL_OVER_DANGER, steel, relief));
    }

    /** The propeller a build makes: see the design overload. */
    public static Optional<io.github.soundgoodizerfan.feedback.vehicle.air.PropDesign> propeller(GearBuild build, GearData data,
                                                                                                  Map<ResourceLocation, Material> materials) {
        GearType type = data.types().get(build.type());
        GearBuild.Fill hub = build.fill(S_PROP_HUB), blades = build.fill(S_PROP_BLADES);
        if (hub == null || blades == null || !allSuit(build, type, data, materials))
            return Optional.empty();
        int count = Math.round(param(type, hub, "blades", 3f));
        int diameter = Math.round(view(blades, data).axis("diameter"));
        int pitch = Math.round(param(type, blades, "pitch", 1f));
        float mass = io.github.soundgoodizerfan.feedback.vehicle.air.PropDesign.massMu(count, diameter,
                meanDensity(build, data, materials, S_PROP_HUB, S_PROP_BLADES),
                1f + ModularTuning.PROP_HUB_MASS_PER_BLADE * (count - ModularTuning.PROP_HUB_MASS_REF_BLADES));
        return Optional.of(new io.github.soundgoodizerfan.feedback.vehicle.air.PropDesign(count, diameter, pitch, GearBake.main(blades, data), mass,
                build.fill(S_PROP_SERVO) != null));
    }

    /** The gearbox a build makes: see the design overload. */
    public static Optional<io.github.soundgoodizerfan.feedback.vehicle.transmission.TransmissionDesign> gearbox(GearBuild build, GearData data,
                                                                                                             Map<ResourceLocation, Material> materials) {
        GearType type = data.types().get(build.type());
        GearBuild.Fill gears = build.fill(S_GEAR_SET), synchro = build.fill(S_GEAR_SYNCHRO), box = build.fill(S_GEAR_CASE);
        if (gears == null || synchro == null || box == null || !allSuit(build, type, data, materials))
            return Optional.empty();
        GearBake.View gv = view(gears, data);
        int count = Math.round(param(type, gears, "gears", 4f));
        java.util.List<Integer> steps = new java.util.ArrayList<>();
        for (int g = 1; g <= count; g++)
            steps.add(Math.round(gv.axis("g" + g) * io.github.soundgoodizerfan.feedback.vehicle.transmission.TransmissionDesign.PER_UNIT));
        float wear = param(type, synchro, "wear", 1f) * param(type, box, "wear", 1f);
        float mass = io.github.soundgoodizerfan.feedback.vehicle.transmission.TransmissionDesign.massMu(count,
                meanDensity(build, data, materials, S_GEAR_SET, S_GEAR_SYNCHRO, S_GEAR_CASE), param(type, synchro, "mass", 1f) * param(type, box, "mass", 1f));
        return Optional.of(new io.github.soundgoodizerfan.feedback.vehicle.transmission.TransmissionDesign(steps, GearBake.main(gears, data), wear, mass));
    }

    /** The dynamotor a build makes: see the design overload. */
    public static Optional<MachineSpec> machine(GearBuild build, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.types().get(build.type());
        GearBuild.Fill frame = build.fill(S_MACHINE_FRAME), winding = build.fill(S_MACHINE_WINDING), core = build.fill(S_MACHINE_CORE),
                housing = build.fill(S_MACHINE_HOUSING);
        if (frame == null || winding == null || core == null || housing == null)
            return Optional.empty();
        Material wm = mat(winding, data, materials), cm = mat(core, data, materials), hm = mat(housing, data, materials);
        if (wm == null || cm == null || hm == null || wm.get(MaterialFacets.AMPACITY).isEmpty() || hm.thermal().conductivity().isEmpty())
            return Optional.empty();
        float size = stockCells(view(frame, data));
        float su = interp(size, ModularTuning.FRAME_CELLS, ModularTuning.FRAME_SU);
        float mass = interp(size, ModularTuning.FRAME_CELLS, ModularTuning.FRAME_MASS);
        float area = interp(size, ModularTuning.FRAME_CELLS, ModularTuning.FRAME_AREA);
        int wireCells = stockCells(view(winding, data));
        int windingStep = nearest(wireCells, ModularTuning.WINDING_CELLS);
        VoltageBand windingBand = ModularTuning.WINDING_BAND[windingStep];
        float ratedRpm = ModularTuning.WINDING_RATED_RPM[windingStep];
        float suPerAmp = io.github.soundgoodizerfan.feedback.core.unit.Power.ofEuPerTick(ElectricRules.packetEu(windingBand)).torqueAt(new io.github.soundgoodizerfan.feedback.core.unit.Rpm(ratedRpm)).value();
        GearBuild.Fill bearing = build.fill(S_MACHINE_BEARING);
        GearBake.View bv = view(bearing, data);
        su *= bv == null ? 1f : bv.variant().map(v -> v.params().getOrDefault("su_mult", 1f)).orElse(1f);
        float friction = bv == null ? 0f : bv.variant().map(v -> v.params().getOrDefault("friction", 0f)).orElse(0f);
        Material balls = bearing == null ? null : slotMaterial(S_MACHINE_BEARING, bearing, "balls", materials);
        if (balls != null && bearing.materials().containsKey("balls"))
            friction *= friction(balls) / ModularTuning.BEARING_REF_FRICTION;
        float amps = Math.min(su / suPerAmp, wm.get(MaterialFacets.AMPACITY).get() * wireCells * FTuning.WINDING_AMPS_PER_AMPACITY);
        float drop = wm.electrical().drop().orElse(0f) * wireCells * ModularTuning.WINDING_BLOCKS_PER_CELL;
        float leak = hm.thermal().conductivity().get().workPerTickPerTu() * area * ModularTuning.MACHINE_SHED_PER_CONDUCTIVITY;
        GearBuild.Fill cooling = build.fill(S_MACHINE_COOLING);
        Material km = mat(cooling, data, materials);
        if (km != null && km.thermal().conductivity().isPresent())
            leak += km.thermal().conductivity().get().workPerTickPerTu() * view(cooling, data).volume() * ModularTuning.COOLING_SHED_PER_LS;
        float service = hm.thermal().serviceTemperature().map(Tu::value).orElse(FTuning.MACHINE_SERVICE_TU);
        return Optional.of(new MachineSpec(su, ratedRpm, amps, windingBand, mass, leak, service, drop,
                cm.electrical().coreLoss().orElse(FTuning.CORE_LOSS_DEFAULT) + friction, cooling != null && cooling.form().equals("pipe")));
    }

    /** Which step of the wear ladder {@code worn} (0 new to 1 spent) is on. */
    public static int wearStep(float worn) {
        int step = 0;
        for (float edge : ModularTuning.WEAR_STEPS)
            if (worn >= edge)
                step++;
        return step;
    }

    /**
     * A hafted tool with no haft: only a hammer head stands alone (the head a machine takes); any other head with no
     * haft is a required part missing, not a tool.
     */
    public static boolean needsHaft(GearBuild build, GearType planned) {
        return !planned.heads().isEmpty() && build.fill("haft") == null
                && planned.heads().stream().map(build::fill).anyMatch(p -> p != null && !p.part().getPath().equals("hammer_head"));
    }

    /**
     * The joint figure of each pair of sockets ({@code pairs}, socket names), the load a pair carries over what it can carry, 1 being its limit,
     * for the Blueprint Table to colour each link by its own value. A swung tool's load is the whole item's leverage; a bow's pair of limbs and string is
     * its {@code JOINT}; any other pair carries the lighter part's mass at {@link ModularTuning#JOINT_STATIC_LEVER} against the weaker part's
     * strength. A pair with a part not drawn, or a material missing, reads 0.
     */
    public static float[] joints(GearBuild build, GearType type, Map<ResourceLocation, Material> materials, List<String[]> pairs) {
        float[] out = new float[pairs.size()];
        GearData data = GearData.known();
        Map<String, Material> by = new java.util.HashMap<>();
        for (Map.Entry<String, List<GearBuild.Fill>> e : build.sockets().entrySet())
            for (GearBuild.Fill p : e.getValue()) {
                Material m = mat(p, data, materials);
                if (m == null || !type.sockets().containsKey(e.getKey()))
                    return out;
                by.putIfAbsent(e.getKey(), m);
            }
        String behaviour = type.behaviour();
        boolean swung = build.fill("haft") != null;
        List<String> heads = type.heads().isEmpty() ? List.of(type.wearing()) : type.heads();
        float load = 0, binding = 0;
        if (swung) {
            float weakest = Float.MAX_VALUE;
            for (Map.Entry<String, List<GearBuild.Fill>> e : build.sockets().entrySet()) {
                Material m = by.get(e.getKey());
                if (e.getKey().equals("binding") || e.getKey().equals("edge_guard"))
                    binding += jointStrength(e.getKey(), build.fill(e.getKey()), m, data);
                else if (e.getKey().equals("guard"))
                    binding += ModularTuning.GUARD_JOINT_SHARE * strength(m);
                else if (e.getKey().equals("haft") || heads.contains(e.getKey()))
                    weakest = Math.min(weakest, strength(m));
            }
            float joint = GearBehaviours.bake(build, data, materials, 0, build.edge(), false).getOrDefault("joint", 0f);
            load = joint * ModularTuning.JOINT_K * (weakest + binding);
        }
        for (int i = 0; i < out.length; i++) {
            GearBuild.Fill pa = build.fill(pairs.get(i)[0]), pb = build.fill(pairs.get(i)[1]);
            if (pa == null || pb == null)
                continue;
            Material ma = by.get(pairs.get(i)[0]), mb = by.get(pairs.get(i)[1]);
            if (behaviour.equals("bow") || behaviour.equals("crossbow")) {
                boolean aString = pairs.get(i)[0].equals("string"), bString = pairs.get(i)[1].equals("string");
                if (aString != bString) {
                    float drive = strength(aString ? mb : ma), string = strength(aString ? ma : mb);
                    out[i] = string > 0 ? drive / (ModularTuning.STRING_SHARE * string) : 0f;
                    continue;
                }
            }
            float held = Math.min(jointStrength(pairs.get(i)[0], pa, ma, data), jointStrength(pairs.get(i)[1], pb, mb, data));
            if (swung) {
                boolean headOnHandle = (pairs.get(i)[0].equals("haft") && heads.contains(pairs.get(i)[1])) || (pairs.get(i)[1].equals("haft") && heads.contains(pairs.get(i)[0]));
                float capacity = ModularTuning.JOINT_K * (held + (headOnHandle ? binding : 0f));
                out[i] = capacity > 0 ? load / capacity : 0f;
            } else {
                float hung = Math.min(mass(type.sockets().get(pairs.get(i)[0]), pa, materials), mass(type.sockets().get(pairs.get(i)[1]), pb, materials));
                float capacity = ModularTuning.JOINT_K * held;
                out[i] = capacity > 0 ? hung * ModularTuning.JOINT_STATIC_LEVER / capacity : 0f;
            }
        }
        return out;
    }

    /** The strength a joint can lean on in {@code m}: a binding or an edge guard counts for its share of its own strength, any other part for all of it. */
    private static float jointStrength(String socket, GearBuild.Fill p, Material m, GearData data) {
        if (socket.equals("binding") || socket.equals("edge_guard")) {
            GearBake.View v = view(p, data);
            float wraps = v != null && v.axes().containsKey("wraps") ? 1f + ModularTuning.BINDING_JOINT_PER_WRAP * (v.axis("wraps") - 1f)
                    : v == null ? 1f : v.param("joint_mult", v.part().params().getOrDefault("joint_mult", 1f));
            return (m.kind().filter(k -> k == Material.Kind.METAL).isPresent() ? ModularTuning.PINNED_SHARE : ModularTuning.WRAPPED_SHARE)
                    * strength(m) * wraps;
        }
        return strength(m);
    }

    /**
     * {@code zone} as the part was made: a section {@code thickness} times the standard (thin bites,
     * thick resists chipping), and a forging flaw, each step of which costs toughness.
     */
    public static Zone section(Zone zone, float thickness, int flaw) {
        if (thickness == 1f && flaw == 0)
            return zone;
        return new Zone(zone.hardness(), zone.toughness() * thickness * (1f - ModularTuning.FLAW_TOUGHNESS_LOSS * flaw),
                zone.bite() * (float) Math.pow(thickness, -ModularTuning.SECTION_BITE_EXPONENT),
                zone.wear() * (1f - ModularTuning.FLAW_DURABILITY_LOSS * flaw));
    }

}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign.Part;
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
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.Filing;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.modular.item.ModularRespirator;
import io.github.soundgoodizerfan.feedback.modular.item.ModularTelescope;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBed;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFaces;
import io.github.soundgoodizerfan.feedback.modular.type.ModularHeads;
import io.github.soundgoodizerfan.feedback.modular.type.ModularNest;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;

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

    /**
     * The material in slot {@code name} of {@code part}: what it was filled with apart from the main slot, else the main material;
     * null when the part kind has no such slot. A slot never carries a trait: the bake reads its figures by name ({@code edge}, {@code lens}).
     */
    public static Material slotMaterial(ModularType.Role role, Part part, String name, Map<ResourceLocation, Material> materials) {
        ModularType.PartSlot slot = role.shapingOf(part).flatMap(sh -> sh.slot(name)).orElse(null);
        if (slot == null)
            return null;
        return part.measures().slot(name).map(s -> materials.get(s.material()))
                .orElseGet(() -> slot.standard().map(materials::get).orElse(materials.get(part.material())));
    }

    /**
     * {@code zone} with the part's {@code edge} slot inlaid, if it has one filled with another material than the body: the edge sets the
     * hardness it bites with, and its share of the part (the slot's {@code share}) of the toughness and wear, the body's strength
     * standing behind it -- a katana's trick, a hard edge on a tough spine.
     */
    /** A figure of a part read across its slots: each slot's material's, weighted by the slot's share of the part; the main material's alone for a part of one material. */
    static float blend(ModularType.Role role, Part part, Material main, Map<ResourceLocation, Material> materials,
                       java.util.function.ToDoubleFunction<Material> figure) {
        ModularType.Shaping sh = role.shapingOf(part).orElse(null);
        if (sh == null || sh.slots().size() < 2)
            return (float) figure.applyAsDouble(main);
        float sum = 0f;
        for (int i = 0; i < sh.slots().size(); i++) {
            Material m = i == 0 ? main : slotMaterial(role, part, sh.slots().get(i).name(), materials);
            sum += sh.shareOf(i) * (float) figure.applyAsDouble(m == null ? main : m);
        }
        return sum;
    }

    private static Zone withEdge(Zone zone, Material body, ModularType.Role role, Part part, Map<ResourceLocation, Material> materials) {
        Material edge = slotMaterial(role, part, "edge", materials);
        if (edge == null || edge == body)
            return zone;
        ModularType.Shaping shaping = role.shapingOf(part).orElseThrow();
        float share = shaping.shareOf(shaping.slots().indexOf(shaping.slot("edge").orElseThrow()));
        float h = zone.hardness() + (edge.hardness().value() - zone.hardness()) * ModularTuning.EDGE_SLOT_HARDNESS_SHARE;
        return new Zone(h, zone.toughness() + (toughness(edge) - zone.toughness()) * share,
                (float) Math.sqrt(h * strength(body)), zone.wear() + (competence(edge) - zone.wear()) * share);
    }

    /** The armour fittings a role's own metal works as, named by their trait wherever a role of another name carries one (an exo chin guard is a collar). */
    private static final java.util.Set<String> FITTINGS = java.util.Set.of("collar", "pauldron", "poleyn", "hobnails");

    /** Which armour fitting a role is: the fitting its trait names (an exo addon), else its own name (an analog collar, a battery bay). */
    public static String fitting(ModularType.Role role) {
        return FITTINGS.contains(role.trait()) ? role.trait() : role.name();
    }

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

    /** A material's hold on a hand, 0 to 1: its sliding friction (a file with none is taken as {@link GearTuning#GLOVE_GRIP_FRICTION_FALLBACK}). */
    private static float gripOf(Material m) {
        return GearTuning.saturate(m.mechanical().friction().orElse(GearTuning.GLOVE_GRIP_FRICTION_FALLBACK), GearTuning.GLOVE_GRIP_FRICTION_HALF);
    }

    /** 1 for a material that gives under the hand, falling to 0 as it hardens. */
    private static float soft(Material m) {
        return 1f - GearTuning.saturate(m.hardness().value(), GearTuning.HARDNESS_HALF);
    }

    /** Toughness, else the strength it would have stood on. */
    public static float toughness(Material m) {
        return m.mechanical().toughness().map(t -> t.value()).orElse(strength(m));
    }

    /**
     * How much of its competence a piece made whole keeps against cracking: a material tougher than
     * a fifth of its hardness keeps all of it, a brittle one (diamond, quartz) keeps the square of
     * what it has. A whole-diamond blade is therefore possible, bites well and shatters in use --
     * bad, never forbidden (philosophy 8); a diamond set in tougher metal ({@link #zone}) is not
     * whole, so does not pay it.
     */
    static float fracture(Material m) {
        float r = Math.min(1f, toughness(m) / (m.hardness().value() * ModularTuning.FRACTURE_RATIO));
        return r * r;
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
        return mix(new Zone(body.hardness().value(), toughness(body), competence(body), competence(body) * fracture(body)),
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
        return fracture(m) >= 1f ? Float.MAX_VALUE : toughness(m) * ModularTuning.CHIP_SLACK;
    }

    public static float bite(float competence, Edge edge) {
        float b = ModularTuning.BITE_BASE + ModularTuning.BITE_SLOPE * (float) Math.log(1 + competence);
        return Math.min(ModularTuning.BITE_MAX, Math.max(ModularTuning.BITE_MIN, b)) * edge.bite();
    }

    /**
     * The empty XP store a vessel design makes: its cells of stock times the material's {@code Material.xpStore}
     * capacitance is the ceiling, read at the material's top level. Points {@code held} (a rebake of a
     * filled vessel) stay, clamped to the new ceiling. Empty if the material states no {@code Material.xpStore}.
     */
    public static Optional<XpStore> xpStore(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials,
                                            XpStore held) {
        Part p = design.part(type.wearRole());
        Material m = p == null ? null : materials.get(p.material());
        if (m == null || m.xpStore().isEmpty())
            return Optional.empty();
        ModularType.Role role = type.roles().get(p.role());
        float cells = role.cells(p) * role.volumeScale(p);
        Material.XpCapacity x = m.xpStore().get();
        XpStore empty = XpStore.empty(Math.max(1, Math.round(cells * x.capacitance())), x.topLevel());
        return Optional.of(held == null ? empty : empty.with(held.points()));
    }

    /**
     * Whether {@code material} can fill {@code roleKey} of a {@code type} and still bake: a battery's plates must state a
     * {@code secondary_cell} and its case must insulate, a machine's winding must conduct and its housing state a conductivity, a vessel's body must hold experience, a charge's filler must be a chemical propellant, a spring gun's barrel, piston and spring must be metal (the spring with a yield strength). Other families take any material their role accepts.
     */
    public static boolean suits(ModularType type, String roleKey, Material material) {
        if (material.traits().contains(Material.Trait.ASSEMBLY))
            return false;
        boolean wear = roleKey.equals(type.wearRole());
        // A gun fitting must state what its physics reads: a suppressor's baffles a conductivity, a sleeve a conductor.
        if (type.family() == ModularType.Family.GUN || type.family() == ModularType.Family.ELECTRIC_GUN) {
            var shaping = type.roles().get(roleKey).part();
            var option = shaping.isEmpty() ? java.util.Optional.<io.github.soundgoodizerfan.feedback.weapon.GunOption>empty()
                    : io.github.soundgoodizerfan.feedback.weapon.GunOptions.ofForm(shaping.get().item().getPath());
            if (option.isPresent() && !io.github.soundgoodizerfan.feedback.weapon.FittingPhysics.suits(option.get(), material))
                return false;
        }
        return switch (type.family()) {
            case CELL -> wear ? isElectrode(material) : material.electrical().insulation().isPresent();
            case MACHINE -> switch (roleKey) {
                case MACHINE_WINDING -> material.ampacity().isPresent();
                case MACHINE_HOUSING -> material.thermal().conductivity().isPresent();
                default -> true;
            };
            case VESSEL -> !wear || material.xpStore().isPresent();
            case BELT -> !wear || (material.mechanical().friction().isPresent() && material.thermal().serviceTemperature().isPresent());
            case ENGINE -> engineMetal(material) && (!(roleKey.equals(ENGINE_PISTONS) || roleKey.equals(ENGINE_CRANK)) || material.mechanical().yieldStrength().isPresent())
                    && (!roleKey.equals(ENGINE_PLUG) || material.thermal().meltingPoint().isPresent());
            case GEARBOX -> engineMetal(material);
            // a module's wiring must conduct; its casing and core take any material their shapes accept
            case SUIT_MODULE -> switch (type.roles().get(roleKey).name()) {
                case "wiring" -> material.ampacity().isPresent();
                // a pump's pipework and a mask's skin are read by their conductivity, a winch drum by what it holds
                case "module_heatpump", "module_mask" -> material.thermal().conductivity().isPresent();
                case "module_winch" -> material.mechanical().yieldStrength().isPresent();
                // a blade housing takes the strain of every blow, so it needs a strength
                case "module_blade" -> material.mechanical().yieldStrength().isPresent();
                default -> true;
            };
            // a spring on an exo boot is rated by what it stores, a heat plate and a mask by their conductivity
            case ARMOUR -> switch (type.roles().get(roleKey).name()) {
                case "module_spring" -> material.mechanical().yieldStrength().isPresent();
                case "module_thermal" -> material.thermal().conductivity().isPresent();
                default -> true;
            };
            // a shell holds pressure by its yield strength: a metal that states none cannot be rated
            case BLOCK -> BlockFigures.suits(type, roleKey, material);
            case PRESSURE -> engineMetal(material) && material.mechanical().yieldStrength().isPresent();
            // a tube's envelope insulates and withstands heat, its cathode emits, its grid conducts, its plate sheds heat
            case TUBE -> TubeDesign.suits(roleKey, material);
            case ELEMENT -> ElementDesign.suits(type.roles().get(roleKey).name(), material);
            // a spectacle lens bends light too
            case ACCESSORY -> !type.roles().get(roleKey).name().equals("spectacle_lens") || material.refractiveIndex().isPresent();
            // a lens bends light: a material that states no refractive index cannot be one
            case TELESCOPE -> !type.roles().get(roleKey).name().endsWith("_lens") || material.refractiveIndex().isPresent();
            case PROPELLER -> engineMetal(material) && (!roleKey.equals(PROP_BLADES) || material.mechanical().yieldStrength().isPresent());
            // a spring gun's barrel, piston and spring are metal (the spring states a yield strength); its receiver takes any material
            // a pulse gun's seat must conduct (its conductor sets the ceiling of a pulse); its barrel, receiver and grip take any material
            case ELECTRIC_GUN -> !type.roles().get(roleKey).name().equals(ElectricGunSpec.SEAT) || material.ampacity().isPresent();
            case AIR_GUN -> {
                String name = type.roles().get(roleKey).name();
                yield name.equals(LauncherSpec.RECEIVER) || (engineMetal(material)
                        && (!name.equals(LauncherSpec.SPRING) || material.mechanical().yieldStrength().isPresent()));
            }
            // a caster's tank holds pressure by its yield strength: a metal that states none cannot be rated
            case CASTER -> !type.roles().get(roleKey).name().equals(CasterSpec.TANK) || material.mechanical().yieldStrength().isPresent();
            case CHARGE -> wear || !io.github.soundgoodizerfan.feedback.weapon.Blast.isFiller(type, roleKey) || material.propellant().isPresent();
            default -> true;
        };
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

    /**
     * The battery a design makes: the plate part's cells of stock (two plates to a cell, {@link FTuning#BATTERY_INGOTS_PER_CELL}, unless its variant's {@code ingots_per_cell} param says 1 or 4)
     * give the cell count, each plate its material's {@code eu_per_ingot}, and the case material's {@code insulation} is the
     * highest voltage it holds off. Empty if the plates state no {@code secondary_cell} or the case does not insulate.
     */
    public static Optional<CellSpec> cell(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials) {
        Part plates = design.part(type.wearRole());
        Part shell = design.parts().stream().filter(p -> !p.role().equals(type.wearRole())).findFirst().orElse(null);
        Material pm = plates == null ? null : materials.get(plates.material());
        Material cm = shell == null ? null : materials.get(shell.material());
        if (pm == null || cm == null || !isElectrode(pm) || cm.electrical().insulation().isEmpty())
            return Optional.empty();
        ModularType.Role role = type.roles().get(plates.role());
        // Size and count are axes: a cell is this many ingots of plate, and there are this many cells.
        int perCell = Math.max(1, Math.round(role.axis(plates, "cell_size")));
        int cells = Math.max(1, Math.round(role.axis(plates, "cell_count")));
        Material.SecondaryCell sc = pm.electrical().secondaryCell().orElse(PLAIN_PLATE);
        // The cathode is the second electrode (the anode is the main material): the pair's charge per ingot follows the gap between their potentials
        // (the anode's host potential when it states one), or the mean of the two stated figures when there is no gap to read.
        Material cathode = slotMaterial(role, plates, "cathode", materials);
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
        // The weaker electrode sets where the pair runs away: the lower trigger, the larger heat, a seal needed by either, the warmer floor.
        float runawayTu = Math.min(sc.runawayTu().orElse(Float.MAX_VALUE), cc.runawayTu().orElse(Float.MAX_VALUE));
        float runawayHeat = Math.max(sc.runawayHeat(), cc.runawayHeat());
        float floor = Math.max(sc.chargeFloorTu().orElse(-Float.MAX_VALUE), cc.chargeFloorTu().orElse(-Float.MAX_VALUE));
        return Optional.of(new CellSpec(cells, euPerIngot * perCell, sc, cm.electrical().insulation().get(),
                runawayTu, runawayHeat, sc.sealed() || cc.sealed(), floor,
                Math.min(pm.corrosionResistance().orElse(1f), cathode.corrosionResistance().orElse(1f))));
    }

    /**
     * The band a belt design makes: the band material's {@code mechanical.friction} times its construction's {@code grip} (a
     * textured face grips more, a link band less), plus a cleat's; and the hottest cargo it carries unharmed, the material's service
     * temperature times the construction's {@code heat}. Empty if the material states no friction or service temperature.
     */
    public static Optional<io.github.soundgoodizerfan.feedback.logistics.belt.BeltSpec> belt(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials) {
        Part band = design.part(type.wearRole());
        Material m = band == null ? null : materials.get(band.material());
        if (m == null || m.mechanical().friction().isEmpty() || m.thermal().serviceTemperature().isEmpty())
            return Optional.empty();
        var variant = type.roles().get(band.role()).variant(band);
        float grip = variant.map(v -> v.params().getOrDefault("grip", 1f)).orElse(1f);
        float heat = variant.map(v -> v.params().getOrDefault("heat", 1f)).orElse(1f);
        boolean cleat = design.parts().stream().anyMatch(p -> !p.role().equals(type.wearRole()));
        // A cleat bites by its own metal's friction against the standard.
        Material cm = design.parts().stream().filter(p -> !p.role().equals(type.wearRole())).map(p -> materials.get(p.material()))
                .filter(java.util.Objects::nonNull).findFirst().orElse(null);
        float cleatGrip = cm == null ? 1f : Math.max(ModularTuning.CLEAT_GRIP_MIN, Math.min(ModularTuning.CLEAT_GRIP_MAX,
                cm.mechanical().friction().orElse(ModularTuning.CLEAT_REF_FRICTION) / ModularTuning.CLEAT_REF_FRICTION));
        float friction = m.mechanical().friction().get() * grip + (cleat ? io.github.soundgoodizerfan.feedback.logistics.LogisticsTuning.CLEAT_GRIP * cleatGrip : 0f);
        return Optional.of(new io.github.soundgoodizerfan.feedback.logistics.belt.BeltSpec(band.material(), friction, m.thermal().serviceTemperature().get().value() * heat, cleat));
    }

    /** The role letters of the engine's four parts and the gearbox's three. */
    public static final String ENGINE_BLOCK = "K", ENGINE_PISTONS = "P", ENGINE_CRANK = "C", ENGINE_HEAD = "H", ENGINE_PLUG = "S";
    /** The role letters of the propeller's two parts. */
    public static final String PROP_HUB = "H", PROP_BLADES = "B", PROP_SERVO = "V";
    /** The role letter of the pressure vessel's shell. */
    public static final String TANK_SHELL = "S", TANK_BANDS = "B", TANK_VALVE = "V";
    public static final String GEAR_SET = "G", GEAR_SYNCHRO = "S", GEAR_CASE = "H";

    /** A weighed metal: what an engine or gearbox part is cast from. */
    private static boolean engineMetal(Material m) {
        return m.kind().orElse(null) == Material.Kind.METAL && m.density().muPerMb() > 0;
    }

    /** A shape param of {@code part}'s variant, else {@code fallback}. */
    static float param(ModularType type, Part part, String name, float fallback) {
        return type.roles().get(part.role()).paramOf(part, name, fallback);
    }

    /**
     * The mean density (Mu per mB) of the parts of {@code roles}, each part's cells of stock weighted by its own density (the share-weighted
     * mean of its slots where it has them): what a vehicle part's single weight formula multiplies its metal by. A part not in the design
     * counts for nothing; 0 when none is there.
     */
    private static float meanDensity(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials, String... roles) {
        Map<ResourceLocation, Material> outer = TABLE.get();
        TABLE.set(materials);
        try {
            float have = 0, cells = 0;
            for (String r : roles) {
                Part p = design.part(r);
                Material m = p == null ? null : materials.get(p.material());
                if (m == null)
                    continue;
                int c = stockCells(type.roles().get(r), p);
                have += c * density(type.roles().get(r), p, m);
                cells += c;
            }
            return cells == 0 ? 0f : have / cells;
        } finally {
            if (outer == null)
                TABLE.remove();
            else
                TABLE.set(outer);
        }
    }

    /**
     * The engine a design makes. The pistons' variant is the cylinder count and their {@code bore} dim the bore; the crank's
     * {@code stroke} dim the stroke; the head's {@code compression} param (0 low, 1 medium, 2 high) the compression, with its
     * own {@code torque}; the plug's metal its life and fouling; the block's layout a {@code torque}, {@code rev} and {@code mass}; the crank's build a {@code rev}. The
     * pistons' metal is the engine's (it sets the rev limit); a crank of a weaker metal than the pistons caps the revs by the
     * square root of its specific strength against theirs, and the other parts' metals weigh the engine. Empty if a part is
     * missing or is not a weighed metal (the pistons and crank need a yield strength too).
     */
    public static Optional<io.github.soundgoodizerfan.feedback.vehicle.engine.EngineDesign> engine(ModularDesign design, ModularType type,
                                                                                                     Map<ResourceLocation, Material> materials) {
        Part block = design.part(ENGINE_BLOCK), pistons = design.part(ENGINE_PISTONS), crank = design.part(ENGINE_CRANK), head = design.part(ENGINE_HEAD), plug = design.part(ENGINE_PLUG);
        if (block == null || pistons == null || crank == null || head == null || plug == null)
            return Optional.empty();
        Material pm = materials.get(pistons.material()), cm = materials.get(crank.material());
        for (Part p : design.parts()) {
            Material m = materials.get(p.material());
            if (m == null || !suits(type, p.role(), m))
                return Optional.empty();
        }
        int cylinders = Math.round(param(type, pistons, "cylinders", 4f));
        int bore = Math.round(type.roles().get(ENGINE_PISTONS).axis(pistons, "bore"));
        int stroke = Math.round(type.roles().get(ENGINE_CRANK).axis(crank, "stroke"));
        var compression = io.github.soundgoodizerfan.feedback.vehicle.engine.EngineDesign.Compression.values()[
                Math.max(0, Math.min(2, Math.round(param(type, head, "compression", 1f))))];
        float torque = param(type, block, "torque", 1f)
                * (ModularTuning.ENGINE_HEAD_TORQUE_LOW + ModularTuning.ENGINE_HEAD_TORQUE_PER_COMPRESSION * param(type, head, "compression", 1f));
        float rev = param(type, block, "rev", 1f) * param(type, crank, "rev", 1f);
        float pSpec = (float) Math.sqrt(pm.mechanical().yieldStrength().get().value() / pm.density().muPerMb());
        float cSpec = (float) Math.sqrt(cm.mechanical().yieldStrength().get().value() / cm.density().muPerMb());
        rev *= Math.min(1f, cSpec / pSpec);
        // The one weight formula (EngineDesign#massMu): displacement of metal at the mean density of block, crank and head.
        float mass = io.github.soundgoodizerfan.feedback.vehicle.engine.EngineDesign.massMu(cylinders, bore, stroke,
                meanDensity(design, type, materials, ENGINE_BLOCK, ENGINE_CRANK, ENGINE_HEAD), param(type, block, "mass", 1f));
        // The plug's electrode metal: a higher melting point resists spark erosion (life), a conductive one runs cold and fouls.
        Material em = materials.get(plug.material());
        float life = Math.clamp(em.thermal().meltingPoint().get().value() / VehicleTuning.PLUG_REFERENCE_MELT_TU,
                VehicleTuning.PLUG_LIFE_RATIO[0], VehicleTuning.PLUG_LIFE_RATIO[1]) * VehicleTuning.PLUG_LIFE_TICKS;
        float foul = Math.clamp(em.thermal().conductivity().map(c -> c.workPerTickPerTu() / VehicleTuning.PLUG_REFERENCE_CONDUCTIVITY).orElse(1f),
                VehicleTuning.PLUG_FOUL_RATIO[0], VehicleTuning.PLUG_FOUL_RATIO[1]);
        return Optional.of(new io.github.soundgoodizerfan.feedback.vehicle.engine.EngineDesign(cylinders, bore, stroke, pistons.material(),
                compression, torque, rev, mass, life, foul));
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
     * The pressure vessel a design makes. The shell's variant is its shape ({@code rating}: how well it carries a load for its wall,
     * a flat box poorly, a sphere twice a cylinder; {@code fill}: how much of the block's cube the room takes), its {@code wall}
     * dim the thickness in cm. A thick wall holds more and leaves less room: the rating is the metal's yield strength times the
     * wall over the inner radius ({@code (50 - wall)} cm), the room is the cube left inside. Empty if the metal states no yield.
     */
    public static Optional<TankSpec> tank(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials) {
        Part shell = design.part(TANK_SHELL);
        if (shell == null)
            return Optional.empty();
        Material m = materials.get(shell.material());
        if (m == null || !suits(type, TANK_SHELL, m))
            return Optional.empty();
        float wall = type.roles().get(TANK_SHELL).axis(shell, "wall");
        float inner = Math.max(1f, ModularTuning.TANK_HALF_CM - wall);
        float rating = param(type, shell, "rating", 1f);
        float fill = param(type, shell, "fill", 1f);
        float danger = ModularTuning.TANK_PU_PER_STRESS * m.mechanical().yieldStrength().get().value() * rating * wall / inner;
        float room = 2f * inner / (2f * ModularTuning.TANK_HALF_CM);
        float volume = ModularTuning.TANK_CUBE_MB * fill * room * room * room;
        float steel = m.density().muPerMb() * wall / ModularTuning.TANK_REF_WALL_CM;
        // Bands (an addon): hoop bands of their own metal share the load, the more the stronger they are against the shell.
        Part bands = design.part(TANK_BANDS);
        Material bm = bands == null ? null : materials.get(bands.material());
        if (bm != null && bm.mechanical().yieldStrength().isPresent()) {
            float shellYield = m.mechanical().yieldStrength().get().value(), bandYield = bm.mechanical().yieldStrength().get().value();
            danger *= 1f + ModularTuning.TANK_BANDS_GAIN * bandYield / (bandYield + shellYield);
        }
        // A relief valve (an addon) vents a share of the room a tick near the danger line, so a pump that outruns the leak still cannot burst it.
        // The seat's metal decides whether it still lifts clean: a corroded seat sticks and weeps.
        Part valve = design.part(TANK_VALVE);
        Material vm = valve == null ? null : materials.get(valve.material());
        float relief = vm == null ? 0f : volume * ModularTuning.TANK_RELIEF_PER_ROOM
                * (1f - ModularTuning.VALVE_CORROSION_LOSS * (1f - vm.corrosionResistance().orElse(0.5f)));
        return Optional.of(new TankSpec(volume, danger, danger * ModularTuning.TANK_CRITICAL_OVER_DANGER, steel, relief));
    }

    /**
     * The propeller a design makes. The hub's variant is the blade count ({@code blades}) and its {@code mass}; the blades' variant
     * is the pitch (0 fine, 1 medium, 2 coarse) and their {@code diameter} dim the sweep in cm. The blades' metal is the
     * propeller's (it sets the tip speed it survives); the hub's metal weighs it. Empty if a part is missing or a metal does not suit.
     */
    public static Optional<io.github.soundgoodizerfan.feedback.vehicle.air.PropDesign> propeller(ModularDesign design, ModularType type,
                                                                                                  Map<ResourceLocation, Material> materials) {
        Part hub = design.part(PROP_HUB), blades = design.part(PROP_BLADES);
        if (hub == null || blades == null)
            return Optional.empty();
        for (Part p : design.parts()) {
            Material m = materials.get(p.material());
            if (m == null || !suits(type, p.role(), m))
                return Optional.empty();
        }
        Material bm = materials.get(blades.material());
        int count = Math.round(param(type, hub, "blades", 3f));
        int diameter = Math.round(type.roles().get(PROP_BLADES).axis(blades, "diameter"));
        int pitch = Math.round(param(type, blades, "pitch", 1f));
        // The one weight formula (PropDesign#massMu): a hub (bigger with more blades) and the blades' length, at the mean density of hub and blades.
        float mass = io.github.soundgoodizerfan.feedback.vehicle.air.PropDesign.massMu(count, diameter,
                meanDensity(design, type, materials, PROP_HUB, PROP_BLADES),
                1f + ModularTuning.PROP_HUB_MASS_PER_BLADE * (count - ModularTuning.PROP_HUB_MASS_REF_BLADES));
        return Optional.of(new io.github.soundgoodizerfan.feedback.vehicle.air.PropDesign(count, diameter, pitch, blades.material(), mass, design.part(PROP_SERVO) != null));
    }

    /**
     * The gearbox a design makes. The gear set's variant is the gear count and its axes {@code g1} to {@code g6} the ratios (in
     * steps of 0.05, the grain of a transmission); the gear set's metal is the box's, which sets how fast a shift at speed wears it;
     * the synchronisers and the case each multiply the wear ({@code wear}) and the weight ({@code mass}), the other parts' metals
     * weighing it too. Empty if a part is missing or is not a weighed metal.
     */
    public static Optional<io.github.soundgoodizerfan.feedback.vehicle.transmission.TransmissionDesign> gearbox(ModularDesign design, ModularType type,
                                                                                                             Map<ResourceLocation, Material> materials) {
        Part gears = design.part(GEAR_SET), synchro = design.part(GEAR_SYNCHRO), box = design.part(GEAR_CASE);
        if (gears == null || synchro == null || box == null)
            return Optional.empty();
        for (Part p : design.parts()) {
            Material m = materials.get(p.material());
            if (m == null || !suits(type, p.role(), m))
                return Optional.empty();
        }
        ModularType.Role role = type.roles().get(GEAR_SET);
        int count = Math.round(param(type, gears, "gears", 4f));
        java.util.List<Integer> steps = new java.util.ArrayList<>();
        for (int g = 1; g <= count; g++)
            steps.add(Math.round(role.axis(gears, "g" + g) * io.github.soundgoodizerfan.feedback.vehicle.transmission.TransmissionDesign.PER_UNIT));
        float wear = param(type, synchro, "wear", 1f) * param(type, box, "wear", 1f);
        // The one weight formula (TransmissionDesign#massMu): metal per gear at the mean density of gear set, synchronisers and case.
        float mass = io.github.soundgoodizerfan.feedback.vehicle.transmission.TransmissionDesign.massMu(count,
                meanDensity(design, type, materials, GEAR_SET, GEAR_SYNCHRO, GEAR_CASE), param(type, synchro, "mass", 1f) * param(type, box, "mass", 1f));
        return Optional.of(new io.github.soundgoodizerfan.feedback.vehicle.transmission.TransmissionDesign(steps, gears.material(), wear, mass));
    }

    /** The role letters of the dynamotor's four parts. */
    public static final String MACHINE_FRAME = "F", MACHINE_WINDING = "W", MACHINE_CORE = "C", MACHINE_HOUSING = "H", MACHINE_BEARING = "B", MACHINE_COOLING = "K";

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

    /** The cells of stock a part of {@code role} was shaped from: its variant's, else the standard shape's. */
    /**
     * What a powered-suit fitting gives the piece it is on: the servo's drive and loss come off its winding conductor (ampacity and
     * drop, as a machine's winding does), the gauge's step off its lens glass (the clearer, the finer, as a carried lens does), the sensor
     * head's reach off its cells of fibre, and the bay is the plate that holds the battery. A piece with none bakes zero.
     */
    private static void suitFitting(Map<Fig, Float> f, ModularType type, ModularType.Role role, Part part, Material m) {
        switch (role.name()) {
            // the clearer the finer, and a soft glass scratches and loses some of the step
            case "gauge" -> f.put(Fig.SUIT_GAUGE, Math.min(1f, 0.5f + 5f * m.separation().reflectivity().orElse(0.2f))
                    * (1f - ModularTuning.GAUGE_SCRATCH_LOSS * soft(m)));
            case "battery_bay" -> f.put(Fig.SUIT_BAY, 1f);
            // the module held in an upgrade slot: its mechanism, how strongly it works, its tuned axis, supports, wiring and second figure, written under the slot's index
            case "upgrade", "upgrade_2", "upgrade_3", "upgrade_4" -> {
                ModularFigures held = ModularNest.figures(part);
                int slot = Math.max(0, Math.min(Fig.ATTACHMENTS - 1, Math.round(role.params().getOrDefault("slot", 1f)) - 1));
                if (held != null && held.get(Fig.SUIT_ATT_1) > 0f) {
                    f.put(Fig.att(slot), held.get(Fig.SUIT_ATT_1));
                    f.put(Fig.pow(slot), held.get(Fig.SUIT_POW_1));
                    f.put(Fig.arg(slot), held.get(Fig.SUIT_ARG_1));
                    f.put(Fig.sup(slot), held.get(Fig.SUIT_SUP_1));
                    f.put(Fig.wir(slot), held.get(Fig.SUIT_WIR_1));
                    f.put(Fig.xtr(slot), held.get(Fig.SUIT_XTR_1));
                    f.merge(Fig.SUIT_SENSE, held.get(Fig.SUIT_SENSE), Math::max);
                    f.merge(Fig.SUIT_LOSS, held.get(Fig.SUIT_LOSS), Math::max);
                }
            }
            default -> { }
        }
    }

    private static float wiringAmps(ModularType type, Map<String, Material> by, Part wiring) {
        return by.get("W").ampacity().orElse(0f) * stockCells(type.roles().get("W"), wiring);
    }

    private static final ThreadLocal<Boolean> DRAWING = ThreadLocal.withInitial(() -> false);

    /** Whether this thread is baking a drawing, which holds no components, no kneaded dough and no ladled serving: the bake reads a reference for each. */
    public static boolean drawing() {
        return DRAWING.get();
    }

    /** Sets whether this thread is baking a drawing (a blueprint's prediction), which has no components fitted. */
    public static void drawing(boolean on) {
        DRAWING.set(on);
    }

    /**
     * What a suit module is: <b>one mechanism</b> (a part of one kind, tuned by its axis) and how hard it works. The part's role params name the
     * mechanism ({@code module}) and the property of its material that makes it work, with the figure that is full strength; the material's share of
     * that figure is its power ({@code SUIT_POWER_MIN} to {@code SUIT_POWER_MAX}). The wiring caps it: its ampacity times cells, against what
     * the mechanism draws ({@code MECHANISM_AMPS}), is the share of full power an underfed module runs at, and its conductor sets how much of what is
     * drawn becomes waste ({@code SUIT_WIRING}). Empty with no mechanism part, or two (one module holds one mechanism).
     */
    private static Optional<Map<Fig, Float>> suitModule(ModularType type, Map<String, Material> by, ModularDesign design,
                                                         Map<ResourceLocation, Material> materials) {
        Part wiring = design.part("W");
        if (wiring == null || by.get("W") == null)
            return Optional.empty();
        float amps = wiringAmps(type, by, wiring);
        float fed = clamp(amps / ModularTuning.MECHANISM_AMPS, ModularTuning.WIRING_FED_FLOOR, 1f);
        // the support parts the module carries, each as a grade 0 to 1 read off the held item; an upgrade that needs one the module lacks is refused
        Map<String, Float> supports = new java.util.HashMap<>();
        Part motor = null;
        for (Part p : design.parts()) {
            String name = type.roles().get(p.role()).name();
            if (name.equals("controller") || name.equals("cell") || name.equals("motor")) {
                // a drawing holds no item: a fitted support reads at the drawn grade, the same as one the drawing leaves out
                supports.put(name, DRAWING.get() && p.sub().isEmpty() ? ModularTuning.DRAWN_SUPPORT_GRADE : supportGrade(name, p.sub()));
                if (name.equals("motor"))
                    motor = p;
            }
        }
        Part mech = null;
        for (Part p : design.parts()) {
            ModularType.Role role = type.roles().get(p.role());
            if (!role.name().startsWith("module_") || by.get(p.role()) == null || role.params().getOrDefault("module", 0f) <= 0f
                    && role.variant(p).map(v -> v.params().getOrDefault("module", 0f)).orElse(0f) <= 0f)
                continue;
            if (mech != null)
                return Optional.empty();
            mech = p;
        }
        if (mech == null)
            return Optional.empty();
        ModularType.Role role = type.roles().get(mech.role());
        // The part's figures come off its role's params, which its variant's params override.
        Map<String, Float> k = new java.util.HashMap<>(role.params());
        role.variant(mech).ifPresent(v -> k.putAll(v.params()));
        if (k.getOrDefault("module", 0f) <= 0f)
            return Optional.empty();
        float supported = 1f;
        for (String need : new String[] {"controller", "cell", "motor"})
            if (k.containsKey("needs_" + need)) {
                Float grade = supports.get(need);
                if (grade == null && DRAWING.get())
                    grade = ModularTuning.DRAWN_SUPPORT_GRADE;
                if (grade == null)
                    return Optional.empty();
                supported *= ModularTuning.SUPPORT_FLOOR + (1f - ModularTuning.SUPPORT_FLOOR) * grade;
            }
        Material m = by.get(mech.role());
        float power = partPower(k, m, role, mech, materials);
        float module = k.get("module");
        Map<Fig, Float> out = new EnumMap<>(Fig.class);
        // The part's tuned axis (a lens's focal length, an actuator's stroke) as a share of its range: the suit reads what it trades.
        String axis = io.github.soundgoodizerfan.feedback.suit.SuitModules.argAxis(Math.round(module));
        ModularType.Axis tuned = axis.isEmpty() ? null : role.axesFor(mech).get(axis);
        if (tuned != null && tuned.max() > tuned.min())
            out.put(Fig.SUIT_ARG_1, clamp((role.axis(mech, axis) - tuned.min()) / (tuned.max() - tuned.min()), 0f, 1f));
        int held = (supports.getOrDefault("controller", 0f) > 0f ? Fig.SUP_CONTROLLER : 0) | (supports.getOrDefault("cell", 0f) > 0f ? Fig.SUP_CELL : 0)
                | (supports.getOrDefault("motor", 0f) > 0f ? Fig.SUP_MOTOR : 0);
        out.put(Fig.SUIT_SUP_1, (float) held);
        out.put(Fig.SUIT_ATT_1, module);
        out.put(Fig.SUIT_POW_1, clamp(power * supported * fed, ModularTuning.SUIT_POWER_MIN, ModularTuning.SUIT_POWER_MAX));
        out.put(Fig.SUIT_WIR_1, ModularTuning.WIRING_WORST + (ModularTuning.WIRING_BEST - ModularTuning.WIRING_WORST) * (amps / (amps + ModularTuning.WIRING_HALF_AMPS)));
        // a motor held in the module falls short of its rating as waste heat; a module with none loses the floor
        float grade = motor == null ? 1f : supports.getOrDefault("motor", 0f);
        out.put(Fig.SUIT_LOSS, clamp(ModularTuning.SUIT_LOSS_FLOOR + (1f - grade) * ModularTuning.SUIT_LOSS_PER_GRADE_SHORT, 0f, ModularTuning.SUIT_LOSS_MAX));
        // the optic's thermal sensor: fibre cells (the lens works without it), the lead carrying the signal further each cell
        if (module == io.github.soundgoodizerfan.feedback.suit.SuitModules.OPTIC)
            for (Part p : design.parts()) {
                ModularType.Role r = type.roles().get(p.role());
                Material pm = by.get(p.role());
                if (r.name().equals("thermal_sensor") && pm != null)
                    out.merge(Fig.SUIT_SENSE, p.count() * (ModularTuning.SENSE_BASE + ModularTuning.SENSE_PER_AMPACITY
                            * GearTuning.saturate(pm.ampacity().orElse(0f), ModularTuning.FITTING_AMPACITY_HALF)), Float::sum);
            }
        // a winch's line: its material's strength sets how much load and how far it reels
        if (module == io.github.soundgoodizerfan.feedback.suit.SuitModules.WINCH) {
            Material line = slotMaterial(role, mech, "line", materials);
            float st = (line == null ? m : line).mechanical().yieldStrength().map(s -> s.value()).orElse(ModularTuning.GRAPPLE_FALLBACK_ST);
            out.put(Fig.SUIT_XTR_1, clamp(st * ModularTuning.GRAPPLE_RATING_PER_ST / ModularTuning.SUIT_LINE_REFERENCE, 0.2f, 1.5f));
        }
        // a blade's edge: the harder its material, the more of a blow it carries (and the less it wears against armour)
        if (module == io.github.soundgoodizerfan.feedback.suit.SuitModules.BLADE) {
            Material edge = slotMaterial(role, mech, "edge", materials);
            float h = (edge == null ? m : edge).hardness().value();
            out.put(Fig.SUIT_XTR_1, io.github.soundgoodizerfan.feedback.suit.SuitTuning.BLADE_EDGE_SOFT
                    + (io.github.soundgoodizerfan.feedback.suit.SuitTuning.BLADE_EDGE_HARD - io.github.soundgoodizerfan.feedback.suit.SuitTuning.BLADE_EDGE_SOFT)
                    * GearTuning.saturate(h, ModularTuning.IRON_CLASS_HARDNESS));
        }
        // a gun mount: which mount kind it is (its second figure), and the gun it holds must fit that kind by its receiver
        if (module == io.github.soundgoodizerfan.feedback.suit.SuitModules.MOUNT) {
            int kind = io.github.soundgoodizerfan.feedback.suit.SuitMounts.kindOf(role, mech);
            out.put(Fig.SUIT_XTR_1, (float) kind);
            for (Part p : design.parts())
                if (type.roles().get(p.role()).name().equals("mounted_gun") && !p.sub().isEmpty()
                        && (!io.github.soundgoodizerfan.feedback.suit.SuitMounts.fits(kind, io.github.soundgoodizerfan.feedback.suit.SuitMounts.receiver(p.sub()))
                        || io.github.soundgoodizerfan.feedback.suit.SuitMounts.beamOnly(kind) && !io.github.soundgoodizerfan.feedback.suit.SuitMounts.electric(p.sub())))
                    return Optional.empty();
        }
        return Optional.of(out);
    }

    /**
     * How strongly a mechanism part works, read off its material by the property its role's params name (the figure that is full strength),
     * 1 when the role names none. A bored part (a cylinder, a nozzle) works as well as its bore is cut to the size the upgrade wants: uncut or
     * overbored, it still works, only worse; the cut comes off the part (a drill, per Wu), never a gate. Shared by the modules and the plain parts.
     */
    private static float partPower(Map<String, Float> k, Material m, ModularType.Role role, Part p, Map<ResourceLocation, Material> materials) {
        float power = 1f;
        if (k.containsKey("thermal"))
            power = m.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f) / k.get("thermal");
        else if (k.containsKey("insulate"))
            // a mask hides heat: the worse the material conducts, the better it holds a body's heat in
            power = k.get("insulate") / Math.max(0.01f, m.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(1f));
        else if (k.containsKey("electric"))
            power = m.ampacity().orElse(0f) / k.get("electric");
        else if (k.containsKey("magnetic"))
            // an electromagnet's core: a ferromagnetic one carries the field, any other is a weak air-like core
            power = net.minecraft.util.Mth.lerp(m.separation().magnetism(), ModularTuning.NONMAGNETIC_CORE, 1f);
        else if (k.containsKey("inert"))
            // a dispenser holds medicine against the metal: the better it resists corrosion, the cleaner the dose
            power = m.corrosionResistance().orElse(0.2f) / k.get("inert");
        else if (k.containsKey("nozzle"))
            // a nozzle holds the flame it is lit with: its melting point against the reference flame the thruster burns at
            power = m.thermal().meltingPoint().map(t -> t.value()).orElse(0f) / k.get("nozzle");
        else if (k.containsKey("competence"))
            power = competence(m) / k.get("competence");
        else if (k.containsKey("drum"))
            // a winch drum takes the line's pull: strength against the reference
            power = strength(m) / k.get("drum");
        else if (k.containsKey("optic")) {
            // The glass reads: the lens set in the casing when there is one, else the part's own material. What it does not reflect it
            // passes, so clarity is one minus its reflectivity (and what it turns back is the glare it keeps out).
            Material lens = slotMaterial(role, p, "lens", materials);
            power = (1f - (lens == null ? m : lens).separation().reflectivity().orElse(0.2f)) / k.get("optic");
        } else if (k.containsKey("porous")) {
            // A bed of loose, open media: the lighter it packs, the more surface the air crosses.
            Material media = slotMaterial(role, p, "media", materials);
            power = k.get("porous") / Math.max(1e-3f, (media == null ? m : media).density().muPerMb());
        } else if (k.containsKey("stiff"))
            // a spring stores what its stock's stiffness lets it, the same strength a weapon's spring reads (SpringPart)
            power = strength(m) / k.get("stiff");
        else if (k.containsKey("grip"))
            power = m.mechanical().friction().orElse(0.5f) / k.get("grip");
        if (k.containsKey("bore_target") && role.axes().containsKey("bore")) {
            float want = k.get("bore_target"), cut = p.axis("bore", role.axes().get("bore").def());
            float closeness = Math.max(0f, 1f - Math.abs(cut - want) / want);
            power *= ModularTuning.BORE_FLOOR + (1f - ModularTuning.BORE_FLOOR) * closeness;
        }
        return power;
    }

    /**
     * How good the held support {@code name} is, 0 to 1, from the item's own state: a controller is its circuit's speed times its quiet, a
     * cell is the capacity its plates hold against {@code SUPPORT_CELL_HALF}, a motor the amps it is rated for against {@code SUPPORT_MOTOR_HALF}.
     * The item is read, never named, so any circuit, cell or motor works.
     */
    /** The grade a drawing's motor is baked at: a middling one. */
    private static final float DRAWN_MOTOR_GRADE = 0.5f;

    private static float supportGrade(String name, net.minecraft.world.item.ItemStack held) {
        switch (name) {
            case "controller" -> {
                io.github.soundgoodizerfan.feedback.process.Circuit c = io.github.soundgoodizerfan.feedback.process.Circuit.of(held);
                return c.live() ? clamp(c.speed() * (1f - c.noise()), 0f, 1f) : 0f;
            }
            case "cell" -> {
                net.minecraft.nbt.CompoundTag t = io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack.state(held);
                float cap = t == null ? 0f : io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack.effectiveCapacity(t);
                return cap / (cap + ModularTuning.SUPPORT_CELL_HALF);
            }
            default -> {
                net.minecraft.nbt.CompoundTag t = held.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.DYNAMOTOR.get());
                float amps = t == null ? 0f : t.getFloat("RatedAmps");
                return amps / (amps + ModularTuning.SUPPORT_MOTOR_HALF);
            }
        }
    }

    private static int stockCells(ModularType.Role role, Part part) {
        return Math.max(1, Math.round(role.cells(part) * role.volumeScale(part)));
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

    /** The name of the shape {@code part} was made in, the standard shape's base name when it has no variant. */
    private static String shapeName(ModularType.Role role, Part part) {
        return role.variant(part).map(ModularType.Variant::name).orElse("");
    }

    /**
     * The machine a design makes. The frame sets the torque ceiling, the thermal mass and the wall area; the winding sets its band
     * and rated speed (its shape) and the current its conductor carries (the {@code ampacity} times its cells of wire); the core's
     * {@code electrical.core_loss} and the winding's {@code drop} are heat; the housing's {@code thermal.conductivity} over the
     * frame's area is the shed to air, and a jacketed housing carries water. Empty if the winding does not conduct or the housing
     * states no conductivity.
     */
    public static Optional<MachineSpec> machine(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials) {
        Part frame = design.part(MACHINE_FRAME), winding = design.part(MACHINE_WINDING), core = design.part(MACHINE_CORE), housing = design.part(MACHINE_HOUSING);
        if (frame == null || winding == null || core == null || housing == null)
            return Optional.empty();
        Material wm = materials.get(winding.material()), cm = materials.get(core.material()), hm = materials.get(housing.material());
        if (wm == null || cm == null || hm == null || wm.ampacity().isEmpty() || hm.thermal().conductivity().isEmpty())
            return Optional.empty();
        // The frame's size is an axis in cells of stock; its ceiling, thermal mass and wall area are read between the three reference frames.
        float size = stockCells(type.roles().get(MACHINE_FRAME), frame);
        float su = interp(size, ModularTuning.FRAME_CELLS, ModularTuning.FRAME_SU);
        float mass = interp(size, ModularTuning.FRAME_CELLS, ModularTuning.FRAME_MASS);
        float area = interp(size, ModularTuning.FRAME_CELLS, ModularTuning.FRAME_AREA);
        // The winding's cells of wire pick its band and the speed it is built for: a discrete choice, the nearest reference winding.
        int windingStep = nearest(stockCells(type.roles().get(MACHINE_WINDING), winding), ModularTuning.WINDING_CELLS);
        VoltageBand windingBand = ModularTuning.WINDING_BAND[windingStep];
        float ratedRpm = ModularTuning.WINDING_RATED_RPM[windingStep];
        // Su each amp costs the shaft at the rated speed (what the old volts per RPM was).
        float suPerAmp = ElectricRules.packetEu(windingBand) / (ElectricTuning.EU_PER_SU_RPM * ratedRpm);
        // An optional bearing sets how much torque the rotor carries and how much friction heat it makes (a sleeve is cheap and warm,
        // a ball bearing runs cool, a roller bearing carries the most).
        Part bearing = design.part(MACHINE_BEARING);
        var bv = bearing == null ? Optional.<ModularType.Variant>empty() : type.roles().get(MACHINE_BEARING).variant(bearing);
        su *= bv.map(v -> v.params().getOrDefault("su_mult", 1f)).orElse(1f);
        float friction = bv.map(v -> v.params().getOrDefault("friction", 0f)).orElse(0f);
        // The balls (or rollers) set how much a bearing drags: their material's sliding friction against the reference.
        Material balls = bearing == null || bearing.measures().slot("balls").isEmpty() ? null : slotMaterial(type.roles().get(MACHINE_BEARING), bearing, "balls", materials);
        if (balls != null)
            friction *= balls.mechanical().friction().orElse(ModularTuning.BEARING_REF_FRICTION) / ModularTuning.BEARING_REF_FRICTION;
        int wireCells = stockCells(type.roles().get(MACHINE_WINDING), winding);
        float amps = Math.min(su / suPerAmp, wm.ampacity().get() * wireCells * FTuning.WINDING_AMPS_PER_AMPACITY);
        float drop = wm.electrical().drop().orElse(0f) * wireCells * ModularTuning.WINDING_BLOCKS_PER_CELL;
        float leak = hm.thermal().conductivity().get().workPerTickPerTu() * area * ModularTuning.MACHINE_SHED_PER_CONDUCTIVITY;
        // A cooling addon (plate fins, or pipe for a water jacket) sheds more: its material's conductivity over its volume.
        Part cooling = design.part(MACHINE_COOLING);
        Material km = cooling == null ? null : materials.get(cooling.material());
        if (km != null && km.thermal().conductivity().isPresent())
            leak += km.thermal().conductivity().get().workPerTickPerTu() * type.roles().get(MACHINE_COOLING).volume(cooling)
                    * ModularTuning.COOLING_SHED_PER_LS;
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
     * The figures {@code design} makes at {@code step} of wear, or empty if a part names a
     * material the table does not have (a datapack removed it).
     */
    public static Optional<ModularFigures> bake(ModularDesign design, ModularType type,
                                                Map<ResourceLocation, Material> materials, int step) {
        return bake(design, type, materials, step, null);
    }

    /**
     * A hafted tool with no haft: only a hammer head stands alone (the head a machine takes); any other head with no
     * haft is a required part missing, not a tool.
     */
    public static boolean needsHaft(ModularDesign design, ModularType planned) {
        return planned.family() == ModularType.Family.HAFTED && design.part("S") == null
                && design.parts().stream().anyMatch(p -> (p.role().equals("H") || p.role().equals("J") || p.role().equals("K"))
                        && !p.kind().equals("hammer_head"));
    }

    /** As {@link #bake(ModularDesign, ModularType, Map, int)}, for an item carrying {@code coat} (or none). */
    public static Optional<ModularFigures> bake(ModularDesign design, ModularType planned,
                                                Map<ResourceLocation, Material> materials, int step, Plating coat) {
        Map<ResourceLocation, Material> outer = TABLE.get();
        TABLE.set(materials);
        try {
            return bakeIn(design, planned, materials, step, coat);
        } finally {
            if (outer == null)
                TABLE.remove();
            else
                TABLE.set(outer);
        }
    }

    private static Optional<ModularFigures> bakeIn(ModularDesign design, ModularType planned,
                                                   Map<ResourceLocation, Material> materials, int step, Plating coat) {
        ModularType type = ModularFaces.view(planned, design);
        Map<String, Material> by = new java.util.HashMap<>();
        for (Part p : design.parts()) {
            Material m = materials.get(p.material());
            if (m == null || !type.roles().containsKey(p.role()))
                return Optional.empty();
            by.put(p.role(), m);
        }
        if (type.family() == ModularType.Family.DISH)
            return dish(design, type, materials, step);
        if (needsHaft(design, planned) || !planned.missing(design.parts().stream().map(Part::role).toList()).isEmpty())
            return Optional.empty();
        Part wearPart = design.part(type.wearRole());
        if (wearPart == null)
            return Optional.empty();
        if (type.family() == ModularType.Family.GUN)
            return gun(design, type, by, materials, step);
        if (type.family() == ModularType.Family.CHARGE)
            return charge(design, type, by, materials, step);
        Map<Fig, Float> f = new EnumMap<>(Fig.class);
        float worn = ModularTuning.WEAR_FACTOR[Math.min(step, ModularTuning.WEAR_FACTOR.length - 1)];
        Material edge = by.get(type.wearRole());
        boolean armour = type.family() == ModularType.Family.ARMOUR;
        Part setPart = design.parts().stream().filter(p -> type.roles().get(p.role()).set()).findFirst().orElse(null);
        // Armour studs cover a share of the plate by how many there are; a tip is the whole edge.
        float studs = setPart == null ? 0 : Math.min(ModularTuning.STUD_MAX,
                (armour ? io.github.soundgoodizerfan.feedback.modular.trait.Studded.count(type.roles().get(setPart.role()), setPart) : setPart.count()) * ModularTuning.STUD_SHARE);
        Zone zone = section(mix(withEdge(zone(edge, null, 1f, 1f), edge, type.roles().get(type.wearRole()), wearPart, materials), edge,
                setPart == null ? null : by.get(setPart.role()), armour ? studs : 1f, armour ? studs : ModularTuning.TIP_SHARE),
                type.roles().get(type.wearRole()).section(wearPart)
                * (setPart == null ? 1f : type.roles().get(setPart.role()).section(setPart)),
                // An attunement can cost the part toughness (keen) or buy it back (ward on a plate): flaws, as forging leaves them.
                Math.max(0, Math.min(ForgeRhythm.MAX_FLAW, wearPart.flaw() + Attunements.flawShift(design, wearPart, type.roles().get(type.wearRole()).name(), type.roles().get(type.wearRole()).cls())
                        // Coarse file marks left unpolished are stress risers: one flaw worse.
                        + (wearPart.measures().state(Filing.MARKS, 0f) >= ModularTuning.FILE_MARKS_FLAW_AT ? 1 : 0))));
        Material coatMetal = coat == null ? null : materials.get(coat.metal());
        float hold = coatMetal == null ? 0f : coatHold(coat);
        // A coat on armour is a skin of its metal over the whole plate; on a tool the edge is ground
        // bare, so a coat protects the flats from water and leaves the bite alone.
        if (armour)
            zone = mix(zone, edge, coatMetal, hold * ModularTuning.COAT_SURFACE_SHARE, hold * ModularTuning.COAT_SURFACE_SHARE);
        float comp = zone.bite();
        f.put(Fig.CORROSION, 1f - (1f - edge.corrosionResistance().orElse(0f))
                * (1f - hold * (coatMetal == null ? 0f : coatMetal.corrosionResistance().orElse(0f))));
        float durabilityComp = armour ? zone.wear() + ModularTuning.ARMOUR_DURABILITY_FLOOR : zone.wear();
        f.put(Fig.DURABILITY, (float) Math.max(1, Math.round(ModularTuning.DURABILITY_K * durabilityComp * type.wearLitres())));
        f.put(Fig.HARDNESS, zone.hardness());
        f.put(Fig.EDGE_TOUGHNESS, zone.toughness());
        switch (type.family()) {
            case DIG, BLADE, HAMMER -> melee(design, type, by, materials, zone, f, worn);
            case SHEARS -> {
                melee(design, type, by, materials, zone, f, worn);
                shears(design, type, by, f, worn);
            }
            case BOW, CROSSBOW -> {
                float drive = 0;
                float string = 0;
                float total = 0;
                float bind = 0, drag = 0;
                for (Part p : design.parts()) {
                    ModularType.Role r = type.roles().get(p.role());
                    total += mass(r, p, by.get(p.role()));
                    if (r.name().equals("binding"))
                        bind = GearTuning.saturate(strength(by.get(p.role())), ModularTuning.FITTING_STRENGTH_HALF);
                    else if (r.name().equals("magazine"))
                        drag = by.get(p.role()).mechanical().friction().orElse(0f);
                    if (r.name().equals("string"))
                        string = strength(by.get(p.role()));
                    else if (r.name().equals("limbs") || r.name().equals("prod"))
                        // A laminated limb (a bone back on a wood core) is as stiff as its layers together, each by its share.
                        drive = blend(r, p, by.get(p.role()), materials, m -> strength(m));
                }
                float held = Math.min(drive, ModularTuning.STRING_SHARE * string);
                float ratio = held / ModularTuning.DRAW_REFERENCE_STRENGTH;
                f.put(Fig.MASS, total);
                f.put(Fig.VELOCITY, clamp((float) Math.pow(ratio, ModularTuning.VELOCITY_EXPONENT) * worn,
                        ModularTuning.VELOCITY_MIN, ModularTuning.VELOCITY_MAX));
                f.put(Fig.DRAW, clamp(ModularTuning.DRAW_REFERENCE_TICKS * (float) Math.sqrt(ratio),
                        ModularTuning.DRAW_MIN_TICKS, ModularTuning.DRAW_MAX_TICKS) * (1f + ModularTuning.MAGAZINE_DRAW_PER_FRICTION * drag));
                // A binding that holds the limbs to the riser takes load off the joint; a strong one takes more.
                f.put(Fig.JOINT, string > 0 ? drive / (ModularTuning.STRING_SHARE * string) * (1f - ModularTuning.BINDING_JOINT_RELIEF * bind) : 0f);
                // A crossbow wears at its lock and at its prod: each metal's wear takes its share of the life.
                for (Part p : design.parts())
                    if (type.roles().get(p.role()).name().equals("prod"))
                        f.put(Fig.DURABILITY, (float) Math.max(1, Math.round(net.minecraft.util.Mth.lerp(ModularTuning.PROD_DURABILITY_SHARE, f.get(Fig.DURABILITY),
                                ModularTuning.DURABILITY_K * zone(by.get(p.role()), null, 1f, 1f).wear() * type.wearLitres()))));
            }
            case AIR_GUN -> {
                Optional<LauncherSpec> spec = LauncherSpec.of(design, type, materials);
                if (spec.isEmpty())
                    return Optional.empty();
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                LauncherSpec air = spec.get();
                f.put(Fig.MASS, total);
                f.put(Fig.SPRING_ENERGY, air.energy() * worn);
                f.put(Fig.AIR_EFFICIENCY, air.efficiency());
                f.put(Fig.VELOCITY, air.shot(ModularTuning.AIR_REF_DENSITY, 1f - worn).speed() / ModularTuning.AIR_BOW_ARROW_SPEED);
                f.put(Fig.DRAW, air.cockTicks());
                f.put(Fig.JOINT, air.load(0f));
                // The shared gun figures at a reference shell: what the gun pipeline reads (cycle, kick, sound, the HUD).
                float refKg = air.pelletLitres() * ModularTuning.AIR_REF_DENSITY;
                f.putAll(air.figures(refKg, air.energy() * (air.seat() == LauncherSpec.Seat.RESERVOIR ? ModularTuning.SEAT_RES_SPEND : 1f), total, 1f).figs());
                f.put(Fig.MASS, total);
            }
            case CASTER -> {
                Optional<CasterSpec> spec = CasterSpec.of(design, type, materials);
                if (spec.isEmpty())
                    return Optional.empty();
                CasterSpec caster = spec.get();
                f.put(Fig.MASS, caster.massKg());
                f.put(Fig.CASTER_CAPACITY, caster.capacityMb() * worn);
                f.put(Fig.CASTER_RATING, caster.danger() * worn);
                // At the pressure the walls hold (or a pump's steady head), of water: the stream the design can make at best.
                float head = caster.pump() ? caster.pumpPu() : caster.danger();
                float v = caster.speed(head, 1f);
                f.put(Fig.CASTER_REACH, caster.reach(v));
                f.put(Fig.CASTER_FLOW, caster.flow(v));
                f.put(Fig.CASTER_HEAD, caster.head());
                f.put(Fig.CASTER_RESIST, caster.weakestResist());
                f.put(Fig.CASTER_SERVICE, Math.min(caster.tankServiceTu(), 99999f));
                f.put(Fig.CASTER_PUMP_LOAD, caster.pump() ? caster.pumpOverWalls() : 0f);
                f.put(Fig.CASTER_DRIVE, !caster.pump() ? 0f : caster.electric() ? 2f : 1f);
                // The shared gun figures the pipeline reads (cycle, sound, the stance spread): a stream has no shot, only a tick's flow.
                f.putAll(new io.github.soundgoodizerfan.feedback.weapon.GunFigures(new io.github.soundgoodizerfan.feedback.core.unit.Pu(0f),
                        new io.github.soundgoodizerfan.feedback.core.unit.Pu(caster.danger()), v, 0f,
                        new io.github.soundgoodizerfan.feedback.core.unit.Mu(0.001f), new io.github.soundgoodizerfan.feedback.core.unit.Mu(caster.massKg()),
                        0f, 50, caster.spreadDeg(), 0f, 0.1f, 0f, 1f).figs());
                f.put(Fig.MASS, caster.massKg());
            }
            case ELECTRIC_GUN -> {
                Optional<ElectricGunSpec> spec = ElectricGunSpec.of(design, type, materials);
                if (spec.isEmpty())
                    return Optional.empty();
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                ElectricGunSpec egun = spec.get();
                f.put(Fig.MASS, total);
                f.put(Fig.SHOT_ENERGY, egun.pulseWork() * egun.seatMult() * worn);
                var hand = io.github.soundgoodizerfan.feedback.weapon.GunSpec.hand(design, type, materials);
                if (hand.core() != null || hand.bipod() != null) {
                    var brace = hand.braced();
                    f.put(Fig.BRACE_KICK, brace.kick());
                    f.put(Fig.BRACE_SPREAD, brace.spread());
                    var folded = hand.bracedFolded();
                    f.put(Fig.FOLDED_BRACE_KICK, folded.kick());
                    f.put(Fig.FOLDED_BRACE_SPREAD, folded.spread());
                }
                // The shared gun figures at an ordinary pulse: what the gun pipeline reads (cycle, kick, sound, the HUD).
                f.putAll(egun.figures(egun.pulseWork() * egun.seatMult(), total, egun.cycleTicks(false), 0f, 1f).figs());
                f.put(Fig.MASS, total);
                // What the fittings can take: the weakest one's service temperature and the wear a shot gives through the brake.
                float limit = Float.MAX_VALUE, wear = 0f;
                for (Part p : design.parts()) {
                    var option = p.kind().isEmpty() ? Optional.<io.github.soundgoodizerfan.feedback.weapon.GunOption>empty()
                            : io.github.soundgoodizerfan.feedback.weapon.GunOptions.ofForm(p.kind());
                    Material pm = by.get(p.role());
                    if (option.isEmpty() || pm == null || !io.github.soundgoodizerfan.feedback.weapon.FittingPhysics.suits(option.get(), pm))
                        continue;
                    var fp = io.github.soundgoodizerfan.feedback.weapon.FittingPhysics.of(option.get(), pm);
                    limit = Math.min(limit, fp.serviceTu());
                    wear += fp.erosion();
                }
                if (limit < Float.MAX_VALUE) {
                    f.put(Fig.FITTING_LIMIT, limit);
                    f.put(Fig.FITTING_WEAR, wear);
                }
            }
            case ARMOUR -> {
                Part plate = wearPart;
                float share = ModularTuning.armourShare(comp);
                ModularType.Role plateRole = type.roles().get(type.wearRole());
                float canonical = type.canonicalCounts().getOrDefault(type.wearRole(), plate.count());
                float cover = clamp(plateRole.cells(plate) * plateRole.volumeScale(plate) / Math.max(1f, canonical), 0f, ModularTuning.ARMOUR_COVER_MAX);
                float points = type.armourMax() * share * type.roles().get(type.wearRole()).factor(plate.form()) * cover
                        * plateRole.paramOf(plate, "armour_mult", 1f);
                float total = 0;
                // What a fitting's own metal adds: a hard collar stops a point, a tough pauldron takes the glancing blow, a poleyn
                // outlasts the knee's knocks, spurs bite and hobnails grip the ground, a bay's plate is armour over the cells.
                float pierce = 0, toughAdd = 0, durGain = 0, groundGrip = 0, paneArea = 0, paneHold = 0;
                ModularType.Role viewRole = null;
                Part viewPart = null;
                for (Part p : design.parts()) {
                    ModularType.Role r = type.roles().get(p.role());
                    Material pm = by.get(p.role());
                    total += mass(r, p, pm);
                    // an exo plate addon (a faceplate, greaves, a toe cap) is armour over the frame, by its competence and its role's share
                    float plateShare = r.params().getOrDefault("armour_share", 0f);
                    if (plateShare > 0f) {
                        float c = competence(pm);
                        points += type.armourMax() * plateShare * c / (c + ModularTuning.ARMOUR_HALF_COMPETENCE);
                    }
                    switch (fitting(r)) {
                        case "underlayer" -> {
                            // A foam gives under a blow and absorbs it: its crush energy pads as well as a harder lining's competence would.
                            float c = Math.max(competence(pm), pm.mechanical().crushEnergy().map(e -> e / ModularTuning.CRUSH_ENERGY_PER_COMPETENCE).orElse(0f));
                            // A shear-thickening lining (slime) is soft slowly and stiffens against a fast blow: the gain in its viscosity at speed is competence a blow meets.
                            c += pm.molten().shearThickening().orElse(0f) * ModularTuning.SHEAR_LINING_COMPETENCE;
                            // A thicker lining pads more (and weighs more, through its volume): the role's thickness axis against its default.
                            var thick = r.axesFor(p).get("thickness");
                            float pad = thick == null ? 1f : (float) Math.pow(r.axis(p, "thickness") / thick.def(), ModularTuning.LINING_THICKNESS_EXPONENT);
                            points += type.armourMax() * ModularTuning.LINING_SHARE * pad * c / (c + ModularTuning.ARMOUR_HALF_COMPETENCE);
                        }
                        case "view" -> {
                            paneHold = competence(pm) / (competence(pm) + ModularTuning.ARMOUR_HALF_COMPETENCE);
                            viewRole = r;
                            viewPart = p;
                        }
                        case "studs" -> pierce += ModularTuning.STUD_PIERCE * io.github.soundgoodizerfan.feedback.modular.trait.Studded.count(r, p);
                        case "battery_bay" -> {
                            float c = competence(pm);
                            points += type.armourMax() * ModularTuning.BAY_ARMOUR_SHARE * c / (c + ModularTuning.ARMOUR_HALF_COMPETENCE);
                        }
                        case "collar" -> pierce += ModularTuning.COLLAR_PIERCE * GearTuning.saturate(pm.hardness().value(), GearTuning.HARDNESS_HALF);
                        case "pauldron" -> toughAdd += ModularTuning.PAULDRON_TOUGHNESS * GearTuning.saturate(toughness(pm), GearTuning.TOUGHNESS_HALF);
                        case "poleyn" -> durGain += ModularTuning.POLEYN_DURABILITY * competence(pm) / (competence(pm) + ModularTuning.ARMOUR_HALF_COMPETENCE);
                        case "spurs" -> groundGrip += ModularTuning.SPUR_GRIP * GearTuning.saturate(pm.hardness().value(), GearTuning.HARDNESS_HALF);
                        case "hobnails" -> groundGrip += ModularTuning.HOBNAIL_GRIP_PER_FRICTION * pm.mechanical().friction().orElse(0f);
                        default -> { }
                    }
                    suitFitting(f, type, r, p, pm);
                    // an upgrade slot past the frame's count is refused; a frame with no count (ordinary armour) has the one
                    if (r.name().startsWith("upgrade") && Math.round(r.params().getOrDefault("slot", 1f)) > Math.round(plateRole.paramOf(plate, "upgrades", 1f)))
                        return Optional.empty();
                    if (r.name().startsWith("module_") || r.name().equals("filter"))
                        passivePart(f, r, p, pm, materials);
                }
                f.put(Fig.SUIT_SLOTS, plateRole.paramOf(plate, "upgrades", 1f));
                f.put(Fig.DURABILITY, (float) Math.max(1, Math.round(f.get(Fig.DURABILITY) * (1f + durGain))));
                f.put(Fig.MASS, total);
                // a view's glass holds the share of the face it covers as well as its own material does: glass takes the hit softer than the frame.
                // The share is a dome's own (the fishbowl, a frame param), else the fitted view's shape (the visor's own axis); a helm that
                // takes a view and has none is open-faced, that share of the face bare, and cannot seal.
                boolean dome = plateRole.paramOf(plate, "glass_area", 0f) > 0f;
                boolean takesView = type.roles().values().stream().anyMatch(x -> x.name().equals("view"));
                if (dome)
                    paneArea = paneHold == 0f ? 0f : clamp(plateRole.paramOf(plate, "glass_area", 0f) / 100f, 0f, 1f);
                else if (viewPart != null)
                    paneArea = clamp((viewRole.axesFor(viewPart).containsKey("glass_area") ? viewRole.axis(viewPart, "glass_area")
                            : viewRole.paramOf(viewPart, "glass_area", 0f)) / 100f, 0f, 1f);
                else if (takesView) {
                    paneArea = ModularTuning.OPEN_FACE_SHARE;
                    paneHold = 0f;
                }
                boolean sealable = dome || viewPart != null || !takesView;
                float window = 1f - paneArea * (1f - paneHold);
                points *= window;
                f.put(Fig.PIERCE_RESIST, clamp(share * cover * window * param(plateRole, plate, "pierce") + pierce, 0f, ModularTuning.PIERCE_RESIST_MAX));
                f.put(Fig.SEAL, sealable ? plateRole.paramOf(plate, "seal", 0f) : 0f);
                f.put(Fig.REACTOR, plateRole.paramOf(plate, "reactor", 0f));
                respire(f, type, design, by, worn);
                f.put(Fig.FIRE_CONDUCT, edge.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f) * plateRole.volume(plate));
                f.put(Fig.ARMOUR, points * worn);
                f.put(Fig.ARMOUR_TOUGHNESS, ModularTuning.TOUGHNESS_MAX * Math.max(0f,
                        (share - ModularTuning.TOUGHNESS_FROM_SHARE) / (1 - ModularTuning.TOUGHNESS_FROM_SHARE)) + toughAdd);
                // Boots meet the ground: a coat grippier than the plate under it plants the foot, a slicker one loses it.
                float grip = type.slot() != ModularType.Slot.FEET || coatMetal == null ? 0f
                        : hold * ModularTuning.COAT_GRIP_PER_FRICTION * (coatMetal.mechanical().friction().orElse(0f)
                        - edge.mechanical().friction().orElse(0f));
                f.put(Fig.KNOCKBACK_RESISTANCE, clamp((edge.density().muPerMb() - ModularTuning.KNOCKBACK_DENSITY_FLOOR)
                        * ModularTuning.KNOCKBACK_PER_DENSITY + grip + groundGrip, 0f, ModularTuning.KNOCKBACK_MAX));
                f.put(Fig.SLOW, clamp(Math.max(0f, total - ModularTuning.SLOW_FREE_MASS) * ModularTuning.SLOW_PER_KG,
                        0f, ModularTuning.SLOW_MAX));
            }
            case SHIELD -> {
                float total = 0;
                float held = 1f;
                float boss = 0;
                for (Part p : design.parts()) {
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                    // A stiff rim keeps the face from dishing, a strong strap keeps it on the arm, a boss soaks the blows' centre.
                    switch (type.roles().get(p.role()).name()) {
                        case "rim" -> held *= 1f + ModularTuning.RIM_STRENGTH_CAPACITY * GearTuning.saturate(strength(by.get(p.role())), ModularTuning.FITTING_STRENGTH_HALF);
                        case "strap" -> held *= 1f + ModularTuning.STRAP_STRENGTH_CAPACITY * GearTuning.saturate(strength(by.get(p.role())), ModularTuning.FITTING_STRENGTH_HALF);
                        case "boss" -> boss = competence(by.get(p.role())) / (competence(by.get(p.role())) + ModularTuning.ARMOUR_HALF_COMPETENCE);
                        default -> { }
                    }
                    held *= type.roles().get(p.role()).axesFor(p).containsKey("rim_width")
                            ? 1f + ModularTuning.RIM_CAPACITY_PER_WIDTH * (type.roles().get(p.role()).axis(p, "rim_width") - 1f)
                            : param(type.roles().get(p.role()), p, "capacity_mult");
                    // An addon role may state its own multiple (a boss is a weak spot, a strap carries the weight).
                    held *= type.roles().get(p.role()).params().getOrDefault("capacity_mult", 1f);
                }
                f.put(Fig.MASS, total);
                f.put(Fig.CAPACITY, (ModularTuning.SHIELD_BASE_CAPACITY + comp * worn) * held);
                f.put(Fig.DURABILITY, (float) Math.max(1, Math.round(f.get(Fig.DURABILITY) * (1f + ModularTuning.BOSS_DURABILITY * boss))));
            }
            case HAND -> {
                // A face of the hafted plan swings and digs as any other, and a hammer face also lands the hand's blow.
                if (!type.strikers().isEmpty()) {
                    melee(design, type, by, materials, zone, f, worn);
                    break;
                }
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
                // The handle is the weak link of a hand tool: its yield strength against wood's moves the tool's life.
                for (Part p : design.parts())
                    if (!p.role().equals(type.wearRole())) {
                        float life = Math.max(1f - ModularTuning.HANDLE_LIFE_SPAN, Math.min(1f + ModularTuning.HANDLE_LIFE_SPAN,
                                1f - ModularTuning.HANDLE_LIFE_SPAN + ModularTuning.HANDLE_LIFE_SPAN * strength(by.get(p.role())) / ModularTuning.HANDLE_REF_YIELD));
                        f.put(Fig.DURABILITY, (float) Math.max(1, Math.round(f.get(Fig.DURABILITY) * life)));
                    }
                // A heavier, harder, tougher head lands a harder blow; a worn one has lost some of it.
                f.put(Fig.STRIKE_ST, ModularTuning.HAND_ST_PER_MU_COMPETENCE * total * zone.wear() * worn * type.strike()
                        * type.roles().get(type.primary()).strike(design.part(type.primary())));
            }
            case GLOVE -> {
                float total = 0;
                float plateMass = 0;
                for (Part p : design.parts()) {
                    float m = mass(type.roles().get(p.role()), p, by.get(p.role()));
                    total += m;
                    if (p.role().equals(ModularGlove.PLATE))
                        plateMass += m;
                    // an exo glove holds suit modules in its upgrade roles
                    if (by.get(p.role()) != null)
                        suitFitting(f, type, type.roles().get(p.role()), p, by.get(p.role()));
                }
                f.put(Fig.MASS, total);
                // an exo frame says how many of its upgrade slots work (as an exo armour frame does); a module past them is refused
                long slots = type.roles().values().stream().filter(r -> r.name().startsWith("upgrade")).count();
                Part frameOn = design.part(ModularGlove.PLATE);
                float frameSlots = frameOn == null ? 0f : type.roles().get(ModularGlove.PLATE).paramOf(frameOn, "upgrades", (float) slots);
                for (Part p : design.parts()) {
                    ModularType.Role r = type.roles().get(p.role());
                    if (r.name().startsWith("upgrade") && Math.round(r.params().getOrDefault("slot", 1f)) > Math.round(frameSlots))
                        return Optional.empty();
                }
                if (slots > 0 && frameSlots > 0f)
                    f.put(Fig.SUIT_SLOTS, Math.min((float) slots, frameSlots));
                // The metacarpal plate does it all; a bare glove has none. Hard and dense both hit harder: a light hard plate or a heavy soft one is half as good.
                Material plate = by.get(ModularGlove.PLATE);
                if (plate != null) {
                    ModularType.Role plateRole = type.roles().get(ModularGlove.PLATE);
                    ModularDesign.Part plateMade = design.part(ModularGlove.PLATE);
                    float strike = plateRole.strike(plateMade);
                    float cover = plateRole.variant(plateMade).map(v -> v.params().get("armour")).orElse(1f);
                    float hard = GearTuning.saturate(plate.hardness().value(), GearTuning.HARDNESS_HALF);
                    f.put(Fig.FIST, GearTuning.GLOVE_FIST * worn * strike * (hard + GearTuning.saturate(plate.density().muPerMb(), GearTuning.DENSITY_HALF)) / 2f);
                    f.put(Fig.ARMOUR, GearTuning.GLOVE_ARMOUR * worn * cover * hard);
                    f.put(Fig.SWING_DRAG, Math.min(GearTuning.GLOVE_DRAG_MAX, plateMass * GearTuning.GLOVE_DRAG_PER_MU));
                    // The weather reaches the plate as well as the body: each resists for its share of the glove's volume.
                    Part body = design.part(ModularGlove.BODY);
                    if (body != null) {
                        float shell = type.roles().get(body.role()).volume(body), set = plateRole.volume(plateMade);
                        if (shell + set > 0)
                            f.put(Fig.CORROSION, (f.getOrDefault(Fig.CORROSION, 0f) * shell + plate.corrosionResistance().orElse(0f) * set) / (shell + set));
                    }
                }
                // A lining pads the blow by its competence (as armour's underlayer does); a forearm cuff is armour and weight beside the plate.
                float pad = 0f;
                boolean fingers = false;
                for (Part p : design.parts()) {
                    Material pm = by.get(p.role());
                    switch (type.roles().get(p.role()).name()) {
                        case "lining" -> {
                            f.merge(Fig.ARMOUR, GearTuning.GLOVE_ARMOUR * ModularTuning.GLOVE_LINING_ARMOUR_SHARE
                                    * competence(pm) / (competence(pm) + ModularTuning.ARMOUR_HALF_COMPETENCE) * worn, Float::sum);
                            pad = GearTuning.GLOVE_PAD_SOFT * soft(pm);
                        }
                        case "cuff", "wrist_cuff" -> {
                            float cuffMass = mass(type.roles().get(p.role()), p, pm);
                            float hard = GearTuning.saturate(pm.hardness().value(), GearTuning.HARDNESS_HALF);
                            f.merge(Fig.ARMOUR, GearTuning.GLOVE_ARMOUR * worn * hard * Math.min(1f, cuffMass * GearTuning.GLOVE_CUFF_ARMOUR_PER_MU), Float::sum);
                            f.put(Fig.SWING_DRAG, Math.min(GearTuning.GLOVE_DRAG_MAX,
                                    f.getOrDefault(Fig.SWING_DRAG, 0f) + cuffMass * GearTuning.GLOVE_DRAG_PER_MU * GearTuning.GLOVE_CUFF_DRAG_SHARE));
                        }
                        // the exo glove's addons: plates over the knuckles and fingers, a seat in the palm, a fixed spike on the forearm
                        case "knuckle_plates" -> f.merge(Fig.FIST, GearTuning.GLOVE_FIST * ModularTuning.KNUCKLE_PLATES_FIST
                                * GearTuning.saturate(pm.hardness().value(), GearTuning.HARDNESS_HALF) * worn, Float::sum);
                        case "forearm_spike" -> f.merge(Fig.FIST, GearTuning.GLOVE_FIST * ModularTuning.FOREARM_SPIKE_FIST
                                * GearTuning.saturate(pm.hardness().value(), GearTuning.HARDNESS_HALF) * worn, Float::sum);
                        case "finger_plates" -> {
                            f.merge(Fig.ARMOUR, GearTuning.GLOVE_ARMOUR * ModularTuning.FINGER_PLATES_ARMOUR
                                    * GearTuning.saturate(pm.hardness().value(), GearTuning.HARDNESS_HALF) * worn, Float::sum);
                            fingers = true;
                        }
                        case "palm_boss" -> f.merge(Fig.ARMOUR, GearTuning.GLOVE_ARMOUR * ModularTuning.PALM_BOSS_ARMOUR
                                * GearTuning.saturate(pm.hardness().value(), GearTuning.HARDNESS_HALF) * worn, Float::sum);
                        default -> { }
                    }
                }
                // Grip is the body's friction, a lining's on top; a plate's weight takes the padding's steadiness back.
                Material bodyMade = by.get(ModularGlove.BODY);
                if (bodyMade != null) {
                    float grip = gripOf(bodyMade);
                    for (Part p : design.parts())
                        if (type.roles().get(p.role()).name().equals("lining"))
                            grip = grip * (1f - GearTuning.GLOVE_LINING_GRIP_SHARE) + gripOf(by.get(p.role())) * GearTuning.GLOVE_LINING_GRIP_SHARE;
                    // plates over the fingers stiffen the hold
                    if (fingers)
                        grip *= 1f - ModularTuning.FINGER_PLATES_GRIP_LOSS;
                    f.put(Fig.GRIP, grip * worn);
                }
                f.put(Fig.PAD, Math.max(0f, pad - f.getOrDefault(Fig.SWING_DRAG, 0f) * GearTuning.GLOVE_PAD_DRAG_TAKEN) * worn);
                // The plate's variant says how much of its attunement a blow carries; the body's says how much heat leaks past it.
                Part plateOn = design.part(ModularGlove.PLATE);
                if (plateOn != null)
                    f.put(Fig.ATTUNE, type.roles().get(ModularGlove.PLATE).variant(plateOn).map(v -> v.params().getOrDefault("attune", 1f)).orElse(1f));
                Part bodyOn = design.part(ModularGlove.BODY);
                f.put(Fig.HEAT_LEAK, bodyOn == null ? 1f
                        : type.roles().get(bodyOn.role()).variant(bodyOn).map(v -> v.params().getOrDefault("leak", 1f)).orElse(1f));
            }
            case ACCESSORY, JEWEL, ORNAMENT -> {
                if (!CurioBake.bake(design, type, by, f, worn))
                    return Optional.empty();
            }
            case RESPIRATOR -> {
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
                // a cylinder needs no floor, so a mask without a filter bakes none (0: nothing to list); only the filter below sets one
                f.put(Fig.DURABILITY, (float) ModularTuning.RESPIRATOR_BASE_DURABILITY);
                respire(f, type, design, by, worn);
                if (design.part(ModularRespirator.FILTER) != null)
                    // One point of wear a second of thin air breathed through it: the bed is the life.
                    f.put(Fig.DURABILITY, (float) Math.max(1, Math.round(f.get(Fig.FILTER_LIFE) / 20f)));
            }
            case TELESCOPE -> {
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
                f.put(Fig.DURABILITY, ModularTuning.TELESCOPE_BASE_DURABILITY);
                Part objective = design.part(ModularTelescope.OBJECTIVE), eyepiece = design.part(ModularTelescope.EYEPIECE), tube = design.part(ModularTelescope.TUBE);
                if (tube != null)
                    f.put(Fig.TUBE_EXPANSION, by.get(ModularTelescope.TUBE).thermal().expansion().orElse(0f));
                if (objective != null && eyepiece != null) {
                    // A refracting telescope: magnification is the objective's focal length over the eyepiece's, and the tube wants to be
                    // the two focal lengths long (the image is only sharp when the lenses sit where they focus).
                    float fo = type.roles().get(ModularTelescope.OBJECTIVE).axis(objective, "focal");
                    float fe = type.roles().get(ModularTelescope.EYEPIECE).axis(eyepiece, "focal");
                    float aperture = type.roles().get(ModularTelescope.OBJECTIVE).axis(objective, "lens_diameter");
                    f.put(Fig.MAGNIFICATION, Math.max(1f, Math.min(ModularTuning.TELESCOPE_MAX_MAGNIFICATION, fo / Math.max(1f, fe))));
                    float length = tube == null ? 0f : type.roles().get(ModularTelescope.TUBE).axis(tube, "length");
                    float mismatch = Math.abs(length - (fo + fe)) / Math.max(1f, fo + fe);
                    // A lens that bends light weakly (low refractive index) has to be a thick, slow one for its aperture: more aberration.
                    float n = by.get(ModularTelescope.OBJECTIVE).refractiveIndex().orElse(1.5f);
                    float weakness = aperture / Math.max(1f, fo) / Math.max(0.05f, n - 1f);
                    // An unpolished face scatters light: the lens's polish (lapped by hand, 0..1) takes this off.
                    float polish = objective.measures().state().getOrDefault("polish", io.github.soundgoodizerfan.feedback.process.Lapping.RAW_POLISH);
                    f.put(Fig.TELESCOPE_BLUR, Math.min(ModularTuning.TELESCOPE_BLUR_MAX,
                            mismatch * ModularTuning.TELESCOPE_MISMATCH_BLUR + weakness * ModularTuning.TELESCOPE_APERTURE_BLUR
                                    + (1f - polish) * ModularTuning.TELESCOPE_FIGURE_BLUR));
                }
            }
            case BACKPACK -> {
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
                Part shell = design.part(ModularBackpack.SHELL);
                Material strap = by.get(ModularBackpack.STRAP);
                float capacity = shell == null ? ModularTuning.PACK_REF_CELLS[1] : stockCells(type.roles().get(ModularBackpack.SHELL), shell);
                f.put(Fig.SLOTS, (float) Math.round(interp(capacity, ModularTuning.PACK_REF_CELLS, ModularTuning.PACK_REF_SLOTS)));
                // Fittings take mounting points from the shell (and the frame, which gives more); a hip belt hangs from a frame.
                int budget = Math.round(interp(capacity, ModularTuning.PACK_REF_CELLS, ModularTuning.PACK_REF_POINTS))
                        + (design.part(ModularBackpack.FRAME) == null ? 0 : ModularTuning.PACK_FRAME_POINTS);
                int used = 0;
                int stores = 0;
                for (Part p : design.parts()) {
                    used += ModularBackpack.cost(p.role());
                    stores += ModularBackpack.STORES.getOrDefault(p.role(), 0);
                }
                if (used > budget || (design.part(ModularBackpack.BELT) != null && design.part(ModularBackpack.FRAME) == null))
                    return Optional.empty();
                f.put(Fig.POINTS, (float) (budget - used));
                f.put(Fig.STORES, (float) stores);
                float base = strap == null ? 0f : strength(strap) * ModularTuning.PACK_CARRY_PER_STRENGTH * worn;
                float carry = base;
                if (by.get(ModularBackpack.PANEL) != null)
                    carry += base * ModularTuning.PACK_PANEL_GAIN
                            * (1f - GearTuning.saturate(by.get(ModularBackpack.PANEL).hardness().value(), GearTuning.HARDNESS_HALF));
                if (by.get(ModularBackpack.FRAME) != null)
                    carry += strength(by.get(ModularBackpack.FRAME)) * ModularTuning.PACK_FRAME_CARRY;
                if (by.get(ModularBackpack.BELT) != null)
                    carry += strength(by.get(ModularBackpack.BELT)) * ModularTuning.PACK_BELT_CARRY * worn;
                // A rigid pad spreads the load; a weak buckle gives first. A hard liner guards the shell, but a conductive lamp bracket
                // leads the lantern's heat into it and a conductive battery plate sheds the cell's heat away from it.
                Material pad = by.get(ModularBackpack.PAD), buckle = by.get(ModularBackpack.BUCKLE), liner = by.get(ModularBackpack.LINER),
                        bracket = by.get(ModularBackpack.LAMP), bay = by.get(ModularBackpack.BAY), patch = by.get(ModularBackpack.PATCH);
                if (pad != null)
                    carry += strength(pad) * ModularTuning.PACK_PAD_CARRY * worn;
                if (buckle != null)
                    carry *= 1f - ModularTuning.PACK_BUCKLE_SPAN * (1f - GearTuning.saturate(strength(buckle), ModularTuning.FITTING_STRENGTH_HALF));
                f.put(Fig.CARRY, carry);
                float dur = 1f;
                if (liner != null)
                    dur += ModularTuning.PACK_LINER_DURABILITY * GearTuning.saturate(toughness(liner), GearTuning.TOUGHNESS_HALF);
                if (bracket != null)
                    dur -= ModularTuning.PACK_BRACKET_HEAT * GearTuning.saturate(bracket.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f), ModularTuning.FITTING_CONDUCTIVITY_HALF);
                if (bay != null)
                    dur += ModularTuning.PACK_BATTERY_DURABILITY * GearTuning.saturate(bay.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f), ModularTuning.FITTING_CONDUCTIVITY_HALF);
                f.put(Fig.DURABILITY, (float) Math.max(1, Math.round(f.get(Fig.DURABILITY) * dur)));
                // What a fire patch lets through to the shell (conductivity times its volume); ModularBackpack scorches by it.
                if (patch != null)
                    f.put(Fig.FIRE_CONDUCT, patch.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f)
                            * type.roles().get(ModularBackpack.PATCH).volume(design.part(ModularBackpack.PATCH)));
            }
            case BED -> {
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
                // Softness of what you lie on and of the padding under it (the padding counts most); the mattress's own thickness and the
                // frame's lift off the ground raise it. Warmth is how little the padding passes the sleeper's heat, thicker the better.
                Part mattress = design.part(ModularBed.MATTRESS);
                ModularType.Role mattressRole = type.roles().get(ModularBed.MATTRESS);
                Material padding = mattress == null ? null : slotMaterial(mattressRole, mattress, "padding", materials);
                Material cover = by.get(ModularBed.MATTRESS);
                float comfort = mattress == null ? 0f : mattressRole.paramOf(mattress, "comfort", 1f);
                float thick = mattress == null ? 1f : mattressRole.paramOf(mattress, "thick", 1f);
                Part frame = design.part(ModularBed.FRAME);
                float lift = frame == null ? 0f : type.roles().get(ModularBed.FRAME).paramOf(frame, "lift", 1f);
                float soft = 0.7f * (padding == null ? 0f : soft(padding)) + 0.3f * (cover == null ? 0f : soft(cover));
                // A frame of low strength sags under the sleeper and takes some of the comfort.
                float sag = frame == null || by.get(ModularBed.FRAME) == null ? 0f
                        : ModularTuning.BED_FRAME_SAG * (1f - GearTuning.saturate(strength(by.get(ModularBed.FRAME)), ModularTuning.FITTING_STRENGTH_HALF));
                // A frame takes the sleeper's weight off the mattress: a strong one makes the bed last more nights.
                if (frame != null && by.get(ModularBed.FRAME) != null)
                    f.put(Fig.DURABILITY, (float) Math.max(1, Math.round(f.get(Fig.DURABILITY)
                            * (1f + ModularTuning.BED_FRAME_LIFE * GearTuning.saturate(strength(by.get(ModularBed.FRAME)), ModularTuning.FITTING_STRENGTH_HALF)))));
                f.put(Fig.COMFORT, worn * soft * comfort * (1f + ModularTuning.BED_LIFT_COMFORT * lift) * (1f - sag));
                float pass = padding == null ? ModularTuning.BED_WARM_HALF_CONDUCTIVITY * 10f
                        : padding.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(ModularTuning.BED_WARM_HALF_CONDUCTIVITY * 10f);
                float keeps = ModularTuning.BED_WARM_HALF_CONDUCTIVITY / (ModularTuning.BED_WARM_HALF_CONDUCTIVITY + pass);
                f.put(Fig.WARMTH, clamp(worn * keeps * (float) Math.sqrt(thick) * (1f + ModularTuning.BED_LIFT_COMFORT * lift), 0f, 1f));
            }
            case HEAD -> {
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
                // Heavier, harder and tougher lifts the ceiling; brittleness has already cost the competence its square.
                // The type's own scale sets how much a blow of the head's stock is worth to the machine it seats in (a roll
                // carries more than a die of the same mass), a variant's `strike` trades it, and the role's one axis moves it
                // as `axis_exp` says (a wider roll carries more, a wider die bore leaves a thinner wall).
                ModularType.Role headRole = type.roles().get(type.wearRole());
                float axisShare = 1f;
                float axisExp = headRole.params().getOrDefault("axis_exp", 0f);
                if (axisExp != 0f)
                    for (Map.Entry<String, ModularType.Axis> a : headRole.axesFor(wearPart).entrySet())
                        axisShare *= (float) Math.pow(headRole.axis(wearPart, a.getKey()) / a.getValue().def(), axisExp);
                f.put(Fig.STRIKE_ST, ModularTuning.HEAD_ST_PER_MU_COMPETENCE * total * zone.wear() * type.strike()
                        * headRole.strike(wearPart) * axisShare);
            }
            case SUIT_MODULE -> {
                Optional<Map<Fig, Float>> module = suitModule(type, by, design, materials);
                if (module.isEmpty())
                    return Optional.empty();
                f.putAll(module.get());
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
            }
            case ROBOT -> {
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
            }
            case CELL -> {
                if (cell(design, type, materials).isEmpty())
                    return Optional.empty();
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
            }
            case MACHINE -> {
                if (machine(design, type, materials).isEmpty())
                    return Optional.empty();
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
            }
            case ENGINE, GEARBOX, PROPELLER, PRESSURE, BLOCK -> {
                // An engine, gearbox or propeller weighs what its design weighs: the bar and the vehicle carry the same number.
                Float designed = switch (type.family()) {
                    case ENGINE -> engine(design, type, materials).map(e -> e.massMu()).orElse(null);
                    case PROPELLER -> propeller(design, type, materials).map(e -> e.massMu()).orElse(null);
                    case GEARBOX -> gearbox(design, type, materials).map(e -> e.massMu()).orElse(null);
                    default -> null;
                };
                if (switch (type.family()) {
                    case BLOCK -> BlockFigures.of(design, type, materials).isEmpty();
                    case PRESSURE -> tank(design, type, materials).isEmpty();
                    default -> designed == null;
                })
                    return Optional.empty();
                float total = 0;
                if (designed != null)
                    total = designed;
                else
                    for (Part p : design.parts())
                        total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
            }
            case SPELLBOOK, STAFF -> {
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
            }
            case ELEMENT -> {
                if (ElementDesign.of(design, type, materials).isEmpty())
                    return Optional.empty();
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
            }
            case TUBE -> {
                if (TubeDesign.of(design, type, materials).isEmpty())
                    return Optional.empty();
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
            }
            case BELT -> {
                if (belt(design, type, materials).isEmpty())
                    return Optional.empty();
                float total = 0;
                for (Part p : design.parts())
                    total += mass(type.roles().get(p.role()), p, by.get(p.role()));
                f.put(Fig.MASS, total);
            }
            case VESSEL -> {
                if (xpStore(design, type, materials, null).isEmpty())
                    return Optional.empty();
                f.put(Fig.MASS, mass(type.roles().get(wearPart.role()), wearPart, by.get(wearPart.role())));
            }
            default -> { }
        }
        return Optional.of(ModularFigures.of(f, step));
    }

    /**
     * A gun: the physics of {@link GunSpec} at the reference load, written as figures. The round-dependent half
     * is {@link GunSpec#bake(Map, io.github.soundgoodizerfan.feedback.weapon.Cartridge)}, run at the shot and on
     * the spec sheet. Empty if the parts are not a gun the physics can fire (an action the feed does not suit).
     */
    private static Optional<ModularFigures> gun(ModularDesign design, ModularType type, Map<String, Material> by,
                                                Map<ResourceLocation, Material> materials, int step) {
        Optional<GunSpec> gun = GunSpec.of(design, type, materials);
        Optional<GunFigures> baked = gun.flatMap(spec -> spec.bake(materials));
        if (baked.isEmpty())
            return Optional.empty();
        Map<Fig, Float> f = new EnumMap<>(Fig.class);
        f.putAll(baked.get().figs());
        var fitted = gun.get().fitted(materials).values();
        if (!fitted.isEmpty()) {
            f.put(Fig.FITTING_WEAR, gun.get().fittingWear(materials, false));
            f.put(Fig.FITTING_LIMIT, fitted.stream().map(fp -> fp.serviceTu()).min(Float::compare).orElse(0f));
        }
        // a gun with neither a stock nor a bipod has nothing to brace on: both stay zero and are left out
        if (gun.get().hand().core() != null || gun.get().hand().bipod() != null) {
            var brace = gun.get().hand().braced();
            f.put(Fig.BRACE_KICK, brace.kick());
            f.put(Fig.BRACE_SPREAD, brace.spread());
            var folded = gun.get().hand().bracedFolded();
            f.put(Fig.FOLDED_BRACE_KICK, folded.kick());
            f.put(Fig.FOLDED_BRACE_SPREAD, folded.spread());
        }
        return Optional.of(ModularFigures.of(f, step));
    }

    /**
     * A charge: its filler is a blend of propellants by count and its casing holds the gas, and
     * {@link io.github.soundgoodizerfan.feedback.weapon.Blast} reads both. Empty if the filler is not a propellant,
     * so the Tool Table refuses a charge of sugar.
     */
    private static Optional<ModularFigures> charge(ModularDesign design, ModularType type, Map<String, Material> by,
                                                   Map<ResourceLocation, Material> materials, int step) {
        Optional<io.github.soundgoodizerfan.feedback.weapon.Blast.Packed> read = io.github.soundgoodizerfan.feedback.weapon.Blast.read(design, type, materials);
        List<io.github.soundgoodizerfan.feedback.weapon.Cartridge.Charge> filler = new java.util.ArrayList<>();
        for (Part p : design.parts())
            if (io.github.soundgoodizerfan.feedback.weapon.Blast.isFiller(type, p.role()))
                filler.add(new io.github.soundgoodizerfan.feedback.weapon.Cartridge.Charge(p.material(), p.count()));
        Optional<io.github.soundgoodizerfan.feedback.weapon.Cartridge.Blend> blend =
                io.github.soundgoodizerfan.feedback.weapon.Cartridge.Blend.of(materials, filler);
        if (read.isEmpty() || blend.isEmpty() || blend.get().total() > GunTuning.DEMO_FILLER_MAX)
            return Optional.empty();
        Map<Fig, Float> f = new EnumMap<>(Fig.class);
        f.put(Fig.BLAST, read.get().power());
        f.put(Fig.BURNED, blend.get().burned());
        f.put(Fig.PACKED, (float) blend.get().total());
        float mass = 0;
        for (Part p : design.parts())
            mass += mass(type.roles().get(p.role()), p, materials.get(p.material()));
        f.put(Fig.MASS, mass);
        return Optional.of(ModularFigures.of(f, step));
    }

    /** A dish: its hunger, saturation and hazards from {@link DishBake}. Empty with no food in it, so the table refuses an empty bowl. */
    private static Optional<ModularFigures> dish(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials, int step) {
        return DishBake.of(design, type, materials).map(d -> {
            Map<Fig, Float> f = new EnumMap<>(Fig.class);
            f.put(Fig.HUNGER, d.hunger());
            f.put(Fig.SATURATION, d.saturation());
            f.put(Fig.PATHOGEN, d.pathogen());
            f.put(Fig.TOXIN, d.toxin());
            f.put(Fig.CHARRED, d.charred());
            f.put(Fig.FAT, d.fat());
            f.put(Fig.FIBRE, d.fibre());
            f.put(Fig.LITRES, d.litres());
            return ModularFigures.of(f, step);
        });
    }

    /** The number a part's shape names under {@code name} (a binding's joint, a rim's capacity), as a multiple: 1 for none. */
    /**
     * What a worn supply gives its wearer: a filter bed (a deeper one works down to thinner air, lasts longer and resists the breath more) and
     * an air cylinder (capacity from its walls, at the mass of the metal). Shared by the respirator and an exosuit piece that carries either.
     */
    private static void respire(Map<Fig, Float> f, ModularType type, ModularDesign design, Map<String, Material> by, float worn) {
        Part filter = design.part(ModularRespirator.FILTER);
        if (filter != null) {
            float bed = type.roles().get(ModularRespirator.FILTER).axis(filter, "bed");
            float depth = GearTuning.saturate(bed, ModularTuning.RESPIRATOR_BED_HALF_CM);
            f.put(Fig.BREATH_FLOOR, ModularTuning.RESPIRATOR_FLOOR_MIN + (1f - ModularTuning.RESPIRATOR_FLOOR_MIN) * (1f - depth));
            f.put(Fig.FILTER_LIFE, ModularTuning.RESPIRATOR_FILTER_TICKS_PER_CM * bed * worn);
            f.put(Fig.BREATH_DRAG, Math.min(ModularTuning.RESPIRATOR_DRAG_MAX, ModularTuning.RESPIRATOR_DRAG_PER_CM * bed));
        }
        Part cylinder = design.part(ModularRespirator.CYLINDER);
        if (cylinder != null) {
            float wall = type.roles().get(ModularRespirator.CYLINDER).axis(cylinder, "wall");
            float rating = GearTuning.saturate(wall * strength(by.get(ModularRespirator.CYLINDER)), ModularTuning.RESPIRATOR_RATING_HALF);
            f.put(Fig.AIR_CAPACITY, ModularTuning.RESPIRATOR_AIR_MB_MAX * rating * worn);
        }
    }

    /**
     * A plain part on a suit piece (a spring, tread, armour plate, heat plate, or the filter bed): not a module, no power drawn. Its power
     * and tuned-axis share are baked as the figures the suit reads; the armour plate also bakes how hard its metal is against how tough (which
     * damage it is best against) and its mass (its knockback resistance).
     */
    private static void passivePart(Map<Fig, Float> f, ModularType.Role role, Part part, Material m, Map<ResourceLocation, Material> materials) {
        String name = role.name();
        Map<String, Float> k = new java.util.HashMap<>(role.params());
        role.variant(part).ifPresent(v -> k.putAll(v.params()));
        if (name.equals("filter"))
            k.put("porous", ModularTuning.BED_POROUS_REFERENCE);
        else if (k.getOrDefault("module", 0f) <= 0f && !k.containsKey("competence") && !k.containsKey("stiff") && !k.containsKey("grip") && !k.containsKey("thermal"))
            return;
        float power = clamp(partPower(k, m, role, part, materials), ModularTuning.SUIT_POWER_MIN, ModularTuning.SUIT_POWER_MAX);
        String axis = name.equals("filter") ? "bed" : io.github.soundgoodizerfan.feedback.suit.SuitModules.passiveAxis(name);
        ModularType.Axis tuned = axis.isEmpty() ? null : role.axesFor(part).get(axis);
        float arg = tuned == null || tuned.max() <= tuned.min() ? 0f : clamp((role.axis(part, axis) - tuned.min()) / (tuned.max() - tuned.min()), 0f, 1f);
        switch (name) {
            case "filter" -> {
                f.put(Fig.BED_POW, power);
                f.put(Fig.BED_ARG, arg);
            }
            case "module_spring" -> {
                f.put(Fig.SPRING_POW, power);
                f.put(Fig.SPRING_ARG, arg);
            }
            case "module_tread" -> {
                f.put(Fig.TREAD_POW, power);
                f.put(Fig.TREAD_ARG, arg);
            }
            case "module_thermal" -> {
                f.put(Fig.HEAT_POW, power);
                f.put(Fig.HEAT_ARG, arg);
            }
            case "module_plating" -> {
                f.put(Fig.PLATE_POW, power);
                f.put(Fig.PLATE_ARG, arg);
                // which damage it is best against comes from the material: hardness turns a shot, toughness soaks a blast
                float hard = GearTuning.saturate(m.hardness().value(), GearTuning.HARDNESS_HALF), tough = GearTuning.saturate(toughness(m), GearTuning.TOUGHNESS_HALF);
                f.put(Fig.PLATE_BIAS, hard / Math.max(1e-3f, hard + tough));
                f.put(Fig.PLATE_MASS, mass(role, part, m));
            }
            default -> { }
        }
    }

    static float param(ModularType.Role role, Part part, String name) {
        return role.paramOf(part, name, 1f);
    }

    static float mass(ModularType.Role role, Part part, Material m) {
        if (!part.sub().isEmpty()) {
            ModularFigures held = ModularNest.figures(part);
            return held == null ? 0f : held.get(Fig.MASS);
        }
        return role.volume(part) * density(role, part, m) * role.factor(part.form()) * role.kept(part);
    }

    /** {@link #mass} of one part outside a bake, its slots weighed against {@code materials}: what the new model's bake is checked against. */
    public static float partMass(ModularType.Role role, Part part, Map<ResourceLocation, Material> materials) {
        Map<ResourceLocation, Material> was = TABLE.get();
        TABLE.set(materials);
        try {
            return mass(role, part, materials.get(part.material()));
        } finally {
            TABLE.set(was);
        }
    }

    /** The materials of the bake in progress, so a part's slots can be weighed by their own density (set by {@link #bake}, per thread). */
    private static final ThreadLocal<Map<ResourceLocation, Material>> TABLE = new ThreadLocal<>();

    /** Density of a part: the main material's, or for a part with slots filled apart the share-weighted mean of its slots'. */
    private static float density(ModularType.Role role, Part part, Material main) {
        Map<ResourceLocation, Material> table = TABLE.get();
        ModularType.Shaping sh = table == null ? null : role.shapingOf(part).orElse(null);
        if (sh == null || sh.slots().size() < 2)
            return main.density().muPerMb();
        return blend(role, part, main, table, m -> m.density().muPerMb());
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

    /**
     * Mass, balance, swing, blow, bite, damage, dig speed, reach and joint for a hand-swung head on a
     * handle. A twin-headed tool has two heads ({@link ModularType#strikers}); each is struck, dug
     * and worn as its own kind says ({@link ModularHeads}), the swing is the whole tool's, so a
     * second head costs speed and impact with no figure written for it (spec 5.3), and the blow
     * that lands is the better of the two.
     */
    /**
     * Shears: the blade pair's shape sets how quickly and how big a snap is. A spring bow (one bent bar) snaps fast and bears little; a
     * pivot scissor bears what its pin does, the weaker of pin and blade, and with no pin through it hardly at all. A longer blade takes a bigger
     * bite of wool and leaves, reaches further, and loses the control that cobweb and vines want.
     */
    private static void shears(ModularDesign design, ModularType type, Map<String, Material> by, Map<Fig, Float> f, float worn) {
        Part blade = design.part("B");
        ModularType.Role role = type.roles().get("B");
        float snap = role.paramOf(blade, "snap", 1f);
        ModularType.Axis length = role.axesFor(blade).get("length");
        float ratio = length == null || length.def() <= 0f ? 1f : role.axis(blade, "length") / length.def();
        float hold = role.paramOf(blade, "hold", 1f);
        if (role.paramOf(blade, "pivoted", 0f) > 0f) {
            Material pin = by.get("P");
            hold *= pin == null ? ModularTuning.SHEARS_NO_PIN_HOLD : Math.min(1f, strength(pin) / strength(by.get("B")));
        }
        f.put(Fig.DURABILITY, (float) Math.max(1, Math.round(f.get(Fig.DURABILITY) * hold)));
        f.put(Fig.CLIP, worn * snap * (float) Math.pow(ratio, ModularTuning.SHEARS_CLIP_EXPONENT));
        f.put(Fig.CLIP_FINE, worn * snap * (float) Math.pow(ratio, -ModularTuning.SHEARS_CLIP_EXPONENT));
        f.put(Fig.REACH, Math.max(0f, (ratio - 1f) * ModularTuning.SHEARS_REACH_PER_RATIO));
    }

    private static void melee(ModularDesign design, ModularType type, Map<String, Material> by, Map<ResourceLocation, Material> materials,
                              Zone zone, Map<Fig, Float> f, float worn) {
        boolean faced = !type.strikers().isEmpty();
        List<String> heads = !faced ? List.of(type.wearRole()) : type.strikers().stream().filter(r -> design.part(r) != null).toList();
        float rodLength = 0;
        for (Part p : design.parts()) {
            ModularType.Role r = type.roles().get(p.role());
            rodLength += r.length() * p.count() + (r.rod() ? r.reach(p) : 0f);
        }
        float total = 0;
        float feltTotal = 0;
        float inertia = 0;
        float moment = 0;
        float struck = 0;
        float rodMass = 0;
        float reachLength = rodLength;
        Map<String, Float> headMass = new java.util.HashMap<>();
        for (Part p : design.parts()) {
            ModularType.Role r = type.roles().get(p.role());
            float m = mass(r, p, by.get(p.role()));
            total += m;
            // What the hand feels: a featherlight part counts for less (spec 2.1a); the blow and MASS stay real.
            float felt = m * MaterialPerks.heft(by.get(p.role()));
            feltTotal += felt;
            if (r.rod()) {
                inertia += felt * rodLength * rodLength / 3;
                moment += felt * rodLength / 2;
                rodMass += m;
                continue;
            }
            float d = r.at() + r.centre(p) + (r.rides() ? rodLength : 0);
            inertia += felt * d * d;
            moment += felt * d;
            reachLength = Math.max(reachLength, r.at() + r.reach(p) + (r.rides() ? rodLength : 0));
            if (heads.contains(p.role())) {
                struck += m;
                headMass.put(p.role(), m);
            }
        }
        if (struck == 0)
            struck = rodMass;
        float swing = clamp(ModularTuning.SWING_K / (float) Math.pow(inertia + ModularTuning.BALANCE_K * moment,
                ModularTuning.SWING_EXPONENT), ModularTuning.SWING_MIN, ModularTuning.SWING_MAX);
        float tip = reachLength * swing * (float) Math.PI;
        float bestDamage = -1;
        float wear = 0;
        for (int i = 0; i < heads.size(); i++) {
            String role = heads.get(i);
            Part head = design.part(role);
            Zone z = i == 0 ? zone : head == null || by.get(role) == null ? zone
                    : section(withEdge(zone(by.get(role), null, 1f, 1f), by.get(role), type.roles().get(role), head, materials),
                            type.roles().get(role).section(head), head.flaw());
            float mass = headMass.getOrDefault(role, rodMass);
            float impact = 0.5f * (mass + ModularTuning.ROD_STRIKE_SHARE * rodMass) * tip * tip;
            float bite = bite(z.bite(), design.edge());
            float strike = type.strike();
            Optional<ModularHeads> kind = faced && head != null ? ModularHeads.of(ModularHeads.kindOf(head, type.roles().get(role))) : Optional.empty();
            if (faced && head != null)
                strike = kind.map(ModularHeads::strike).orElse(1f);
            if (head != null)
                strike *= type.roles().get(role).strike(head);
            boolean spent = faced && ModularFaces.spent(head);
            float damage = spent ? 1f : 1 + ModularTuning.DAMAGE_K * strike * bite * (float) Math.sqrt(impact) * worn;
            float dig = spent ? 0f : ModularTuning.DIG_K * bite * (float) Math.sqrt(impact) * worn;
            wear += z.wear();
            if (i == 2) {
                f.put(Fig.DIG_SPEED_THIRD, dig);
                f.put(Fig.HARDNESS_THIRD, z.hardness());
                f.put(Fig.EDGE_TOUGHNESS_THIRD, z.toughness());
            } else if (i > 0) {
                f.put(Fig.DIG_SPEED_OFF, dig);
                f.put(Fig.HARDNESS_OFF, z.hardness());
                f.put(Fig.EDGE_TOUGHNESS_OFF, z.toughness());
            } else {
                f.put(Fig.DIG_SPEED, dig);
            }
            if (faced) {
                // Each face lasts as long as its own edge and stock do; the bar follows the most worn one (ModularFaces#wear).
                float litres = (i == 0 ? type.wearLitres() : kind.map(ModularHeads::wearLitres).orElse(type.wearLitres()))
                        * clamp(type.roles().get(role).volumeScale(head), ModularTuning.WEAR_VOLUME_MIN, ModularTuning.WEAR_VOLUME_MAX);
                f.put(i == 0 ? Fig.DURABILITY : i == 1 ? Fig.DURABILITY_B : Fig.DURABILITY_C,
                        (float) Math.max(1, Math.round(ModularTuning.DURABILITY_K * z.wear() * litres)));
                // A hammer face lands the hand's blow (what a hand-forging recipe and a machine head ask of the tool);
                // how much of it the head's size allows is the bench fit, applied once the fits are baked.
                if (kind.map(h -> h.combat() == ModularType.Family.HAMMER && h.strike() > 0f).orElse(false) && !spent)
                    f.put(Fig.STRIKE_ST, Math.max(f.getOrDefault(Fig.STRIKE_ST, 0f), ModularTuning.HAND_ST_PER_MU_COMPETENCE * total * z.wear() * worn * strike));
            }
            if (!spent && damage > bestDamage) {
                bestDamage = damage;
                f.put(Fig.IMPACT, impact);
                f.put(Fig.BITE, bite);
                f.put(Fig.DAMAGE, damage);
            }
        }
        if (bestDamage < 0) {
            f.put(Fig.DAMAGE, 1f);
        }
        f.put(Fig.MASS, total);
        f.put(Fig.BALANCE, feltTotal > 0 && reachLength > 0 ? Math.min(1f, moment / (feltTotal * reachLength)) : 0f);
        f.put(Fig.SWING, swing);
        f.put(Fig.ATTACK_SPEED, swing * worn);
        f.put(Fig.REACH, Math.max(0, reachLength - ModularTuning.REACH_REFERENCE) * ModularTuning.REACH_PER_METRE);
        f.put(Fig.JOINT, joint(design, type, by, struck, reachLength, rodLength, heads));
        bound(design, type, by, f);
        fits(design, type, headMass, rodLength, heads, f);
    }

    /** A binding takes knocks the head would: the stronger it is as wrapped or pinned (its wraps counted), the longer every face lasts. */
    private static void bound(ModularDesign design, ModularType type, Map<String, Material> by, Map<Fig, Float> f) {
        float held = 0;
        for (Part p : design.parts()) {
            ModularType.Role r = type.roles().get(p.role());
            if (r.name().equals("binding"))
                held += jointStrength(r, p, by.get(p.role()));
        }
        if (held <= 0)
            return;
        float life = 1f + ModularTuning.BINDING_DURABILITY * GearTuning.saturate(held, ModularTuning.FITTING_STRENGTH_HALF);
        for (Fig fig : new Fig[] {Fig.DURABILITY, Fig.DURABILITY_B, Fig.DURABILITY_C})
            if (f.containsKey(fig))
                f.put(fig, (float) Math.max(1, Math.round(f.get(fig) * life)));
    }

    /** The front head's mass, and for a pointed one (a blade, spear or knife face) how well it stabs and how well it swings. */
    private static void fits(ModularDesign design, ModularType type, Map<String, Float> headMass, float haft, List<String> heads,
                             Map<Fig, Float> f) {
        if (heads.isEmpty())
            return;
        String role = heads.get(0);
        Part head = design.part(role);
        if (head == null)
            return;
        ModularType.Role r = type.roles().get(role);
        float mass = headMass.getOrDefault(role, 0f);
        f.put(Fig.HEAD_MASS, mass);
        ModularType.Family combat = type.strikers().isEmpty() ? type.family()
                : ModularHeads.of(ModularHeads.kindOf(head, r)).map(ModularHeads::combat).orElse(type.family());
        String kind = ModularHeads.kindOf(head, r);
        if (combat == ModularType.Family.HAMMER) {
            float bench = fade(mass, ModularTuning.BENCH_HAMMER_FULL_MU, ModularTuning.BENCH_HAMMER_NONE_MU);
            f.put(Fig.BENCH_HAMMER, bench);
            if (f.containsKey(Fig.STRIKE_ST))
                f.put(Fig.STRIKE_ST, f.get(Fig.STRIKE_ST) * bench);
            float across = r.axesFor(head).containsKey("head_size") ? r.axis(head, "head_size") : ModularTuning.FACE_DEFAULT_CM;
            f.put(Fig.FACE_AREA, across * across * r.paramOf(head, "face", 1f));
        }
        if (combat != ModularType.Family.BLADE)
            return;
        Map<String, ModularType.Axis> axes = r.axesFor(head);
        float edge = axes.containsKey("length") ? r.axis(head, "length") : 20f;
        float width = axes.containsKey("width") ? r.axis(head, "width") : 4f;
        float thickness = axes.containsKey("thickness") ? r.axis(head, "thickness") : 5f;
        float point = Math.min(1f, (float) Math.sqrt(ModularTuning.STAB_SECTION / Math.max(0.1f, width * thickness)))
                * r.paramOf(head, "stab", 1f);
        float behind = ModularTuning.STAB_HAFT_FLOOR
                + (1f - ModularTuning.STAB_HAFT_FLOOR) * clamp(haft / ModularTuning.STAB_HAFT_FULL, 0f, 1f);
        float stab = point * ModularTuning.STAB_HEAD_MU / (ModularTuning.STAB_HEAD_MU + mass) * behind
                * ModularTuning.STAB_EDGE_CM / (ModularTuning.STAB_EDGE_CM + edge);
        float balance = f.getOrDefault(Fig.BALANCE, 0f);
        float swing = ModularTuning.SWING_SCALE * edge / (ModularTuning.SWING_EDGE_CM + edge)
                * (ModularTuning.SWING_BALANCE_FLOOR + (1f - ModularTuning.SWING_BALANCE_FLOOR) * balance) * r.paramOf(head, "swing", 1f);
        float long_ = clamp((haft - ModularTuning.KNIFE_HAFT_FROM) / (ModularTuning.KNIFE_HAFT_TO - ModularTuning.KNIFE_HAFT_FROM), 0f, 1f);
        f.put(Fig.BENCH_KNIFE, fade(edge, ModularTuning.KNIFE_FULL_CM, ModularTuning.KNIFE_NONE_CM) * (1f - ModularTuning.KNIFE_HAFT_LOSS * long_));
        f.put(Fig.STAB_FIT, clamp(stab, 0.01f, 1f));
        f.put(Fig.SWING_FIT, clamp(swing, 0.01f, 1f));
    }

    /** 1 up to {@code full}, falling to 0 at {@code none}. */
    private static float fade(float value, float full, float none) {
        return clamp((none - value) / (none - full), 0f, 1f);
    }

    /** What a binding's wraps multiply its joint by: one wrap is 1, each more adds {@link ModularTuning#BINDING_JOINT_PER_WRAP}; an addon with no wraps axis states {@code joint_mult}. */
    private static float jointMult(ModularType.Role r, Part p) {
        return r.axesFor(p).containsKey("wraps") ? 1f + ModularTuning.BINDING_JOINT_PER_WRAP * (r.axis(p, "wraps") - 1f) : param(r, p, "joint_mult");
    }

    /** The strength a joint can lean on in {@code m}: a binding or an edge guard counts for its share of its own strength, any other part for all of it. */
    private static float jointStrength(ModularType.Role r, Part p, Material m) {
        if (r.name().equals("binding") || r.name().equals("edge_guard"))
            return (m.kind().filter(k -> k == Material.Kind.METAL).isPresent()
                    ? ModularTuning.PINNED_SHARE : ModularTuning.WRAPPED_SHARE) * strength(m) * jointMult(r, p);
        return strength(m);
    }

    /** The weakest part a swung head hangs on, and what the bindings and a guard add. */
    private record JointCapacity(float weakest, float binding) {
    }

    private static JointCapacity jointCapacity(ModularDesign design, ModularType type, Map<String, Material> by, List<String> heads) {
        float weakest = Float.MAX_VALUE;
        float binding = 0;
        for (Part p : design.parts()) {
            ModularType.Role r = type.roles().get(p.role());
            if (r.name().equals("binding") || r.name().equals("edge_guard"))
                binding += jointStrength(r, p, by.get(p.role()));
            else if (r.name().equals("guard"))
                // a guard seated where head meets grip braces the joint with a share of its own strength
                binding += ModularTuning.GUARD_JOINT_SHARE * strength(by.get(p.role()));
            else if (r.rod() || heads.contains(p.role()))
                weakest = Math.min(weakest, strength(by.get(p.role())));
        }
        return new JointCapacity(weakest, binding);
    }

    /** Leverage on the joint over what the handle, head and any binding carry together. */
    private static float joint(ModularDesign design, ModularType type, Map<String, Material> by, float struck,
                               float reachLength, float rodLength, List<String> heads) {
        if (rodLength == 0)
            return 0;
        JointCapacity c = jointCapacity(design, type, by, heads);
        float capacity = ModularTuning.JOINT_K * (c.weakest() + c.binding());
        return capacity > 0 ? struck * reachLength / capacity : 0;
    }

    /**
     * The joint figure of each pair of roles ({@code pairs}, role letters), the load a pair carries over what it can
     * carry, 1 being its limit, for the Blueprint Table to colour each link by its own value. A swung tool's load is the
     * whole item's leverage (the {@code JOINT} figure times what the whole joint carries), so a head on its handle reads as
     * the item's {@code JOINT} and a guard on a grip, held by only its own strength, can read differently; a bow's pair of
     * limbs and string is its {@code JOINT}; any other pair carries the lighter part's mass at
     * {@link ModularTuning#JOINT_STATIC_LEVER} against the weaker part's strength. A pair with a part not drawn, or a
     * material missing, reads 0.
     */
    public static float[] joints(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials, List<String[]> pairs) {
        float[] out = new float[pairs.size()];
        Map<String, Material> by = new java.util.HashMap<>();
        for (Part p : design.parts()) {
            Material m = materials.get(p.material());
            if (m == null || !type.roles().containsKey(p.role()))
                return out;
            by.put(p.role(), m);
        }
        ModularType.Family family = type.family();
        boolean swung = type.roles().values().stream().anyMatch(ModularType.Role::rod);
        List<String> heads = type.strikers().isEmpty() ? List.of(type.wearRole()) : type.strikers();
        float load = 0;
        float binding = 0;
        if (swung) {
            Optional<ModularFigures> whole = bake(design, type, materials, 0);
            JointCapacity c = jointCapacity(design, type, by, heads);
            binding = c.binding();
            load = whole.map(f -> f.get(Fig.JOINT)).orElse(0f) * ModularTuning.JOINT_K * (c.weakest() + c.binding());
        }
        for (int i = 0; i < out.length; i++) {
            Part pa = design.part(pairs.get(i)[0]), pb = design.part(pairs.get(i)[1]);
            if (pa == null || pb == null)
                continue;
            ModularType.Role ra = type.roles().get(pa.role()), rb = type.roles().get(pb.role());
            Material ma = by.get(pa.role()), mb = by.get(pb.role());
            if (family == ModularType.Family.BOW || family == ModularType.Family.CROSSBOW) {
                boolean aString = ra.name().equals("string"), bString = rb.name().equals("string");
                if (aString != bString) {
                    float drive = strength(aString ? mb : ma), string = strength(aString ? ma : mb);
                    out[i] = string > 0 ? drive / (ModularTuning.STRING_SHARE * string) : 0f;
                    continue;
                }
            }
            float held = Math.min(jointStrength(ra, pa, ma), jointStrength(rb, pb, mb));
            if (swung) {
                boolean headOnHandle = (ra.rod() && heads.contains(pb.role())) || (rb.rod() && heads.contains(pa.role()));
                float capacity = ModularTuning.JOINT_K * (held + (headOnHandle ? binding : 0f));
                out[i] = capacity > 0 ? load / capacity : 0f;
            } else {
                float hung = Math.min(mass(ra, pa, ma), mass(rb, pb, mb));
                float capacity = ModularTuning.JOINT_K * held;
                out[i] = capacity > 0 ? hung * ModularTuning.JOINT_STATIC_LEVER / capacity : 0f;
            }
        }
        return out;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.min(hi, Math.max(lo, v));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.core.FTuning;

import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import io.github.soundgoodizerfan.feedback.core.unit.Mu;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.weapon.FireMode;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;

/**
 * The physics of a pulse gun, read from its design. A shot is a pulse of electrical energy, not a solid: the <b>seat</b> (its variant is
 * the heat cycle, its conductor the ceiling on a pulse, its power tier a fraction of that ceiling) shapes the pulse and draws it from the
 * battery, and the <b>barrel</b> hands it on: a conductive barrel takes part of the pulse out and turns it to heat, so a barrel is chosen for
 * low conductivity. Nothing here is a dial: every choice is a part, a variant or one of three tiers.
 *
 * @param seat       the heat cycle.
 * @param tier       the power tier, 1 (Light) to 3 (Heavy).
 * @param boreMm     the bore, millimetres.
 * @param lengthM    the barrel's length, metres.
 * @param barrelLoss share of a pulse the barrel's conductor takes out of it.
 * @param seatAmp    the seat's conductor (ampacity), the ceiling on what a pulse holds.
 * @param seatDensity the seat's density: a flywheel's wheel.
 * @param dielectric the seat's insulation band index: what a bank's plates hold.
 * @param band       the voltage band the receiver's insulation holds off.
 * @param barrelMass kilograms of the barrel.
 * @param maxCells   the most cells of battery the receiver's type takes.
 * @param heatMult   multiple of the heat a shot leaves, from the receiver's type (a heavy frame keeps cooler).
 * @param report     multiple of how loud a shot is (a suppressor cuts it, a brake raises it).
 * @param heatGain   multiple of the heat a shot leaves, from fittings.
 * @param shed       multiple of how fast the gun sheds heat (a shroud, a thermal sleeve).
 * @param spreadMult multiple of the shot's spread (a stock, a bipod).
 * @param darkAt     light level at or below which a lit reticle helps (0 for none), and by how much it cuts spread.
 * @param governor   the heat governor fitted.
 * @param holdCharge whether a hold-charge trigger is fitted.
 * @param pump       whether a pump charge is fitted.
 * @param beams      beams of a beam splitter (0 for none).
 * @param fork       whether an arc fork is fitted.
 * @param zoom       whether a scope zoom charge is fitted.
 * @param gauge      whether a heat gauge is fitted.
 * @param sight      whether a sight is fitted.
 * @param sightFov   the field a scope closes the view to when aimed (its zoom axis through its lens); 1 for any other sight.
 * @param scopeRaise what a scope's tube and eye relief multiply the time to bring the sight up by; 1 for any other sight.
 * @param bank       levels of charge attuned on the seat: a seat that holds more charge sends a bigger pulse.
 *  * @param limitTu    the barrel temperature (Tu) the governor holds the gun under (its heat reads 1): the lower of where a bare hand is burned and the barrel material's service temperature.
 * @param serviceTu  the barrel material's service temperature (a constant for one that states none): past it a shot wears the gun.
 * @param sense      share of the barrel's true heat the governor's element passes on (its thermal conductivity); 1 for none fitted.
 * @param zoomGain   how strongly the zoom coil's field builds, from its winding's conductor; 1 for none fitted.
 * @param coherence  whether a coherence lens is fitted (the pulse bounces off what it strikes).
 * @param lining     the reflectivity of that lens's lining: how many bounces the tube holds.
 * @param malefic    whether a malefic lens is fitted (the whole pulse stops at the first thing and blows).
 * @param shuntTicks ticks a surge shunt's window stays open, from its contact metal's service temperature (0 for none fitted).
 * @param lead       whether a shock lead is fitted.
 * @param leadAmp    the lead line's ampacity: the most charge it carries.
 * @param leadLength blocks of line on the reel.
 * @param pileReturn the share of a shot's energy a thermopile returns at the barrel's limit (0 for no thermopile): its two metals' Seebeck gap, capped by tier.
 * @param sinkK      the sink's heat capacity against a kilogram of copper: how many returning shots it takes to fill.
 * @param tetherLoss extra share of every shot's energy a tether lead costs drawing from the worn battery (0 with none fitted).
 * @param seatSize   the seat's own measure: a cylinder's chambers, a bank's pulse multiple, a flywheel's mass (1 is the reference wheel); 1 for another seat.
 */
public record ElectricGunSpec(Seat seat, int tier, float boreMm, float lengthM, float barrelLoss, float seatAmp, float seatDensity,
                              int dielectric, VoltageBand band, float barrelMass, int maxCells, float heatMult, float report,
                              float heatGain, float shed, float spreadMult, float darkAt, float darkCut, Governor governor,
                              boolean holdCharge, boolean pump, int beams, boolean fork, boolean zoom, boolean gauge, boolean sight, float sightFov, float scopeRaise, int bank, float limitTu, float serviceTu,
                              float sense, float zoomGain, float pumpGain, float pumpLever, float holdGain, float gaugeRes,
                              boolean coherence, float lining, boolean malefic, float shuntTicks, boolean lead, float leadAmp, float leadLength,
                              float pileReturn, float sinkK, float gripFriction, float lensPass, float seatSize, float tetherLoss) {

    /** Whether a tether lead is fitted: the gun draws from a worn battery (a suit's bay or a pack's fitting) and has no cell of its own. */
    public boolean tethered() {
        return tetherLoss > 0f;
    }


    /** The heat cycle: what a seat does between shots, and the fire modes it allows. */
    public enum Seat {
        CYLINDER("cylinder", true, false, FireMode.SEMI),
        FLUX_CYCLER("flux_cycler", false, false, FireMode.AUTO, FireMode.SEMI),
        CAPACITOR_BANK("capacitor_bank", true, true, FireMode.SEMI),
        BURST_BANK("burst_bank", true, true, FireMode.BURST, FireMode.SEMI),
        CORE_BREECH("core_breech", true, true, FireMode.SEMI),
        FLYWHEEL("flywheel", false, true, FireMode.AUTO, FireMode.SEMI),
        RECOIL_DYNAMO("recoil_dynamo", false, false, FireMode.AUTO, FireMode.SEMI, FireMode.BURST),
        THERMOPILE("thermopile", false, true, FireMode.AUTO, FireMode.SEMI);

        private final String id;
        private final boolean single, big;
        private final FireMode[] modes;

        Seat(String id, boolean single, boolean big, FireMode... modes) {
            this.id = id;
            this.single = single;
            this.big = big;
            this.modes = modes;
        }

        /** Whether the seat fires one shot a pull (the cylinder, the banks): the only seats a hold-charge trigger or a pump charge suit. */
        public boolean single() {
            return single;
        }

        /** Whether the seat needs a long gun or machine gun frame. */
        public boolean big() {
            return big;
        }

        public FireMode[] modes() {
            return modes;
        }

        public static Seat of(String name) {
            for (Seat s : values())
                if (s.id.equals(name))
                    return s;
            return CYLINDER;
        }
    }

    public enum Governor {
        NONE, THROTTLE, VENT, CUTOFF, SHUNT
    }

    public static final String BARREL = "barrel", RECEIVER = "receiver", SEAT = "seat";

    /** The spec of {@code design}, or empty if it lacks a barrel, receiver, trigger or seat, a material is unknown, or the build is refused ({@link #fault}). */
    public static Optional<ElectricGunSpec> of(GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        List<SpecPart> parts = SpecPart.of(design, type, materials);
        return parts == null ? Optional.empty() : of(parts, MaterialPerks.attunements(design));
    }

    /** As {@link #of(GearBuild, GearType, Map)} for parts and the attunements on them. */
    public static Optional<ElectricGunSpec> of(List<SpecPart> parts, List<MaterialPerks.Attunement> attunements) {
        float bore = 0, length = 0, loss = 0, mass = 0, seatAmp = 0, seatDensity = 0;
        int tier = 2, dielectric = 0, maxCells = 2, beams = 0;
        Seat seat = null;
        VoltageBand band = VoltageBand.LV;
        boolean barrel = false, receiver = false, trigger = false;
        float heatMult = 1f, report = 1f, heatGain = 1f, shed = 1f, spreadMult = 1f, darkAt = 0f, darkCut = 0f;
        Governor governor = Governor.NONE;
        boolean hold = false, pump = false, fork = false, zoom = false, gauge = false, sight = false;
        float sightFov = 1f, scopeRaise = 1f;
        int bank = 0;
        float sense = 1f, zoomGain = 1f, pumpGain = 1f, pumpLever = 1f, holdGain = 1f, gaugeRes = 1f;
        boolean coherence = false, malefic = false, lead = false;
        float seatSize = 1f, tetherLoss = 0f;
        float lining = 0f, shuntTicks = 0f, leadAmp = 0f, leadLength = 0f, pileGap = 0f, sinkK = 0f;
        float limitTu = ModularTuning.EGUN_LIMIT_TU, serviceTu = ModularTuning.EGUN_LIMIT_TU, gripFriction = GunTuning.GUN_KICK_REFERENCE_FRICTION, lensPass = 1f;
        for (MaterialPerks.Attunement a : attunements)
            if (a.kind().equals("pulse_bank"))
                bank += a.level();
            else if (a.kind().equals("pulse_drain"))
                bank -= a.level();
        for (SpecPart p : parts) {
            Material m = p.material();
            switch (p.name()) {
                case BARREL -> {
                    bore = p.axis("bore");
                    length = p.axis("length");
                    loss = barrelLoss(m);
                    mass = p.mass();
                    serviceTu = m.thermal().serviceTemperature().map(v -> v.value()).orElse(ModularTuning.EGUN_LIMIT_TU);
                    limitTu = Math.min(serviceTu, io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning.CONTACT_BURN_TU.value());
                    barrel = true;
                }
                case RECEIVER -> {
                    band = m.electrical().insulation().orElse(VoltageBand.LV);
                    var v = p.variantParams();
                    maxCells = Math.round(v.map(x -> x.getOrDefault("max_cells", 2f)).orElse(2f));
                    heatMult = v.map(x -> x.getOrDefault("heat_mult", 1f)).orElse(1f);
                    spreadMult *= 1f + GunTuning.GUN_FRAME_FLEX_SPREAD * (1f - io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.rigidity(m));
                    receiver = true;
                }
                case "trigger" -> {
                    trigger = true;
                    // a flexing trigger group wanders the aim
                    spreadMult *= 1f + ModularTuning.EGUN_LEVER_FLEX_SPREAD * (1f - io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.rigidity(m));
                }
                case "grip" -> {
                    // the wrap is what the hand holds
                    Material wrap = p.slot("wrap");
                    gripFriction = (wrap == null ? m : wrap).mechanical().friction().orElse(GunTuning.GUN_KICK_REFERENCE_FRICTION);
                }
                case SEAT -> {
                    seat = Seat.of(p.variant().orElse("cylinder"));
                    tier = Mth.clamp(Math.round(p.axis("tier")), 1, 3);
                    seatSize = switch (seat) {
                        case CYLINDER -> p.axis("chambers");
                        case CAPACITOR_BANK, BURST_BANK -> p.axis("capacitance");
                        case FLYWHEEL -> p.axis("flywheel_mass") / 100f;
                        default -> 1f;
                    };
                    seatAmp = m.get(MaterialFacets.AMPACITY).orElse(0f);
                    seatDensity = m.density().muPerMb();
                    Material dm = p.slot("dielectric");
                    dielectric = (dm == null ? m : dm).electrical().insulation().orElse(VoltageBand.LV).ordinal();
                    // A thermopile's two legs are the seat's conductor and its second slot: the gap between their Seebeck figures is what a kelvin of difference returns.
                    if (seat == Seat.THERMOPILE)
                        pileGap = dm == null ? 0f : Math.abs(m.electrical().seebeckOrEstimate() - dm.electrical().seebeckOrEstimate());
                }
                case "heat_sink" -> {
                    float cp = m.thermal().specificHeat().map(c -> c.workPerMuPerTu()).orElse(ModularTuning.EGUN_PILE_SINK_REF);
                    sinkK = Mth.clamp(p.mass() * cp / ModularTuning.EGUN_PILE_SINK_REF, 0.2f, 3f);
                }
                case "shock_lead" -> {
                    lead = true;
                    leadLength = p.axis("line_length") * ModularTuning.EGUN_LEAD_PER_M;
                    Material ln = p.slot("line");
                    leadAmp = ln == null ? 0f : ln.get(MaterialFacets.AMPACITY).orElse(0f);
                }
                case "tether_lead" -> {
                    // Resistance of the lead: a poorer conductor, or a thinner one that carries less, loses a bigger share of each shot on the way.
                    Material cb = p.slot("cable");
                    Material cm = cb == null ? m : cb;
                    float conduct = cm.electrical().conductivity().orElse(0f) * cm.get(MaterialFacets.AMPACITY).orElse(0f);
                    tetherLoss = conduct <= 0f ? ModularTuning.EGUN_TETHER_LOSS_MAX
                            : Mth.clamp(ModularTuning.EGUN_TETHER_LOSS / conduct, ModularTuning.EGUN_TETHER_LOSS_MIN, ModularTuning.EGUN_TETHER_LOSS_MAX);
                }
                case "heat_governor" -> {
                    governor = switch (p.variant().orElse("fire_rate_throttle")) {
                        case "forced_vent" -> Governor.VENT;
                        case "dead_man_cutoff" -> Governor.CUTOFF;
                        case "surge_shunt" -> Governor.SHUNT;
                        default -> Governor.THROTTLE;
                    };
                    if (governor == Governor.SHUNT) {
                        // The contact metal sets the window: one that welds or softens at a lower temperature shortens it.
                        Material ct = p.slot("contacts");
                        float service = ct == null ? ModularTuning.EGUN_SHUNT_REF_TU : ct.thermal().serviceTemperature().map(v -> v.value()).orElse(ModularTuning.EGUN_SHUNT_REF_TU);
                        shuntTicks = ModularTuning.EGUN_SHUNT_WINDOW_TICKS * Mth.clamp(service / ModularTuning.EGUN_SHUNT_REF_TU,
                                ModularTuning.EGUN_SHUNT_WINDOW_MIN, ModularTuning.EGUN_SHUNT_WINDOW_MAX);
                    }
                    // The element (a bimetal strip, a thermistor bead) follows the barrel as fast as it conducts heat.
                    Material el = p.slot("element");
                    float k = el == null ? 0f : el.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f);
                    sense = Mth.clamp(GearTuning.saturate(k, ModularTuning.EGUN_SENSE_HALF_K), ModularTuning.EGUN_SENSE_MIN, 1f);
                    // The housing carries the barrel's heat to the element: a poor conductor reads late too.
                    Material hs = p.slot("housing");
                    float hk = hs == null ? 0f : hs.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f);
                    sense *= ModularTuning.EGUN_HOUSING_FLOOR + (1f - ModularTuning.EGUN_HOUSING_FLOOR) * GearTuning.saturate(hk, io.github.soundgoodizerfan.feedback.weapon.GunTuning.FIT_K_HALF);
                }
                case "hold_charge" -> {
                    hold = true;
                    // The spring stores the charge: a stiffer metal holds more of it; a flexing lever lets the release wander.
                    Material sp = p.slot("spring");
                    holdGain = Mth.clamp((ModularTuning.EGUN_HOLD_SPRING_FLOOR + (1f - ModularTuning.EGUN_HOLD_SPRING_FLOOR) * io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.rigidity(sp))
                            / (ModularTuning.EGUN_HOLD_SPRING_FLOOR + (1f - ModularTuning.EGUN_HOLD_SPRING_FLOOR) * ModularTuning.EGUN_HOLD_SPRING_REF), 0.5f, 1.4f);
                    spreadMult *= 1f + ModularTuning.EGUN_LEVER_FLEX_SPREAD * (1f - io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.rigidity(p.slot("lever")));
                }
                case "pump_charge" -> {
                    pump = true;
                    // The magneto winding sets the energy of a pump; the lever's metal sets how hard it can be driven before it bends.
                    Material wd = p.slot("winding");
                    float wamp = wd == null ? 0f : wd.get(MaterialFacets.AMPACITY).orElse(0f);
                    pumpGain = Mth.clamp(GearTuning.saturate(wamp, ModularTuning.EGUN_ZOOM_AMP_HALF) / GearTuning.saturate(1f, ModularTuning.EGUN_ZOOM_AMP_HALF),
                            ModularTuning.EGUN_ZOOM_GAIN_MIN, ModularTuning.EGUN_ZOOM_GAIN_MAX);
                    pumpLever = io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.rigidity(p.slot("lever"));
                }
                case "beam_lens" -> {
                    // the lens passes what it does not reflect: a clear one loses little of the pulse, a dull one a lot
                    lensPass = 1f - Mth.clamp(m.separation().reflectivity().orElse(ModularTuning.LENS_DEFAULT_LOSS), 0f, 0.9f);
                    String v = p.variant().orElse("beam_splitter");
                    if (v.equals("arc_fork"))
                        fork = true;
                    else if (v.equals("coherence_lens")) {
                        // The tube's lining sets how many bounces the pulse survives.
                        coherence = true;
                        Material lm = p.slot("lens");
                        lining = Mth.clamp(lm == null ? ModularTuning.EGUN_COHERENCE_DEFAULT_LINING
                                : lm.separation().reflectivity().orElse(ModularTuning.EGUN_COHERENCE_DEFAULT_LINING), 0f, 1f);
                    } else if (v.equals("malefic_lens"))
                        malefic = true;
                    else if (v.equals("laser_rod")) {
                        // A rod of a material that lases (ruby: chromium in corundum) turns the pulse into a narrower beam: the clearer
                        // the stuff and the longer the rod, the tighter the cone. Glass or a gem that does not lase is only a lens.
                        Material lm = p.slot("lens");
                        if (lm != null && lm.get(MaterialFacets.PHOSPHOR))
                            spreadMult *= 1f - ModularTuning.EGUN_LASER_MAX_SPREAD_CUT
                                    * (1f - Mth.clamp(lm.separation().reflectivity().orElse(ModularTuning.LENS_DEFAULT_LOSS), 0f, 1f))
                                    * Mth.clamp(p.axis("rod_length") / ModularTuning.EGUN_LASER_ROD_REF_MM, 0f, 1f);
                    } else
                        beams = Mth.clamp(Math.round(p.axis("beams")), 3, 7);
                }
                case "zoom_charge" -> {
                    zoom = true;
                    // The winding's conductor sets the field a turn builds.
                    Material w = p.slot("winding");
                    float amp = w == null ? 0f : w.get(MaterialFacets.AMPACITY).orElse(0f);
                    Material zc = p.slot("core");
                    float coreGain = Mth.lerp(zc == null ? 0f : zc.separation().magnetism(), ModularTuning.EGUN_ZOOM_NONMAGNETIC_CORE, 1f);
                    zoomGain = coreGain * Mth.clamp(GearTuning.saturate(amp, ModularTuning.EGUN_ZOOM_AMP_HALF) / GearTuning.saturate(1f, ModularTuning.EGUN_ZOOM_AMP_HALF),
                            ModularTuning.EGUN_ZOOM_GAIN_MIN, ModularTuning.EGUN_ZOOM_GAIN_MAX);
                }
                case "heat_gauge" -> {
                    gauge = true;
                    // The coil's conductor sets how finely the needle can be read.
                    Material gc = p.slot("coil");
                    gaugeRes = gc == null ? 0.5f : Mth.clamp(GearTuning.saturate(gc.get(MaterialFacets.AMPACITY).orElse(0f), ModularTuning.EGUN_ZOOM_AMP_HALF) / GearTuning.saturate(1f, ModularTuning.EGUN_ZOOM_AMP_HALF), 0.2f, 1f);
                }
                case "sight" -> {
                    sight = true;
                    if ("scope".equals(p.variant().orElse(""))) {
                        Material lens = p.slot("lens");
                        float lensLoss = lens == null ? 0f : lens.separation().reflectivity().orElse(ModularTuning.LENS_DEFAULT_LOSS);
                        var scope = io.github.soundgoodizerfan.feedback.weapon.GunSpec.Sight.scope(p.axis("zoom"), 1f - lensLoss,
                                p.axis("tube_diameter"), p.axis("eye_relief"));
                        sightFov = scope.fov();
                        scopeRaise = scope.raiseMs() / (float) GunTuning.GUN_SIGHT_MS_SCOPE;
                    }
                    spreadMult *= p.variantParams().map(x -> x.getOrDefault("spread_mult", 1f)).orElse(1f);
                }
                default -> {
                    // A stock's variant steadies the aim; a lit reticle cuts spread in the dark.
                    var v = p.variantParams();
                    spreadMult *= v.map(x -> x.getOrDefault("spread_mult", 1f)).orElse(1f);
                    if (v.isPresent() && v.get().containsKey("dark_at")) {
                        darkAt = v.get().get("dark_at");
                        darkCut = v.get().getOrDefault("spread_cut", 0f);
                    }
                }
            }
            // A fitted attachment (a gun option, by the part's form): the figures it owns that mean something here.
            var option = p.form().isEmpty() ? java.util.Optional.<io.github.soundgoodizerfan.feedback.weapon.GunOption>empty()
                    : io.github.soundgoodizerfan.feedback.weapon.GunOptions.ofForm(p.form());
            if (option.isPresent()) {
                var fp = io.github.soundgoodizerfan.feedback.weapon.FittingPhysics.of(option.get(), m);
                report *= fp.blast();
                heatGain *= fp.heat();
                shed *= fp.shed();
            }
        }
        if (!barrel || !receiver || !trigger || seat == null || bore <= 0 || length <= 0 || seatAmp <= 0)
            return Optional.empty();
        ElectricGunSpec spec = new ElectricGunSpec(seat, tier, bore, length, loss, seatAmp, seatDensity, dielectric, band, mass, maxCells,
                heatMult, report, heatGain, shed, spreadMult, darkAt, darkCut, governor, hold, pump, beams, fork, zoom, gauge, sight, sightFov, scopeRaise, bank, limitTu, serviceTu, sense, zoomGain, pumpGain, pumpLever, holdGain, gaugeRes,
                coherence, lining, malefic, shuntTicks, lead, leadAmp, leadLength,
                seat == Seat.THERMOPILE ? Math.min(ModularTuning.EGUN_PILE_CAP * tier / 3f, pileGap * ModularTuning.EGUN_PILE_RETURN_PER_UV) : 0f, sinkK, gripFriction, lensPass, seatSize, tetherLoss);
        return fault(parts.stream().map(x -> Map.entry(x.name(), x.variant().orElse(""))).toList()) == null ? Optional.of(spec) : Optional.empty();
    }

    /**
     * Why the design is refused, as the tail of {@code message.feedback.blueprint_table.fault.<reason>}, or null: a big seat needs a long gun
     * or machine gun frame; a hold-charge trigger and a pump charge need a seat that fires one shot a pull; the reload key works one fitting
     * (a pump charge, a hold-charge trigger, a surge shunt or a shock lead); a thermopile needs a heat sink on the barrel.
     */
    public static String fault(GearBuild design, GearType type) {
        List<Map.Entry<String, String>> parts = new java.util.ArrayList<>();
        for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet())
            for (GearBuild.Fill p : e.getValue())
                if (type.sockets().containsKey(e.getKey()))
                    parts.add(Map.entry(e.getKey(), p.variant()));
        return fault(parts);
    }

    /** As {@link #fault(GearBuild, GearType)} for each part's role name and variant name (empty for none). */
    public static String fault(List<Map.Entry<String, String>> parts) {
        String frame = "", seat = "";
        boolean charge = false, sink = false;
        int reloadKey = 0;
        for (Map.Entry<String, String> p : parts) {
            switch (p.getKey()) {
                case RECEIVER -> frame = p.getValue().isEmpty() ? "handgun" : p.getValue();
                case SEAT -> seat = p.getValue().isEmpty() ? "cylinder" : p.getValue();
                case "hold_charge", "pump_charge" -> {
                    charge = true;
                    reloadKey++;
                }
                case "shock_lead" -> reloadKey++;
                case "heat_governor" -> {
                    if ("surge_shunt".equals(p.getValue()))
                        reloadKey++;
                }
                case "heat_sink" -> sink = true;
                default -> {
                }
            }
        }
        Seat s = Seat.of(seat);
        if (s.big() && frame.equals("handgun"))
            return "pulse_seat_frame";
        if (charge && !s.single())
            return "pulse_charge_seat";
        if (reloadKey > 1)
            return "pulse_reload_key";
        if (s == Seat.THERMOPILE && !sink)
            return "pulse_thermopile_sink";
        return null;
    }

    // --- the new fittings --------------------------------------------------------------------

    /** Whether the reload key works a fitting of this gun (a pump charge, a hold charge, a surge shunt or a shock lead). */
    public boolean reloadKeyFitting() {
        return pump || holdCharge || governor == Governor.SHUNT || lead;
    }

    /** Bounces a coherence lens's pulse survives at hold charge {@code holdShare}: its lining, plus what a held charge buys; 0 with no coherence lens. */
    public int bounces(float holdShare) {
        if (!coherence)
            return 0;
        return (int) Math.floor(ModularTuning.EGUN_COHERENCE_BOUNCES * lining)
                + (holdCharge ? Math.round(ModularTuning.EGUN_COHERENCE_HOLD_BOUNCES * holdShare) : 0);
    }

    /** Whether a pulse of {@code kept} work is still coherent after a bounce off a pulse that left the barrel with {@code full}: the one floor PulseShot and the Blueprint Table both read. */
    public static boolean keeps(float kept, float full) {
        return kept >= full * ModularTuning.EGUN_COHERENCE_FLOOR;
    }

    /**
     * Bounces this gun's pulse survives against a surface of {@code reflectivity}: its lining's bounces (no held charge), cut short where
     * the work kept ({@code reflectivity} compounds at every bounce, as in PulseShot) falls under {@link #keeps}.
     */
    public int bouncesAgainst(float reflectivity) {
        int n = 0, allowed = bounces(0f);
        float kept = 1f;
        while (n < allowed && keeps(kept *= reflectivity, 1f))
            n++;
        return n;
    }

    /** Eu a shot draws from the battery: its pulse's work at the seat, over the work an Eu does, and what a tether lead loses. */
    public float shotEu() {
        return pulseWork() * seatMult() / ModularTuning.EGUN_WORK_PER_EU * (1f + tetherLoss);
    }

    /**
     * Shots a full reference battery of this receiver's most cells gives. The reference cell is a stock battery block's
     * ({@code 48000 Eu x FTuning.BATTERY_INGOTS_PER_CELL}, BatteryBlockEntity's default), not any one built battery.
     */
    public int shotsPerBattery() {
        float eu = shotEu();
        return eu <= 0f ? 0 : (int) (maxCells * ModularTuning.EGUN_REF_CELL_EU / eu);
    }

    /**
     * Ticks to ready one shot at the seat's charge rate: a cylinder refills a chamber at its refill rate (the type's most cells in the seat's
     * band), a bank recharges in {@link #bankRechargeTicks}, any other seat is ready after its cycle.
     */
    public int chargeTicks() {
        return switch (seat) {
            case CYLINDER -> Math.max(1, Math.round(FTuning.TICKS_PER_SECOND / refillPerSecond(band, maxCells)));
            case CAPACITOR_BANK, BURST_BANK -> bankRechargeTicks(maxCells);
            default -> cycleTicks(false);
        };
    }

    /** The thermopile's return, a share of a shot's energy, with the barrel at {@code heat} of its limit and the sink {@code soak} full (0 to 1). */
    public float pileShare(float heat, float soak) {
        return seat == Seat.THERMOPILE ? pileReturn * Mth.clamp(heat, 0f, 1f) * (1f - Mth.clamp(soak, 0f, 1f)) : 0f;
    }

    /** How full a returning shot of {@code share} makes the sink: a bigger sink takes more of them. */
    public float soakPerShot() {
        return 1f / (ModularTuning.EGUN_PILE_SOAK_SHOTS * Math.max(0.2f, sinkK));
    }

    // --- the pulse ---------------------------------------------------------------------------

    /** The hard ceiling on the work one pulse holds: the seat's conductor. */
    public float ceilWork() {
        return ModularTuning.EGUN_SEAT_CEIL_WORK * Mth.clamp(seatAmp, 0.1f, 3f) * Math.max(0.2f, 1f + ModularTuning.EGUN_BANK_PER_LEVEL * bank);
    }

    /** The share of the ceiling this tier takes. */
    public float tierFraction() {
        return ModularTuning.EGUN_TIER_FRACTION[tier - 1];
    }

    /** The share of a pulse a barrel of {@code m} takes out as heat: its conductor's ampacity, capped. */
    public static float barrelLoss(Material m) {
        return Mth.clamp(m.get(MaterialFacets.AMPACITY).orElse(0f) * ModularTuning.EGUN_BARREL_LOSS_PER_AMPACITY, 0f, ModularTuning.EGUN_BARREL_LOSS_MAX);
    }

    /** Work one ordinary pulse holds, before the barrel. */
    public float pulseWork() {
        return ceilWork() * tierFraction() * lensPass;
    }

    /** How the seat shapes its pulse against an ordinary one: a bank holds a lot, a flywheel by its density. */
    public float seatMult() {
        return switch (seat) {
            case CAPACITOR_BANK -> seatSize * (1f + ModularTuning.EGUN_BANK_DIELECTRIC_STEP * dielectric);
            case BURST_BANK -> seatSize * (1f + ModularTuning.EGUN_BANK_DIELECTRIC_STEP * dielectric) / ModularTuning.GUN_BURST_ROUNDS;
            case CORE_BREECH -> ModularTuning.EGUN_CORE_MULT;
            case FLYWHEEL -> Mth.clamp(0.6f + 0.4f * seatDensity / ModularTuning.EGUN_FLY_REF_DENSITY, 0.6f, 1.6f) * (float) Math.sqrt(seatSize);
            default -> 1f;
        };
    }

    /** The look of the shot: an arc fork is a bolt, a core breech a blob of heat, a bank or a wide bore a thick discharge, else a thin beam. */
    public byte style() {
        if (fork)
            return io.github.soundgoodizerfan.feedback.weapon.EnergyStyle.ARC;
        if (seat == Seat.CORE_BREECH)
            return io.github.soundgoodizerfan.feedback.weapon.EnergyStyle.PLASMA;
        return seat == Seat.CAPACITOR_BANK || seat == Seat.BURST_BANK || boreShare() > 0.5f
                ? io.github.soundgoodizerfan.feedback.weapon.EnergyStyle.PULSE : io.github.soundgoodizerfan.feedback.weapon.EnergyStyle.LASER;
    }

    /** The bore's width against its range, 0 narrow to 1 wide. */
    private float boreShare() {
        return Mth.clamp((boreMm - 6.25f) / 12.5f, 0f, 1f);
    }

    /** What the bore does to a pulse's damage (and its cone): 1 - span/2 narrow to 1 + span/2 wide. */
    public float boreFactor() {
        return 1f - ModularTuning.EGUN_BORE_SPAN / 2f + ModularTuning.EGUN_BORE_SPAN * boreShare();
    }

    /** Work of {@code drawn} that leave the barrel: the barrel's conductor takes its share out as heat, and nothing makes any: the bore shapes the cone, never the work. */
    public float delivered(float drawn) {
        return drawn * (1f - barrelLoss);
    }

    /** The hit of a pulse that left the barrel with {@code work}. */
    public float damage(float work) {
        return work * ModularTuning.EGUN_DAMAGE_PER_WORK;
    }

    /** Blocks a pulse holds its full damage out to, at zoom charge {@code zoomShare} (0 to 1): then nothing. */
    public float cutoff(float zoomShare) {
        float r = (ModularTuning.EGUN_RANGE_BASE + ModularTuning.EGUN_RANGE_PER_M * lengthM) * (1f + ModularTuning.EGUN_RANGE_PER_TIER * (tier - 1));
        return r * (1f + (zoom ? ModularTuning.EGUN_ZOOM_RANGE * zoomGain * zoomShare : 0f));
    }

    /** Mobs a pulse goes through beyond the first, at hold charge {@code holdShare} (0 to 1); a capacitor bank goes through every mob. */
    public int pierce(float holdShare) {
        if (seat == Seat.CAPACITOR_BANK)
            return Integer.MAX_VALUE;
        return tier * ModularTuning.EGUN_PIERCE_PER_TIER + (holdCharge ? Math.round(ModularTuning.EGUN_HOLD_PIERCE * holdShare) : 0);
    }

    /** Tu a pulse of {@code power} (1 for an ordinary one) puts in the barrel: its tier, the barrel's conductor and the fittings; nothing of what the barrel can take. */
    public float heatPerShot(float power) { // Tu
        return ModularTuning.EGUN_HEAT_PER_SHOT * (tierFraction() / ModularTuning.EGUN_TIER_FRACTION[1]) * power
                * (1f + barrelLoss * ModularTuning.EGUN_BARREL_HEAT_PER_LOSS) * heatGain * heatMult;
    }

    /** The cone of a pulse before a stance and a scope: the barrel's length and bore, the fittings. */
    public float coneDeg(float zoomShare) {
        return Math.max(GunTuning.GUN_SPREAD_FLOOR_DEG, ModularTuning.EGUN_SPREAD_BASE_DEG * 0.4f / Math.max(0.1f, lengthM) * spreadMult * boreFactor()
                * (1f - (zoom ? ModularTuning.EGUN_ZOOM_TIGHT * zoomGain * zoomShare : 0f)));
    }

    /** Chambers a second a cylinder refills at, from the seated battery's cells and band, the chamber's conductor and the tier. */
    public float refillPerSecond(io.github.soundgoodizerfan.feedback.core.unit.VoltageBand band, int cells) {
        float battery = Math.max(0.25f, cells / 2f) * Math.min(1.5f, io.github.soundgoodizerfan.feedback.core.electric.ElectricRules.packetEu(band) / io.github.soundgoodizerfan.feedback.core.electric.ElectricRules.packetEu(ModularTuning.EGUN_REF_BAND));
        return ModularTuning.EGUN_CYL_REFILL_PER_S * Mth.clamp(seatAmp, 0.3f, 2f) * battery * (ModularTuning.EGUN_TIER_FRACTION[1] / tierFraction());
    }

    /** Ticks a capacitor bank or a burst bank takes to recharge: the tier's base, longer for a bigger battery. */
    public int bankRechargeTicks(int cells) {
        return Math.round(ModularTuning.EGUN_BANK_RECHARGE_S[tier - 1] * FTuning.TICKS_PER_SECOND * Math.max(1, cells) / 2f);
    }

    /** Chambers a cylinder holds (its seat measure); the reference six for any other seat. */
    public int chambers() {
        return seat == Seat.CYLINDER ? Math.max(1, Math.round(seatSize)) : ModularTuning.EGUN_CHAMBERS;
    }

    /** Ticks of a held trigger a flywheel takes to spin up: a denser wheel takes longer. */
    public float spinUpTicks() {
        return ModularTuning.EGUN_FLY_UP_TICKS * Mth.clamp(seatDensity / ModularTuning.EGUN_FLY_REF_DENSITY, 0.5f, 2f) * seatSize;
    }

    /** Ticks between shots with nothing slowing it: the seat's cycle ({@code burst}: inside a burst bank's burst). */
    public int cycleTicks(boolean burst) {
        return switch (seat) {
            case CYLINDER -> ModularTuning.EGUN_COOLDOWN;
            case CAPACITOR_BANK -> ModularTuning.EGUN_BANK_CYCLE;
            case CORE_BREECH -> ModularTuning.EGUN_CORE_CYCLE;
            case BURST_BANK -> burst ? ModularTuning.EGUN_BURST_GAP_TICKS : ModularTuning.EGUN_BANK_CYCLE / 2;
            case FLYWHEEL -> ModularTuning.EGUN_FLY_CYCLE;
            default -> ModularTuning.EGUN_FLUX_CYCLE;
        };
    }

    /** The recoil figure of a pulse of {@code work}: what kick and hand strain read. */
    public static float impulse(float work) {
        return impulse(work, Math.max(0f, work) * ModularTuning.EGUN_DAMAGE_PER_WORK);
    }

    /**
     * As above, for a pulse that hits for {@code hit}: its recoil follows the same impulse a powder round's does, {@code sqrt(2 E m)} at the energy
     * that hit is worth ({@code hit / GUN_DAMAGE_PER_WORK}) and a pulse's {@link ModularTuning#EGUN_PULSE_MU}, so equal hits kick alike.
     */
    public static float impulse(float work, float hit) {
        return (float) Math.sqrt(2f * Math.max(0f, hit) / GunTuning.GUN_DAMAGE_PER_WORK * ModularTuning.EGUN_PULSE_MU);
    }

    /**
     * The shot as the gun pipeline reads it ({@link GunFigures}): the muzzle energy is the work that gives the hit of a pulse, so what a
     * shot hurts stays in {@code EGUN_DAMAGE_PER_WORK}. A pulse has no projectile, so its speed only says it is instant.
     *
     * @param work    drawn from the battery for the shot.
     * @param gunKg     the gun's mass.
     * @param cycleTicks ticks to the next shot.
     * @param spreadMult what a stance, a lit reticle and the like do to the cone.
     */
    public GunFigures figures(float work, float gunKg, int cycleTicks, float zoomShare, float spreadMult) {
        float hit = damage(delivered(work));
        float energy = hit / GunTuning.GUN_DAMAGE_PER_WORK;
        float impulse = impulse(work, hit);
        float spread = coneDeg(zoomShare) * spreadMult;
        float kick = GunTuning.GUN_KICK_DEG_PER_IMPULSE * impulse * (GunTuning.GUN_KICK_REFERENCE_MU / Math.max(0.05f, gunKg))
                * (GunTuning.GUN_KICK_REFERENCE_FRICTION / Math.max(0.05f, gripFriction));
        return new GunFigures(new Pu(0f), new Pu(0f), 10f, energy, new Mu(0.001f), new Mu(gunKg), impulse, cycleTicks * 50, spread, kick,
                report, heatGain * heatMult, shed);
    }
}

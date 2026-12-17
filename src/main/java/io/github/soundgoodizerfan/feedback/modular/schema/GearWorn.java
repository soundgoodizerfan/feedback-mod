// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * The {@code armour} behaviour: a worn piece. Points from its plate's competence and how much of the body the plate covers, what its
 * lining pads, what its fittings add (a collar stops a point, a pauldron takes a glancing blow, a poleyn outlasts the knocks, spurs and
 * hobnails grip), a view's glass, an exo suit's plate addons, passive suit parts and the respirator's filter and cylinder.
 */
public final class GearWorn {

    /** The armour fittings a part's metal works as, named by the feature that makes it one wherever its socket has another name (an exo chin guard is a collar). */
    private static final Set<String> FITTINGS = Set.of("collar", "pauldron", "poleyn", "hobnails");

    private GearWorn() {
    }

    /** The stats of {@code build}, by name; empty when it is not a piece the bake can make (no plate, or an upgrade slot past the frame's). */
    public static Map<String, Float> bake(GearBuild build, GearData data, Map<ResourceLocation, Material> table, int step) {
        Map<String, Float> f = new LinkedHashMap<>();
        GearType type = data.types().get(build.type());
        List<Placed> placed = type == null ? null : Placed.all(build, type, data, table);
        Placed plate = placed == null ? null : placed.stream().filter(p -> p.socket().wears()).findFirst().orElse(null);
        if (plate == null)
            return f;
        var typeCarry = GearBake.carry(type.carry());
        float worn = ModularTuning.WEAR_FACTOR[Math.min(step, ModularTuning.WEAR_FACTOR.length - 1)];
        GearBake.View pv = plate.view();
        Material edge = plate.body(table);

        // The wear zone: the plate's face with studs set into it, each stud a share of the face up to a most.
        List<Placed> studs = placed.stream().filter(p -> p.carry().has("set") && plate.name().equals(p.socket().on())).toList();
        int studCount = studs.isEmpty() ? 0 : Math.max(1, Math.round((float) studs.stream()
                .mapToDouble(p -> p.view().fill().count() * p.view().cells() * p.view().volumeScale()).sum()));
        float studShare = Math.min(ModularTuning.STUD_MAX, studCount * ModularTuning.STUD_SHARE);
        Material studMat = studs.isEmpty() ? null : studs.getFirst().body(table);
        // shortcut: attunement flaw shift, file marks and a plated coat are stack state a GearBuild does not carry yet; add with the stack data.
        ModularBake.Zone mixed = ModularBake.mix(pv.edgeZone(table), edge, studMat, studShare, studShare);
        float thickness = pv.section() * (studs.isEmpty() ? 1f : studs.getFirst().view().section());
        ModularBake.Zone zone = ModularBake.section(mixed, thickness, Math.max(0, Math.min(ForgeRhythm.MAX_FLAW, pv.fill().flaw())));
        // plate is not a bite: how well it turns a blow is its competence, and thickness adds to it (below), never takes from it
        float comp = mixed.bite();
        f.put("corrosion", edge.corrosionResistance().orElse(0f));
        f.put("hardness", zone.hardness());
        f.put("edge_toughness", zone.toughness());

        float armourMax = GearBake.number(typeCarry, "armour_max", 0f);
        float share = ModularTuning.armourShare(comp);
        float canonical = (float) Math.ceil(pv.part().cells());
        float cover = Math.max(0f, pv.cells() * pv.volumeScale() / Math.max(1f, canonical));
        float points = armourMax * share * GearBake.formShare(plate.socket(), pv.fill().form()) * cover;
        float plateThick = (float) Math.pow(Math.max(thickness, 0.05f), ModularTuning.ARMOUR_SECTION_EXPONENT);
        points *= plateThick;
        // the plate's volume wears: a bigger or thicker plate lasts longer, a narrow scrap does not last as long as a full one
        f.put("durability", (float) Math.max(1, Math.round(ModularTuning.DURABILITY_K * (zone.wear() + ModularTuning.ARMOUR_DURABILITY_FLOOR)
                * GearBake.number(typeCarry, "wear_litres", 0.375f) * Math.max(cover, 0.05f) * Math.max(thickness, 0.05f))));
        float upgrades = pv.param("upgrades", 1f);
        float total = 0, pierce = 0, toughAdd = 0, durGain = 0, groundGrip = 0, paneArea = 0, paneHold = 0;
        Placed view = null;
        List<String> slots = type.sockets().entrySet().stream()
                .filter(e -> e.getValue().wants().held() && e.getValue().wants().item().endsWith("suit_module")).map(Map.Entry::getKey).toList();
        for (Placed p : placed) {
            Material pm = p.body(table);
            total += p.view().mass(p.socket(), table);
            // an exo plate addon (a faceplate, greaves, a toe cap) is armour over the frame, by its competence and its share
            float plateShare = p.view().part().params().getOrDefault("armour_share", 0f);
            if (plateShare > 0f)
                points += armourMax * plateShare * held(ModularBake.competence(pm));
            switch (fitting(p)) {
                case "underlayer", "underlayer_2" -> {
                    // A foam gives under a blow and absorbs it: its crush energy pads as well as a harder lining's competence would.
                    float c = Math.max(ModularBake.competence(pm), pm.mechanical().crushEnergy().map(e -> e / ModularTuning.CRUSH_ENERGY_PER_COMPETENCE).orElse(0f));
                    // A shear-thickening lining (slime) stiffens against a fast blow.
                    c += pm.molten().shearThickening().orElse(0f) * ModularTuning.SHEAR_LINING_COMPETENCE;
                    var thick = p.view().axes().get("thickness");
                    float pad = thick == null ? 1f : (float) Math.pow(p.view().axis("thickness") / thick.def(), ModularTuning.LINING_THICKNESS_EXPONENT);
                    points += armourMax * ModularTuning.LINING_SHARE * pad * held(c);
                }
                case "view" -> {
                    paneHold = held(ModularBake.competence(pm));
                    view = p;
                }
                case "studs" -> pierce += ModularTuning.STUD_PIERCE * studCount;
                case "battery_bay" -> points += armourMax * ModularTuning.BAY_ARMOUR_SHARE * held(ModularBake.competence(pm));
                case "collar" -> pierce += ModularTuning.COLLAR_PIERCE * GearTuning.saturate(pm.hardness().value(), GearTuning.HARDNESS_HALF);
                case "pauldron" -> toughAdd += ModularTuning.PAULDRON_TOUGHNESS * GearTuning.saturate(ModularBake.toughness(pm), GearTuning.TOUGHNESS_HALF);
                case "poleyn" -> durGain += ModularTuning.POLEYN_DURABILITY * held(ModularBake.competence(pm));
                case "spurs" -> groundGrip += ModularTuning.SPUR_GRIP * GearTuning.saturate(pm.hardness().value(), GearTuning.HARDNESS_HALF);
                case "hobnails" -> groundGrip += ModularTuning.HOBNAIL_GRIP_PER_FRICTION * pm.mechanical().friction().orElse(0f);
                default -> { }
            }
            if (p.name().equals("gauge"))
                // the clearer the finer, and a soft glass scratches and loses some of the step
                f.put("suit_gauge", Math.min(1f, 0.5f + 5f * pm.separation().reflectivity().orElse(0.2f))
                        * (1f - ModularTuning.GAUGE_SCRATCH_LOSS * ModularBake.soft(pm)));
            else if (p.name().equals("battery_bay"))
                f.put("suit_bay", 1f);
            // an upgrade slot past the frame's count is refused; a frame with no count (ordinary armour) has the one
            if (slots.indexOf(p.name()) + 1 > Math.round(upgrades))
                return Map.of();
            // the module held in an upgrade slot: its mechanism, power, tuned axis, supports, wiring and second figure, under the slot's index
            if (!p.view().fill().held().isEmpty() && slots.contains(p.name())) {
                var module = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.figures(p.view().fill().held());
                int slot = slots.indexOf(p.name());
                if (module != null && module.get(Fig.SUIT_ATT_1) > 0f && slot < Fig.ATTACHMENTS) {
                    f.put(Fig.att(slot).name().toLowerCase(), module.get(Fig.SUIT_ATT_1));
                    f.put(Fig.pow(slot).name().toLowerCase(), module.get(Fig.SUIT_POW_1));
                    f.put(Fig.arg(slot).name().toLowerCase(), module.get(Fig.SUIT_ARG_1));
                    f.put(Fig.sup(slot).name().toLowerCase(), module.get(Fig.SUIT_SUP_1));
                    f.put(Fig.wir(slot).name().toLowerCase(), module.get(Fig.SUIT_WIR_1));
                    f.put(Fig.xtr(slot).name().toLowerCase(), module.get(Fig.SUIT_XTR_1));
                    f.merge("suit_sense", module.get(Fig.SUIT_SENSE), Math::max);
                    f.merge("suit_loss", module.get(Fig.SUIT_LOSS), Math::max);
                }
            }
            if (p.name().startsWith("module_") || p.name().equals("filter"))
                passive(f, p, pm, table);
        }
        f.put("suit_slots", upgrades);
        f.put("durability", (float) Math.max(1, Math.round(f.get("durability") * (1f + durGain))));
        f.put("mass", total);
        // A view's glass holds the share of the face it covers as well as its material does; a helm that takes a view and has none is
        // open-faced and cannot seal. The share is a dome's own (a frame param), else the fitted view's.
        float dome = pv.param("glass_area", 0f);
        boolean takesView = type.sockets().containsKey("view");
        if (dome > 0f)
            paneArea = paneHold == 0f ? 0f : net.minecraft.util.Mth.clamp(dome / 100f, 0f, 1f);
        else if (view != null)
            paneArea = net.minecraft.util.Mth.clamp((view.view().axes().containsKey("glass_area") ? view.view().axis("glass_area") : view.view().param("glass_area", 0f)) / 100f, 0f, 1f);
        else if (takesView) {
            paneArea = ModularTuning.OPEN_FACE_SHARE;
            paneHold = 0f;
        }
        boolean sealable = dome > 0f || view != null || !takesView;
        float window = 1f - paneArea * (1f - paneHold);
        points *= window;
        float pierceRaw = Math.max(0f, share * cover * window * pv.param("pierce", 1f) + pierce);
        f.put("pierce_resist", pierceRaw / (pierceRaw + ModularTuning.PIERCE_RESIST_HALF));
        f.put("seal", sealable ? pv.param("seal", 0f) : 0f);
        f.put("reactor", pv.param("reactor", 0f));
        respire(f, placed, worn, table);
        f.put("fire_conduct", edge.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f) * pv.volume());
        f.put("armour", points * worn);
        float matTough = ModularBake.toughness(edge);
        f.put("armour_toughness", Math.min(ModularTuning.TOUGHNESS_PIECE_MAX, ModularTuning.TOUGHNESS_MAX
                * Math.max(0f, (share - ModularTuning.TOUGHNESS_FROM_SHARE) / (1 - ModularTuning.TOUGHNESS_FROM_SHARE))
                * (matTough / (matTough + ModularTuning.TOUGHNESS_HALF)) + toughAdd));
        // shortcut: a coat's grip on boots waits for the coat (stack data).
        // planted weight: the piece's real mass (its material's density over its covered volume), saturating, so a heavy broad plate holds its ground and a thin gold one does not
        f.put("knockback_resistance", net.minecraft.util.Mth.clamp(ModularTuning.KNOCKBACK_MAX * total / (total + ModularTuning.KNOCKBACK_HALF_MU) + groundGrip, 0f, 1f));
        f.put("slow", GearTuning.LOAD_SLOW_PER_MU * total);
        return f;
    }

    /** {@code c / (c + half)}: how much of a share a material of competence {@code c} holds. */
    private static float held(float c) {
        return ModularTuning.armourShare(c);
    }

    /** Which armour fitting a place is: the fitting its part's features name (an exo addon), else its socket's name. */
    private static String fitting(Placed p) {
        for (String feature : p.view().part().features())
            if (FITTINGS.contains(feature))
                return feature;
        return p.name();
    }

    /** The respirator's filter bed and air cylinder: how clean a breath, how long the bed lasts and how much air the cylinder holds. */
    static void respire(Map<String, Float> f, List<Placed> placed, float worn, Map<ResourceLocation, Material> table) {
        for (Placed p : placed) {
            List<String> answers = p.view().part().answers();
            if (answers.contains("filter_cartridge")) {
                float bed = p.view().axis("bed");
                float depth = GearTuning.saturate(bed, ModularTuning.RESPIRATOR_BED_HALF_CM);
                f.put("breath_floor", ModularTuning.RESPIRATOR_FLOOR_MIN + (1f - ModularTuning.RESPIRATOR_FLOOR_MIN) * (1f - depth));
                f.put("filter_life", ModularTuning.RESPIRATOR_FILTER_TICKS_PER_CM * bed * worn);
                f.put("breath_drag", Math.min(ModularTuning.RESPIRATOR_DRAG_MAX, ModularTuning.RESPIRATOR_DRAG_PER_CM * bed));
            } else if (answers.contains("air_cylinder")) {
                float rating = GearTuning.saturate(p.view().axis("wall") * ModularBake.strength(p.body(table)), ModularTuning.RESPIRATOR_RATING_HALF);
                f.put("air_capacity", ModularTuning.RESPIRATOR_AIR_MB_MAX * rating * worn);
            }
        }
    }

    /**
     * A plain part on a suit piece (a spring, tread, armour plate, heat plate, or the filter bed): no power drawn. Its power and the share of
     * its tuned axis are what the suit reads; the armour plate also gives which damage it is best against and its mass.
     */
    private static void passive(Map<String, Float> f, Placed p, Material m, Map<ResourceLocation, Material> table) {
        String name = p.name();
        GearBake.View v = p.view();
        Map<String, Float> k = new java.util.HashMap<>(v.part().params());
        v.variant().ifPresent(x -> k.putAll(x.params()));
        if (name.equals("filter"))
            k.put("porous", ModularTuning.BED_POROUS_REFERENCE);
        else if (k.getOrDefault("module", 0f) <= 0f && !k.containsKey("competence") && !k.containsKey("stiff") && !k.containsKey("grip") && !k.containsKey("thermal"))
            return;
        float power = net.minecraft.util.Mth.clamp(power(k, m, v, table), ModularTuning.SUIT_POWER_MIN, ModularTuning.SUIT_POWER_MAX);
        String axis = name.equals("filter") ? "bed" : io.github.soundgoodizerfan.feedback.suit.SuitModules.passiveAxis(name);
        var tuned = axis.isEmpty() ? null : v.axes().get(axis);
        float arg = tuned == null || tuned.max() <= tuned.min() ? 0f : net.minecraft.util.Mth.clamp((v.axis(axis) - tuned.min()) / (tuned.max() - tuned.min()), 0f, 1f);
        String prefix = switch (name) {
            case "filter" -> "bed";
            case "module_spring" -> "spring";
            case "module_tread" -> "tread";
            case "module_thermal" -> "heat";
            case "module_plating" -> "plate";
            default -> null;
        };
        if (prefix == null)
            return;
        f.put(prefix + "_pow", power);
        f.put(prefix + "_arg", arg);
        if (name.equals("module_plating")) {
            // which damage it is best against comes from the material: hardness turns a shot, toughness soaks a blast
            float hard = GearTuning.saturate(m.hardness().value(), GearTuning.HARDNESS_HALF);
            float tough = GearTuning.saturate(ModularBake.toughness(m), GearTuning.TOUGHNESS_HALF);
            f.put("plate_bias", hard / Math.max(1e-3f, hard + tough));
            f.put("plate_mass", v.mass(p.socket(), table));
        }
    }

    /** How strongly a part's material does its job, against the reference its params name ({@code thermal}, {@code competence}...). */
    static float power(Map<String, Float> k, Material m, GearBake.View v, Map<ResourceLocation, Material> table) {
        float power = 1f;
        if (k.containsKey("thermal"))
            power = m.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(0f) / k.get("thermal");
        else if (k.containsKey("insulate"))
            power = k.get("insulate") / Math.max(0.01f, m.thermal().conductivity().map(c -> c.workPerTickPerTu()).orElse(1f));
        else if (k.containsKey("electric"))
            power = m.get(MaterialFacets.AMPACITY).orElse(0f) / k.get("electric");
        else if (k.containsKey("magnetic"))
            power = net.minecraft.util.Mth.lerp(m.separation().magnetism(), ModularTuning.NONMAGNETIC_CORE, 1f);
        else if (k.containsKey("inert"))
            power = m.corrosionResistance().orElse(0.2f) / k.get("inert");
        else if (k.containsKey("nozzle"))
            power = m.thermal().meltingPoint().map(t -> t.value()).orElse(0f) / k.get("nozzle");
        else if (k.containsKey("competence"))
            power = ModularBake.competence(m) / k.get("competence");
        else if (k.containsKey("drum"))
            power = ModularBake.strength(m) / k.get("drum");
        else if (k.containsKey("optic"))
            power = (1f - slot(v, "lens", m, table).separation().reflectivity().orElse(0.2f)) / k.get("optic");
        else if (k.containsKey("porous"))
            power = k.get("porous") / Math.max(1e-3f, slot(v, "media", m, table).density().muPerMb());
        else if (k.containsKey("stiff"))
            power = ModularBake.strength(m) / k.get("stiff");
        else if (k.containsKey("grip"))
            power = m.mechanical().friction().orElse(0.5f) / k.get("grip");
        if (k.containsKey("bore_target") && v.part().axes().containsKey("bore")) {
            float want = k.get("bore_target"), cut = v.fill().axes().getOrDefault("bore", v.part().axes().get("bore").def());
            power *= ModularTuning.BORE_FLOOR + (1f - ModularTuning.BORE_FLOOR) * Math.max(0f, 1f - Math.abs(cut - want) / want);
        }
        return power;
    }

    /** The part's material {@code name}, else {@code fallback} when it has none. */
    private static Material slot(GearBake.View v, String name, Material fallback, Map<ResourceLocation, Material> table) {
        if (!v.part().materials().containsKey(name))
            return fallback;
        Material m = table.get(GearBake.material(v.part(), v.fill(), name));
        return m == null ? fallback : m;
    }

}

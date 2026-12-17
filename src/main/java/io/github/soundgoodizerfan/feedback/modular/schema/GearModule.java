// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.suit.SuitModules;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import io.github.soundgoodizerfan.feedback.suit.SuitTuning;

import net.minecraft.resources.ResourceLocation;

/**
 * The {@code held_module} behaviour: a suit module, one mechanism part in a casing, fed through its wiring. How hard the mechanism works
 * comes off its material by the property its params name; the supports it needs (the words {@code needs_motor}, {@code needs_controller}
 * it answers to) scale it; the wiring's ampacity caps it and sets the waste.
 */
final class GearModule {

    /**
     * The mechanism number today's suit code reads, by mechanism part. shortcut: goes with the suit runtime's port, which reads the
     * mechanism's words instead.
     */
    private static final Map<String, Integer> MECHANISMS = Map.ofEntries(Map.entry("module_optic", SuitModules.OPTIC),
            Map.entry("module_actuator", SuitModules.ACTUATOR), Map.entry("module_thruster", SuitModules.THRUSTER),
            Map.entry("module_coil", SuitModules.COIL), Map.entry("module_heatpump", SuitModules.HEATPUMP), Map.entry("module_mask", SuitModules.MASK),
            Map.entry("module_dispenser", SuitModules.DISPENSER), Map.entry("module_winch", SuitModules.WINCH), Map.entry("module_mount", SuitModules.MOUNT),
            Map.entry("module_program", SuitModules.PROGRAM), Map.entry("module_blade", SuitModules.BLADE));

    private GearModule() {
    }

    static boolean bake(List<Placed> placed, Map<ResourceLocation, Material> table, Map<String, Float> f, boolean drawing) {
        Placed wiring = at(placed, "wiring"), mech = at(placed, "mechanism");
        if (wiring == null || mech == null)
            return false;
        Integer module = MECHANISMS.get(mech.view().part().answers().stream().filter(MECHANISMS::containsKey).findFirst().orElse(""));
        if (module == null)
            return false;
        float amps = wiring.body(table).get(MaterialFacets.AMPACITY).orElse(0f) * wiring.view().stock();
        float fed = net.minecraft.util.Mth.clamp(amps / ModularTuning.MECHANISM_AMPS, ModularTuning.WIRING_FED_FLOOR, 1f);
        // Each held support's grade comes off its item; a drawing holds none and reads the drawn grade.
        Map<String, Float> supports = new HashMap<>();
        for (String need : new String[] {"controller", "cell", "motor"}) {
            Placed held = at(placed, need);
            if (held != null && !held.view().fill().held().isEmpty())
                supports.put(need, supportGrade(need, held.view().fill().held()));
        }
        float supported = 1f;
        for (String need : new String[] {"controller", "cell", "motor"})
            if (mech.view().part().answers().contains("needs_" + need)) {
                Float grade = supports.get(need);
                if (grade == null && drawing)
                    grade = ModularTuning.DRAWN_SUPPORT_GRADE;
                if (grade == null)
                    return false;
                supported *= ModularTuning.SUPPORT_FLOOR + (1f - ModularTuning.SUPPORT_FLOOR) * grade;
            }
        Material m = mech.body(table);
        GearBake.View v = mech.view();
        Map<String, Float> k = new HashMap<>(v.part().params());
        v.variant().ifPresent(x -> k.putAll(x.params()));
        float power = GearWorn.power(k, m, v, table);
        // The tuned axis (a lens's focal length, an actuator's stroke) as a share of its range: the suit reads what it trades.
        String axis = SuitModules.argAxis(module);
        var tuned = axis.isEmpty() ? null : v.axes().get(axis);
        if (tuned != null && tuned.max() > tuned.min())
            f.put("suit_arg_1", net.minecraft.util.Mth.clamp((v.axis(axis) - tuned.min()) / (tuned.max() - tuned.min()), 0f, 1f));
        int held = (supports.getOrDefault("controller", 0f) > 0f ? ModularFigures.Fig.SUP_CONTROLLER : 0)
                | (supports.getOrDefault("cell", 0f) > 0f ? ModularFigures.Fig.SUP_CELL : 0)
                | (supports.getOrDefault("motor", 0f) > 0f ? ModularFigures.Fig.SUP_MOTOR : 0);
        f.put("suit_sup_1", (float) held);
        f.put("suit_att_1", (float) module);
        f.put("suit_pow_1", net.minecraft.util.Mth.clamp(power * supported * fed, ModularTuning.SUIT_POWER_MIN, ModularTuning.SUIT_POWER_MAX));
        f.put("suit_wir_1", ModularTuning.WIRING_WORST + (ModularTuning.WIRING_BEST - ModularTuning.WIRING_WORST) * (amps / (amps + ModularTuning.WIRING_HALF_AMPS)));
        // a motor held in the module falls short of its rating as waste heat; a module with none loses the floor
        float grade = at(placed, "motor") == null ? 1f : supports.getOrDefault("motor", 0f);
        f.put("suit_loss", net.minecraft.util.Mth.clamp(ModularTuning.SUIT_LOSS_FLOOR + (1f - grade) * ModularTuning.SUIT_LOSS_PER_GRADE_SHORT, 0f, ModularTuning.SUIT_LOSS_MAX));
        // the optic's thermal sensor: fibre cells, the lead carrying the signal further each cell
        if (module == SuitModules.OPTIC)
            for (Placed p : placed)
                if (p.name().equals("thermal_sensor"))
                    f.merge("suit_sense", p.view().fill().count() * (ModularTuning.SENSE_BASE + ModularTuning.SENSE_PER_AMPACITY
                            * GearTuning.saturate(p.body(table).get(MaterialFacets.AMPACITY).orElse(0f), ModularTuning.FITTING_AMPACITY_HALF)), Float::sum);
        // a winch's line: its material's strength sets how much load and how far it reels
        if (module == SuitModules.WINCH) {
            Material line = material(v, "line", m, table);
            float st = line.mechanical().yieldStrength().map(s -> s.value()).orElse(ModularTuning.GRAPPLE_FALLBACK_ST);
            f.put("suit_xtr_1", net.minecraft.util.Mth.clamp(st * ModularTuning.GRAPPLE_RATING_PER_ST / ModularTuning.SUIT_LINE_REFERENCE, 0.2f, 1.5f));
        }
        // a blade's edge: the harder its material, the more of a blow it carries
        if (module == SuitModules.BLADE)
            f.put("suit_xtr_1", SuitTuning.BLADE_EDGE_SOFT + (SuitTuning.BLADE_EDGE_HARD - SuitTuning.BLADE_EDGE_SOFT)
                    * GearTuning.saturate(material(v, "edge", m, table).hardness().value(), ModularTuning.IRON_CLASS_HARDNESS));
        // a gun mount: which mount kind it is. shortcut: the held gun's fit to it is checked once nested items are in a GearBuild.
        if (module == SuitModules.MOUNT)
            f.put("suit_xtr_1", (float) SuitMounts.kindOf(v.variant().map(GearPart.Variant::name).orElse("")));
        return true;
    }

    /**
     * How good the held support {@code name} is, 0 to 1, from the item's own state: a controller is its circuit's speed times its quiet, a
     * cell is the capacity its plates hold against {@code SUPPORT_CELL_HALF}, a motor the amps it is rated for against {@code SUPPORT_MOTOR_HALF}.
     * The item is read, never named, so any circuit, cell or motor works.
     */
    private static float supportGrade(String name, net.minecraft.world.item.ItemStack held) {
        switch (name) {
            case "controller" -> {
                io.github.soundgoodizerfan.feedback.process.Circuit c = io.github.soundgoodizerfan.feedback.process.Circuit.of(held);
                return c.live() ? net.minecraft.util.Mth.clamp(c.speed() * (1f - c.noise()), 0f, 1f) : 0f;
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

    private static Placed at(List<Placed> placed, String name) {
        return placed.stream().filter(p -> p.name().equals(name)).findFirst().orElse(null);
    }

    /** The part's material {@code name}, else {@code fallback} when it has no such material. */
    private static Material material(GearBake.View v, String name, Material fallback, Map<ResourceLocation, Material> table) {
        if (!v.part().materials().containsKey(name))
            return fallback;
        Material got = table.get(GearBake.material(v.part(), v.fill(), name));
        return got == null ? fallback : got;
    }
}

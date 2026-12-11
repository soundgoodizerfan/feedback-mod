// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.robot.RobotSpec;
import io.github.soundgoodizerfan.feedback.suit.Ability;
import io.github.soundgoodizerfan.feedback.suit.SuitModules;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;

/**
 * The Blueprint Table's numbers for the misc modular types: a suit module (what each attachment buys, what the module costs, what the wheel
 * gets), a robot (speed, dig, lift, step, drift), a respirator (air and filter as time), a backpack (free carry, fire), a bed (the heal a night
 * gives, its nights) and a dish (the effects it gives, eating time, seal, spill). Each is a {@link BenchUses.Use}; which of them a type lists is
 * its {@code measures}. Everything is read off the drawing's baked figures (a drawing bakes with {@link ModularBake#drawing} on) and the
 * shared helpers of the module, robot and dish code, so the table and the item agree.
 */
final class MiscUses {

    private MiscUses() {
    }

    static List<BenchUses.Use> of(GearBuild d, GearType t) {
        Map<ResourceLocation, Material> mats = ClientMaterials.get();
        List<BenchUses.Use> out = new ArrayList<>(shaped(d, t));
        out.addAll(family(d, t, mats));
        return out;
    }

    private static List<BenchUses.Use> family(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        return switch (t.behaviour()) {
            case GearType.DISH -> dish(d, t, mats);
            case "held_module" -> suit(d, t, mats);
            case "robot" -> robot(d, t, mats);
            case "respirator" -> respirator(d, t, mats);
            case "backpack" -> pack(d, t, mats);
            case "bed" -> bed(d, t, mats);
            default -> List.of();
        };
    }

    // --- what a part's shape alone decides ---------------------------------------------------------------------

    /** The numbers and words a shape gives that no figure carries: a note block's voices, a slotted blade's drain. */
    private static List<BenchUses.Use> shaped(GearBuild d, GearType t) {
        List<BenchUses.Use> out = new ArrayList<>();
        MutableComponent voices = null;
        float rank = 0;
        GearData data = GearData.known();
        for (var socket : d.sockets().entrySet())
            for (GearBuild.Fill p : socket.getValue()) {
                if (socket.getKey().endsWith("noisemaker")) {
                    // shortcut: the base shape's name is the part's id when the fill names no variant, until parts name their base.
                    String voice = p.variant().isEmpty() ? p.part().getPath() : p.variant();
                    Component name = Component.translatable("modular.feedback.variant." + voice);
                    voices = voices == null ? name.copy() : voices.append(", ").append(name);
                    rank = rank * 31 + GearBake.View.of(p, data).param("instrument", 0f) + 1;
                }
            }
        // a shape whose whole effect is what it is: say it
        word(d, t, "charge_casing", "charge.shaped", out);
        word(d, t, "machine_winding", "machine.winding", out);
        if (t.behaviour().equals("ranged") && t.sockets().containsKey("seat"))
            word(d, t, "sight", "egun.sight", out);
        if (voices != null)
            out.add(line("noise.voice", rank, key("noise.voice", voices), List.of()));
        GearBuild.Fill blade = d.fills().stream().filter(p -> p.part().getPath().equals("spatula_blade")).findFirst().orElse(null);
        if (blade != null) {
            float drain = GearBake.View.of(blade, data).param("drain", 0f);
            out.add(line("spatula.drain", drain, key("spatula.drain", pct(drain)), List.of()));
        }
        return out;
    }

    private static void word(GearBuild d, GearType t, String kind, String id, List<BenchUses.Use> out) {
        for (GearBuild.Fill p : d.fills()) {
            if (!p.part().getPath().equals(kind))
                continue;
            String shape = p.variant();
            Component name = shape.isEmpty() ? tip("shape.plain") : Component.translatable("modular.feedback.variant." + shape);
            out.add(line(id, shape.hashCode(), key(id, name), List.of()));
            return;
        }
    }

    // --- helpers ------------------------------------------------------------------------------------------------

    private static BenchUses.Use line(String id, float value, Component line, List<Component> tip) {
        return new BenchUses.Use(id, line, value, tip);
    }

    private static Component key(String id, Object... args) {
        return Component.translatable(ModularMeasures.langKey(id), args);
    }

    private static Component tip(String key, Object... args) {
        return Component.translatable("gui.feedback.blueprint_table." + key, args);
    }

    private static Component yes(boolean on) {
        return tip(on ? "suit.yes" : "suit.no");
    }

    private static String n(float v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static String pct(float share) {
        return Long.toString(Math.round(share * 100f));
    }

    /** Ticks as seconds, or minutes and seconds past a minute. */
    private static String time(float ticks) {
        long s = Math.round(ticks / 20f);
        return s >= 60 ? (s / 60) + " min " + (s % 60) + " s" : s + " s";
    }

    /** The figures of {@code d} as a drawing: the table draws no components, so a held part reads at the middling grade the prediction does. */
    private static Optional<ModularFigures> bake(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        return BenchUses.bake(d, GearData.known(), mats, true);
    }

    // --- suit module --------------------------------------------------------------------------------------------

    private static List<BenchUses.Use> suit(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        Optional<ModularFigures> baked = bake(d, t, mats);
        if (baked.isEmpty())
            return List.of();
        ModularFigures f = baked.get();
        List<BenchUses.Use> out = new ArrayList<>();
        float draw = 0f;
        for (int i = 0; i < Fig.ATTACHMENTS; i++) {
            int id = Math.round(f.get(Fig.att(i)));
            String name = SuitModules.key(id);
            if (id <= 0 || name.isEmpty())
                continue;
            float p = f.get(Fig.pow(i)), a = f.get(Fig.arg(i));
            draw += SuitModules.draw(id, p);
            out.add(attachment("suit." + name, id, p, a, d));
        }
        float mass = f.get(Fig.MASS);
        out.add(line("suit.cost", draw, key("suit.cost", n(draw), n(mass)), List.of(tip("suit.cost.tip"))));
        return out;
    }

    /** One mechanism: its strength and the headline it buys at its tuned share {@code a}; what it draws on hover. What it does on each piece is the armour's. */
    private static BenchUses.Use attachment(String uid, int id, float p, float a, GearBuild d) {
        String strength = pct(p);
        Object headline = switch (id) {
            case SuitModules.OPTIC -> n(SuitModules.reach(p, a));
            case SuitModules.ACTUATOR -> pct(SuitModules.stride(p, a));
            case SuitModules.THRUSTER -> n(SuitModules.throatOf(a));
            case SuitModules.COIL -> n(SuitModules.magnetRadius(p, a));
            case SuitModules.HEATPUMP -> n(SuitModules.flow(p, a));
            case SuitModules.DISPENSER -> {
                GearAxis dose = d.fills().stream().map(x -> GearBake.View.of(x, GearData.known()).axes().get("dose")).filter(java.util.Objects::nonNull).findFirst().orElse(null);
                yield Math.round(dose == null ? 0f : dose.min() + a * (dose.max() - dose.min()));
            }
            default -> pct(a);
        };
        return line(uid, p, key(uid, strength, headline), List.of(tip(uid + ".tip", n(SuitModules.draw(SuitModules.function(id, SuitModules.CHEST) == 0 ? SuitModules.LENS : SuitModules.function(id, SuitModules.CHEST), p)))));
    }

    // --- robot --------------------------------------------------------------------------------------------------

    private static List<BenchUses.Use> robot(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        Optional<ModularFigures> baked = bake(d, t, mats);
        if (baked.isEmpty())
            return List.of();
        RobotSpec spec = RobotSpec.of(d, baked.get(), mats);
        List<BenchUses.Use> out = new ArrayList<>();
        float perSecond = spec.speed() * 20f;
        out.add(line("robot.speed", perSecond, key("robot.speed", n(perSecond)), List.of()));
        if (spec.hardest() > 0f)
            out.add(line("robot.dig", spec.hardest(), key("robot.dig", n(spec.hardest())), List.of()));
        if (spec.drive().equals(RobotSpec.ROTOR) || spec.drive().equals(RobotSpec.GAS_CELL))
            out.add(line("robot.lift", spec.liftMargin(), key("robot.lift", n(spec.liftMargin())), List.of()));
        else
            out.add(line("robot.step", spec.stepUp(), key("robot.step", n(spec.stepUp())), List.of()));
        if (spec.sensor().equals(RobotSpec.INERTIAL))
            out.add(line("robot.drift", spec.drift(), key("robot.drift", pct(spec.drift())), List.of()));
        // the brain decides the rest: a small program with none, more for each element, and what its figures add
        if (!spec.sensor().isEmpty())
            out.add(line("robot.sensor", spec.sensor().hashCode(), key("robot.sensor", Component.translatable("modular.feedback.variant." + spec.sensor())), List.of()));
        out.add(line("robot.cards", spec.programSize(), key("robot.cards", n(spec.programSize())), List.of()));
        if (spec.brain().gain() > 0f)
            out.add(line("robot.sense", spec.senseReach(1), key("robot.sense", n(spec.senseReach(io.github.soundgoodizerfan.feedback.robot.RobotTuning.RANGE_MAX))), List.of()));
        if (spec.places() > 0)
            out.add(line("robot.places", spec.places(), key("robot.places", n(spec.places())), List.of()));
        if (spec.leashes())
            out.add(line("robot.leash", spec.leashChannels(), key("robot.leash", n(spec.leashChannels())), List.of()));
        return out;
    }

    // --- respirator -----------------------------------------------------------------------------------------------

    private static List<BenchUses.Use> respirator(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        Optional<ModularFigures> baked = bake(d, t, mats);
        if (baked.isEmpty())
            return List.of();
        ModularFigures f = baked.get();
        List<BenchUses.Use> out = new ArrayList<>();
        float life = f.get(Fig.FILTER_LIFE);
        if (life > 0f)
            out.add(line("resp.filtertime", life, key("resp.filtertime", time(life)), List.of()));
        float air = f.get(Fig.AIR_CAPACITY);
        if (air > 0f) {
            float ticks = air / ModularTuning.RESPIRATOR_DRAW_MB_PER_TICK;
            out.add(line("resp.airtime", ticks, key("resp.airtime", time(ticks)), List.of()));
        }
        return out;
    }

    // --- backpack ---------------------------------------------------------------------------------------------------

    private static List<BenchUses.Use> pack(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        Optional<ModularFigures> baked = bake(d, t, mats);
        if (baked.isEmpty())
            return List.of();
        ModularFigures f = baked.get();
        List<BenchUses.Use> out = new ArrayList<>();
        float free = f.get(Fig.CARRY) - f.get(Fig.MASS);
        out.add(line("pack.free", free, key("pack.free", n(free)), List.of(tip("pack.free.tip"))));
        float c = f.get(Fig.FIRE_CONDUCT);
        if (c > 0f) {
            float chance = c / (c + ModularTuning.PACK_PATCH_HALF_CONDUCT);
            out.add(line("pack.fire", chance, key("pack.fire", pct(chance)), List.of()));
        }
        return out;
    }

    // --- bed ----------------------------------------------------------------------------------------------------------

    private static List<BenchUses.Use> bed(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        Optional<ModularFigures> baked = bake(d, t, mats);
        if (baked.isEmpty())
            return List.of();
        ModularFigures f = baked.get();
        List<BenchUses.Use> out = new ArrayList<>();
        // what a night gives back of the sleeper's health, as ModularBed.soothe works it out; in snow country less by the padding's warmth
        float heal = ModularTuning.BED_HEAL * f.get(Fig.COMFORT);
        out.add(line("bed.heal", heal, key("bed.heal", pct(heal), pct(heal * f.get(Fig.WARMTH))), List.of(tip("bed.heal.tip"))));
        float nights = f.get(Fig.DURABILITY) / ModularTuning.BED_WEAR;
        out.add(line("bed.nights", nights, key("bed.nights", Math.round(nights)), List.of()));
        return out;
    }

    // --- dish -----------------------------------------------------------------------------------------------------------

    private static List<BenchUses.Use> dish(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        boolean was = ModularBake.drawing();
        ModularBake.drawing(true);
        Optional<io.github.soundgoodizerfan.feedback.modular.prep.DishBake.Dish> baked;
        try {
            baked = io.github.soundgoodizerfan.feedback.modular.prep.DishBake.of(d, GearData.known(), mats);
        } finally {
            ModularBake.drawing(was);
        }
        if (baked.isEmpty())
            return List.of();
        io.github.soundgoodizerfan.feedback.modular.prep.DishBake.Dish dish = baked.get();
        List<BenchUses.Use> out = new ArrayList<>();
        // each effect a compound gives, as BuffEvents doses it: how long, after how long (fat and fibre slow the absorbing)
        float absorb = dish.fat() + dish.fibre();
        for (Map.Entry<String, Float> e : new java.util.TreeMap<>(dish.compounds()).entrySet()) {
            if (e.getValue() < io.github.soundgoodizerfan.feedback.process.ProcessTuning.FOOD_BUFF_MIN_STRENGTH || e.getKey().startsWith(io.github.soundgoodizerfan.feedback.process.FoodPerk.PREFIX))
                continue;
            io.github.soundgoodizerfan.feedback.process.Compound c = io.github.soundgoodizerfan.feedback.process.CompoundTable.get().find(e.getKey()).orElse(null);
            if (c == null || c.effect().isEmpty())
                continue;
            var effect = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getOptional(c.effect().get()).orElse(null);
            if (effect == null)
                continue;
            float ticks = e.getValue() * c.ticksPerStrength() * (1f + absorb);
            float delay = absorb * io.github.soundgoodizerfan.feedback.process.ProcessTuning.FOOD_BUFF_DELAY_TICKS;
            MutableComponent name = effect.getDisplayName().copy();
            if (c.amplifier() > 0)
                name.append(" ").append(Component.translatable("potion.potency." + c.amplifier()));
            out.add(line("dish.buffs", ticks, delay >= 20f
                    ? Component.translatable("gui.feedback.blueprint_table.dish.buffs.late", name, time(ticks), time(delay)) : key("dish.buffs", name, time(ticks)),
                    List.of(tip("dish.buffs.tip"))));
        }
        float seconds = (ModularTuning.DISH_EAT_BASE_SECONDS + ModularTuning.DISH_EAT_SECONDS_PER_LITRE * dish.litres()) * (1f - ModularTuning.DISH_EAT_CUT_SCALE * dish.cut());
        out.add(line("dish.eat", seconds, key("dish.eat", n(seconds)), List.of()));
        out.add(line("dish.seal", dish.seal(), key("dish.seal", tip("dish.seal." + Math.max(0, Math.min(2, dish.seal())))), List.of(tip("dish.seal.tip"))));
        if (dish.overflow() > 0f)
            out.add(line("dish.spill", dish.overflow(), key("dish.spill", Math.round(dish.overflow())), List.of(tip("dish.spill.tip"))));
        return out;
    }
}

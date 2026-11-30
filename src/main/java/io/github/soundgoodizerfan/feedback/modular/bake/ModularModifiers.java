// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.weapon.CasterTuning;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.DishFigures;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFaces;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;

import net.minecraft.ChatFormatting;
import io.github.soundgoodizerfan.feedback.process.Material;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Everything that makes this item behave or read differently from the plain one, whatever its
 * source, as one list (spec 5.4): the <b>adjectives</b> the figures earn (head-heavy, keen,
 * brittle), the <b>trait</b> the main part's variant or the type names (the katana's dash,
 * the spear's charge) and the <b>shape</b> that part was made in (claymore, rapier). The tooltip,
 * its Shift glossary, the blueprint paper and the Tool Table's part hover all read this list, so a
 * new modifier is one entry here and a lang key, not a change in four places.
 *
 * <p>Names are {@code modular.feedback.modifier.<kind>.<id>}; the gloss of an adjective is
 * {@code feedback.gloss.modular.<id>} (what figure decides it and where the line is), of a trait
 * {@code modular.feedback.desc.trait.<id>} with the numbers its data gives, of a shape
 * {@code modular.feedback.desc.variant.<name>}. Common code, no client class.
 */
public final class ModularModifiers {

    private ModularModifiers() {
    }

    public enum Kind {
        ADJECTIVE("adjective", ChatFormatting.GRAY, ChatFormatting.DARK_GRAY),
        TRAIT("trait", ChatFormatting.GOLD, ChatFormatting.GRAY),
        SHAPE("shape", ChatFormatting.YELLOW, ChatFormatting.GRAY),
        /** What a pulse gun does to its own wielder when used wrong: shown on the Blueprint Table before it is built. */
        HAZARD("hazard", ChatFormatting.RED, ChatFormatting.GRAY);

        final String key;
        final ChatFormatting name, text;

        Kind(String key, ChatFormatting name, ChatFormatting text) {
            this.key = key;
            this.name = name;
            this.text = text;
        }
    }

    /** @param fig the figure an adjective is judged by, so a reader can say which part it is down to; null otherwise. */
    public record Modifier(Kind kind, String id, Component name, Component gloss, @Nullable Fig fig) {

        /** The name in its kind's colour. */
        public MutableComponent coloured() {
            return name.copy().withStyle(kind.name);
        }

        /** {@code Flurry: every hit on the same target...}, the Shift line. */
        public MutableComponent line() {
            return coloured().append(Component.literal(": ").withStyle(kind.text))
                    .append(gloss.copy().withStyle(kind.text));
        }
    }

    /** Every modifier of {@code stack}; empty when it is not a modular item. */
    public static List<Modifier> of(ItemStack stack) {
        ModularDesign design = ModularStacks.design(stack);
        ModularFigures f = ModularStacks.figures(stack);
        if (design == null || f == null)
            return List.of();
        ModularType type = ModularTypes.known(design.type());
        List<Modifier> out = of(design, type, f);
        if (type == null || type.family() != ModularType.Family.DISH)
            return out;
        out = new ArrayList<>(out);
        out.addAll(dishAdjectives(stack, f));
        return out;
    }

    /** What a dish's figures earn it (dish spec 5), read off the stack's state, never authored per dish. */
    private static List<Modifier> dishAdjectives(ItemStack stack, ModularFigures f) {
        FoodState state = stack.get(FDataComponents.FOOD_STATE.get());
        DishFigures dish = stack.get(FDataComponents.DISH_FIGURES.get());
        Meal meal = stack.get(FDataComponents.MEAL.get());
        if (state == null || dish == null || meal == null)
            return List.of();
        List<Modifier> out = new ArrayList<>();
        if (state.moisture() > ModularTuning.DISH_SOGGY_MOISTURE)
            out.add(adjective("soggy", null, n(ModularTuning.DISH_SOGGY_MOISTURE)));
        else if (state.moisture() < ModularTuning.DISH_DRY_MOISTURE)
            out.add(adjective("dry", null, n(ModularTuning.DISH_DRY_MOISTURE)));
        if (meal.fat() > ModularTuning.DISH_RICH_FAT)
            out.add(adjective("rich", Fig.FAT, n(ModularTuning.DISH_RICH_FAT)));
        float perLitre = f.get(Fig.LITRES) > 0 ? dish.hunger() / f.get(Fig.LITRES) : 0;
        if (perLitre > ModularTuning.DISH_DENSE_HUNGER_PER_LITRE)
            out.add(adjective("dense", Fig.HUNGER, n(ModularTuning.DISH_DENSE_HUNGER_PER_LITRE)));
        else if (perLitre > 0 && perLitre < ModularTuning.DISH_LIGHT_HUNGER_PER_LITRE)
            out.add(adjective("airy", Fig.HUNGER, n(ModularTuning.DISH_LIGHT_HUNGER_PER_LITRE)));
        float strongest = meal.compounds().values().stream().max(Float::compare).orElse(0f);
        if (strongest > ModularTuning.DISH_BRIGHT_COMPOUND)
            out.add(adjective("bright", null, n(ModularTuning.DISH_BRIGHT_COMPOUND)));
        else if (strongest < ModularTuning.DISH_BLAND_COMPOUND)
            out.add(adjective("bland", null, n(ModularTuning.DISH_BLAND_COMPOUND)));
        // Toxin is not sensed (a strip or the bite finds it), so only the live load, which the tooltip already shows, makes it risky.
        if (state.pathogen() / Cooking.tolerance(state.salt(), meal.compounds(), "pathogen") > FTuning.FOOD_HAZARD_TOLERANCE)
            out.add(adjective("risky", Fig.PATHOGEN, n(FTuning.FOOD_HAZARD_TOLERANCE)));
        return out;
    }

    /** Adjectives, then the trait; the shape stays off an item (see below). {@code type} may be null (unknown to this pack). */
    public static List<Modifier> of(ModularDesign design, @Nullable ModularType type, ModularFigures f) {
        if (type != null)
            type = ModularFaces.view(type, design);
        List<Modifier> out = new ArrayList<>(adjectives(design, type, f));
        if (type == null || type.family() == ModularType.Family.DISH)
            return out;
        if (type.family() == ModularType.Family.ELECTRIC_GUN) {
            hazards(design, type, out);
            return out;
        }
        // A gun has a trait for every mechanism its parts show (spec 8.4), not one signature: all of them, each once.
        if (type.family() == ModularType.Family.GUN) {
            for (ModularTraits.Active a : ModularTraits.allOf(design, type))
                trait(a.id(), a.params().values(), gunArgs(a.id(), a.params().values(), design, type)).ifPresent(out::add);
            return out;
        }
        Optional<ModularType.Variant> variant = ModularTraits.traitVariant(design, type);
        if (variant.isEmpty()) {
            ModularDesign.Part main = design.part(type.primary());
            ModularType.Role role = type.roles().get(type.primary());
            variant = main == null || role == null ? Optional.empty() : role.variant(main);
        }
        if (variant.isPresent())
            // The shape is the part's name already (the item's name and its parts line), so a finished
            // item lists only the trait; the shape's description is read where the part is chosen.
            forVariant(type, variant.get()).stream().filter(m -> m.kind() != Kind.SHAPE).forEach(out::add);
        else
            trait(type.trait(), type.traitParams()).ifPresent(out::add);
        // The traits the bands of its axes grant (a long blade swings overhead), each once.
        for (ModularTraits.Active a : ModularTraits.bands(design, type))
            if (out.stream().noneMatch(m -> m.kind() == Kind.TRAIT && m.id().equals(a.id())))
                trait(a.id(), a.params().values()).ifPresent(out::add);
        return out;
    }

    /** A pulse gun's ways of hurting its wielder, read from the build: heat with no governor, a cell over the receiver's band, firing wet, a core that locks hot. */
    private static void hazards(ModularDesign design, ModularType type, List<Modifier> out) {
        var spec = io.github.soundgoodizerfan.feedback.modular.bake.ElectricGunSpec.of(design, type,
                io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials());
        if (spec.isEmpty())
            return;
        var g = spec.get();
        if (g.governor() == ElectricGunSpec.Governor.NONE || g.governor() == ElectricGunSpec.Governor.SHUNT)
            hazard("overheat", out);
        if (g.malefic())
            hazard("malefic_blast", out);
        if (g.lead())
            hazard("wet_line", out);
        hazard("shock", out, g.band().name());
        hazard("wet_arc", out);
        if (g.seat() == ElectricGunSpec.Seat.CORE_BREECH)
            hazard("hot_lock", out);
    }

    private static void hazard(String id, List<Modifier> out, Object... args) {
        out.add(new Modifier(Kind.HAZARD, id, name(Kind.HAZARD, id), Component.translatable("modular.feedback.desc.hazard." + id, args), null));
    }

    /** The trait a part made in {@code v} gives (its own, else {@code type}'s), then the shape's name. */
    public static List<Modifier> forVariant(ModularType type, ModularType.Variant v) {
        List<Modifier> out = new ArrayList<>();
        if (v.trait().isEmpty())
            trait(type.trait(), type.traitParams()).ifPresent(out::add);
        else
            for (String id : v.trait().split(","))
                trait(id.trim(), v.params()).ifPresent(out::add);
        if (!v.name().isEmpty())
            out.add(new Modifier(Kind.SHAPE, v.name(), name(Kind.SHAPE, v.name()),
                    Component.translatable("modular.feedback.desc.variant." + v.name()), null));
        return out;
    }

    /**
     * What a Tool Table option gives: for a standard part, the trait of the first type that uses
     * the part (the spear head shows the charge); for a variant, as {@link #forVariant}.
     */
    public static List<Modifier> forPart(PartBenchShaping.Option o) {
        ModularType type = ModularTypes.known(o.type());
        if (type == null)
            return List.of();
        if (o.variant().name().isEmpty() && !o.shaping().base().isEmpty())
            return o.shaping().variant(o.shaping().base()).map(v -> forVariant(type, v)).orElse(List.of());
        if (!o.variant().name().isEmpty() || !type.trait().isEmpty())
            return forVariant(type, o.variant());
        for (ModularType t : ModularTypes.known().values())
            if (!t.trait().isEmpty() && t.roles().values().stream().anyMatch(r -> r.part().filter(s -> s.item().equals(o.shaping().item())).isPresent()))
                return forVariant(t, o.variant());
        return List.of();
    }

    /** The compact tooltip line: the names, comma separated, each in its kind's colour; null when none. */
    public static @Nullable MutableComponent line(List<Modifier> mods) {
        if (mods.isEmpty())
            return null;
        MutableComponent line = Component.empty();
        for (Modifier m : mods) {
            if (!line.getSiblings().isEmpty())
                line.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            line.append(m.coloured());
        }
        return line;
    }

    private static Component name(Kind kind, String id) {
        return Component.translatable("modular.feedback.modifier." + kind.key + "." + id);
    }

    // --- adjectives -----------------------------------------------------------------------------

    private static List<Modifier> adjectives(ModularDesign design, @Nullable ModularType type, ModularFigures f) {
        List<Modifier> out = new ArrayList<>();
        if (type != null && isMelee(type)) {
            if (f.get(Fig.BALANCE) > ModularTooltip.HEAD_HEAVY)
                out.add(adjective("head_heavy", Fig.BALANCE, n(ModularTooltip.HEAD_HEAVY)));
            else if (f.get(Fig.BALANCE) < ModularTooltip.BALANCED_BELOW)
                out.add(adjective("balanced", Fig.BALANCE, n(ModularTooltip.BALANCED_BELOW)));
            if (f.get(Fig.SWING) < ModularTooltip.HEAVY_SWING)
                out.add(adjective("heavy", Fig.SWING, n(ModularTooltip.HEAVY_SWING)));
            else if (f.get(Fig.SWING) > ModularTooltip.LIGHT_SWING)
                out.add(adjective("light", Fig.SWING, n(ModularTooltip.LIGHT_SWING)));
            if (f.get(Fig.STAB_FIT) > f.get(Fig.SWING_FIT))
                out.add(adjective("thrusting", Fig.STAB_FIT));
            else if (f.get(Fig.STAB_FIT) > 0f)
                out.add(adjective("slashing", Fig.SWING_FIT));
            if (design.edge() == Edge.KEEN)
                out.add(adjective("keen", null, n(Edge.KEEN.bite()), n(Edge.KEEN.chip())));
            else if (design.edge() == Edge.BLUNT)
                out.add(adjective("blunt", null, n(Edge.BLUNT.bite()), n(Edge.BLUNT.chip())));
        }
        // A dish has no edge to be brittle or soft; its own adjectives (soggy, rich) come from its stack in of(ItemStack).
        if (type != null && type.family() == ModularType.Family.DISH)
            return out;
        if (type != null && type.family() == ModularType.Family.CASTER) {
            // A caster has no edge; what its figures can say is what keeps it from casting, or from casting what it is fed.
            if (f.get(Fig.CASTER_HEAD) < CasterTuning.MIN_PRESSURE)
                out.add(adjective("feeble", Fig.CASTER_HEAD, n(CasterTuning.MIN_PRESSURE)));
            else if (f.get(Fig.CASTER_REACH) < CasterTuning.SHORT_REACH_BLOCKS)
                out.add(adjective("short", Fig.CASTER_REACH, n(CasterTuning.SHORT_REACH_BLOCKS)));
            if (f.get(Fig.CASTER_PUMP_LOAD) > CasterTuning.PUMP_DANGER_SHARE)
                out.add(adjective("pump_held_back", Fig.CASTER_PUMP_LOAD, n(CasterTuning.PUMP_DANGER_SHARE)));
            if (f.get(Fig.CASTER_DRIVE) == 0)
                out.add(adjective("undriven", Fig.CASTER_DRIVE));
            if (f.get(Fig.CASTER_RESIST) < CasterTuning.CORRODIBLE_BELOW)
                out.add(adjective("corrodible", Fig.CASTER_RESIST, n(CasterTuning.CORRODIBLE_BELOW)));
            return out;
        }
        if (type != null && type.family() == ModularType.Family.GUN) {
            // A gun has no edge to be brittle or soft; what its figures can say is that its chamber is asked too much.
            if (f.get(Fig.OVERPRESSURE) > 1)
                out.add(adjective("overstressed", Fig.OVERPRESSURE));
            return out;
        }
        if (f.get(Fig.EDGE_TOUGHNESS) < ModularTooltip.BRITTLE_SHARE * f.get(Fig.HARDNESS))
            out.add(adjective("brittle", Fig.EDGE_TOUGHNESS, n(ModularTooltip.BRITTLE_SHARE)));
        else if (f.get(Fig.HARDNESS) < ModularTooltip.SOFT_HARDNESS)
            out.add(adjective("soft", Fig.HARDNESS, n(ModularTooltip.SOFT_HARDNESS)));
        if (f.get(Fig.JOINT) > 1)
            out.add(adjective("loose", Fig.JOINT));
        return out;
    }

    private static boolean isMelee(ModularType type) {
        return switch (type.family()) {
            case DIG, BLADE, MACE, SPEAR, HAFTED -> true;
            default -> false;
        };
    }

    private static Modifier adjective(String id, @Nullable Fig fig, Object... args) {
        return new Modifier(Kind.ADJECTIVE, id, name(Kind.ADJECTIVE, id),
                Component.translatable("feedback.gloss.modular." + id, args), fig);
    }

    // --- traits ---------------------------------------------------------------------------------

    /** A trait by id with the numbers its data gives; empty for none. Defaults are the trait classes' own. */
    private static Optional<Modifier> trait(String id, Map<String, Float> v) {
        return trait(id, v, null);
    }

    /**
     * The figures a gun trait gives with the metals this design makes it of (a stock's pad and core, a bipod's leg, a foregrip's frame, a
     * counterweight's mass, a belt's feed way), so the Blueprint Table shows what the build will do, not a fixed number; null for a
     * trait that states its own.
     */
    private static @Nullable Object[] gunArgs(String id, Map<String, Float> v, ModularDesign design, ModularType type) {
        var materials = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials();
        java.util.function.BiFunction<String, String, Material> slot = (form, name) -> {
            for (ModularDesign.Part p : design.parts())
                if (p.kind().equals(form)) {
                    var role = type.roles().get(p.role());
                    Material m = role == null ? null : ModularBake.slotMaterial(role, p, name, materials);
                    return m != null ? m : materials.get(p.material());
                }
            return null;
        };
        switch (id) {
            case "gun_braced" -> {
                var b = io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.stock(p(v, "length", 1f), slot.apply("gun_stock", "core"), slot.apply("gun_stock", "pad"));
                return new Object[]{n((1 - b.kick()) * 100), n((1 - b.spread()) * 100)};
            }
            case "gun_foregrip" -> {
                var b = io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.foregrip(p(v, "leverage", 1f), slot.apply("foregrip", "main"));
                return new Object[]{n((1 - b.kick()) * 100), n((1 - b.spread()) * 100)};
            }
            case "gun_bipod" -> {
                var b = io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.bipod(slot.apply("bipod", "main"));
                return new Object[]{n((1 - b.kick()) * 100), n((1 - b.spread()) * 100)};
            }
            case "counterweight" -> {
                Material m = slot.apply("counterweight", "main");
                var option = io.github.soundgoodizerfan.feedback.weapon.GunOptions.ofForm("counterweight");
                if (m == null || option.isEmpty())
                    return null;
                float share = io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.share(m, option.get(),
                        io.github.soundgoodizerfan.feedback.weapon.GunSpec.of(design, type, materials).flatMap(g -> g.bake(materials)).map(g -> g.gunMass().value()).orElse(3f));
                return new Object[]{n((1 - io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.counterKick(share)) * 100),
                        n((io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.counterCycle(share) - 1) * 100)};
            }
            // the fittings below act on live state (heat, light), so the gloss gives what each cuts at its best: a cold barrel, a dark room
            case "gun_obturator" -> {
                Material m = slot.apply("obturator", "main");
                if (m == null)
                    return null;
                float seal = Math.max(0f, 1f - m.hardness().value() / p(v, "soft_limit", 1f));
                return new Object[]{n(p(v, "kick_cut", 0.25f) * seal * 100), n(p(v, "spread_cut", 0.15f) * seal * 100)};
            }
            case "gun_sear" -> {
                Material m = slot.apply("magnetic_sear", "main");
                boolean pull = m != null && m.separation().magnetic();
                return new Object[]{n(pull ? p(v, "spread_cut", 0.15f) * 100 : 0), n(pull ? p(v, "cycle_cut", 0.1f) * 100 : 0)};
            }
            case "gun_reticle" -> {
                Material m = slot.apply("lit_reticle", "main");
                return new Object[]{n(m == null ? 0 : p(v, "spread_cut", 0.2f) * m.luminance().orElse(0) / 15f * 100)};
            }
            case "gun_buffer" -> {
                Material m = slot.apply("hydraulic_buffer", "main");
                float thick = m == null ? 0f : Math.min(1f, (float) Math.log10(Math.max(1f, m.molten().viscosity().orElse(1f))) / p(v, "decades", 4f));
                return new Object[]{n((1f - p(v, "kick_floor", 0.5f)) * thick * 100), n(p(v, "cycle_slow", 0.3f) * thick * 100)};
            }
            case "jacket_damping" -> {
                ModularDesign.Part barrel = design.part(type.wearRole());
                Material m = barrel == null ? null : ModularBake.slotMaterial(type.roles().get(barrel.role()), barrel, "jacket", materials);
                var d = m == null ? null : m.mechanical().damping().orElse(null);
                return new Object[]{n(d == null ? 0 : (1f - d.coldSpread()) * 100)};
            }
            case "bayonet" -> {
                Material m = slot.apply("bayonet", "main");
                return new Object[]{n(io.github.soundgoodizerfan.feedback.weapon.GunBludgeon.bayonetBase(m))};
            }
            case "thermal_fit" -> {
                Material m = slot.apply("thermal_sleeve", "main");
                return m == null ? null : new Object[]{n(io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.sleeveFollow(m) * 100)};
            }
            case "resonance" -> {
                Material m = slot.apply("resonance_weight", "main");
                return m == null ? null : new Object[]{n(io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.resonanceDetune(m) * 100)};
            }
            case "belt_fed" -> {
                Material m = slot.apply("belt_feed", "main");
                return m == null ? null : new Object[]{n(io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics.beltReload(m))};
            }
            default -> {
                return null;
            }
        }
    }

    private static Optional<Modifier> trait(String id, Map<String, Float> v, @Nullable Object[] derived) {
        if (id.isEmpty())
            return Optional.empty();
        Object[] args = derived != null ? derived : switch (id) {
            case "flurry" -> new Object[]{n(p(v, "window", 25) / FTuning.TICKS_PER_SECOND), n(p(v, "bonus", 0.12f) * 100), n(p(v, "max_stacks", 5))};
            case "dash" -> new Object[]{n(p(v, "distance", 6)), n(p(v, "dash_mult", 1.2f)), n(p(v, "width", 1)),
                    n(p(v, "cooldown_ticks", 80) / FTuning.TICKS_PER_SECOND)};
            case "hack" -> new Object[]{n(p(v, "unarmoured_mult", 1.4f)), n(p(v, "armoured_mult", 0.8f)), n(p(v, "sweep", 2)),
                    n(p(v, "wear_per_block", 1f / 3f))};
            case "overhead" -> new Object[]{n(p(v, "radius", 2.5f)), n(p(v, "sweep_mult", 0.6f) * 100), n(p(v, "wear", 2)),
                    n(p(v, "weak_mult", 0.6f) * 100)};
            case "backstab" -> new Object[]{n(p(v, "back_mult", 2)), n(p(v, "back_angle", 120)), n(p(v, "sneak_mult", 1.3f)),
                    n(p(v, "face_mult", 0.9f))};
            case "flourish" -> new Object[]{n(p(v, "boost_ticks", 40) / FTuning.TICKS_PER_SECOND), n(p(v, "crowd_mult", 1.2f)), n(p(v, "crowd", 2))};
            case "timber" -> new Object[]{n(p(v, "cap", 24)), n(p(v, "max_radius", 12)), n(p(v, "wear_per_log", 1))};
            case "throw" -> new Object[]{n(p(v, "min_charge_ticks", 10) / FTuning.TICKS_PER_SECOND), n(p(v, "damage_per_block", 0.35f) * 100),
                    n(p(v, "max_mult", 2.5f)), n(p(v, "wear", 2))};
            case "hook" -> new Object[]{n(p(v, "disable_ticks", 160) / FTuning.TICKS_PER_SECOND), n(p(v, "pull", 0.4f)), n(p(v, "no_shield_mult", 0.9f))};
            case "sounding" -> new Object[]{n(p(v, "range_per_stick", 4)), n(p(v, "seconds", 6)), n(p(v, "cooldown_ticks", 200) / FTuning.TICKS_PER_SECOND),
                    n(p(v, "wear", 4)), n(p(v, "max_found", 64))};
            case "vein" -> new Object[]{n(p(v, "cap", 8)), n(p(v, "wear_per_block", 1))};
            case "spear_charge" -> new Object[]{n(p(v, "min_range", 2)), n(p(v, "charge_reach", 4.5f)), n(p(v, "min_speed", 4.6f)),
                    n(p(v, "knockback_speed", 5.1f)),
                    n((p(v, "engaged", 40) + p(v, "tired", 30) + p(v, "disengaged", 30)) / FTuning.TICKS_PER_SECOND), n(p(v, "wear_speed", 6))};
            case "slam" -> new Object[]{n(p(v, "radius", 3.5f)), n(p(v, "shove", 1f) * 100), n(p(v, "wear", 3))};
            case "pierce" -> new Object[]{n(p(v, "share", 0.5f) * 100), n(p(v, "dent_seconds", 4))};
            case "butcher" -> new Object[]{n(p(v, "animal_mult", 1.5f)), n(p(v, "extra_chance", 0.5f) * 100), n(p(v, "monster_mult", 0.85f))};
            case "line_cut" -> new Object[]{n(p(v, "length", 3)), n(p(v, "line_mult", 0.7f) * 100), n(p(v, "main_mult", 0.9f) * 100), n(p(v, "wear", 1))};
            case "spring" -> new Object[]{n(p(v, "reset", 30f) / FTuning.TICKS_PER_SECOND), n(p(v, "rating", 12f)), n(p(v, "throw_rating", 6f))};
            case "limb_handling" -> new Object[]{n(p(v, "draw_mult", 1f) * 100), n(p(v, "velocity_mult", 1f) * 100), n(p(v, "damage_mult", 1f) * 100),
                    n(p(v, "pierce", 0)), n(p(v, "slow", 0f) * 100)};
            case "recurve" -> new Object[]{n(p(v, "bonus", 0.25f) * 100), n(p(v, "pierce", 1)), n(p(v, "draw_mult", 1.15f) * 100)};
            case "stalker" -> new Object[]{n(p(v, "head_mult", 1.5f)), n(p(v, "velocity_mult", 0.85f) * 100), n(p(v, "draw_mult", 1.15f) * 100)};
            case "repeater" -> new Object[]{n(p(v, "bolts", 3)), n(p(v, "draw_mult", 1.3f) * 100), n(p(v, "damage_mult", 0.85f) * 100),
                    n(p(v, "spread_mult", 5))};
            case "blocking" -> new Object[]{n(p(v, "block_mult", 0.5f) * 100), n(p(v, "wear", 1))};
            case "parry" -> new Object[]{n(p(v, "parry_ticks", 6) / FTuning.TICKS_PER_SECOND), n(p(v, "cone", 110)), n(p(v, "capacity_mult", 0.65f) * 100)};
            case "deflect" -> new Object[]{n(p(v, "return_speed", 0.8f) * 100), n(p(v, "melee_mult", 0.75f) * 100)};
            case "bulwark" -> new Object[]{n(p(v, "capacity_mult", 1.5f) * 100), n(p(v, "slow", 0.25f) * 100), n(p(v, "wear_mult", 1.5f) * 100),
                    n(p(v, "range", 2.5f)), n(p(v, "bash_damage", 2)), n(p(v, "bash_cooldown", 80) / FTuning.TICKS_PER_SECOND)};
            case "scoop" -> new Object[]{n(p(v, "side", 1) * 2 + 1), n(p(v, "wear_per_block", 1))};
            case "trench" -> new Object[]{n(p(v, "depth", 1)), n(p(v, "wear_per_block", 2))};
            case "quarry" -> new Object[]{n(p(v, "radius", 1) * 2 + 1), n(p(v, "wear_per_block", 1))};
            case "kama" -> new Object[]{n(p(v, "length", 2)), n(p(v, "cooldown_ticks", 20) / FTuning.TICKS_PER_SECOND)};
            case "rake" -> new Object[]{n(p(v, "radius", 4)), n(p(v, "wear_per_stack", 1))};
            case "scythe" -> new Object[]{n(p(v, "per_wear", 3)), n(p(v, "mob_mult", 0.7f) * 100)};
            case "billhook" -> new Object[]{n(p(v, "bleed_damage", 1)), n(p(v, "bleed_seconds", 5)), n(p(v, "hit_mult", 0.8f) * 100)};
            case "reaping" -> new Object[]{n(p(v, "wear", 1))};
            case "open_face" -> new Object[]{n(p(v, "projectile_mult", 1.3f))};
            case "closed_visor" -> new Object[]{n(p(v, "projectile_mult", 0.6f)), n(p(v, "visibility_mult", 1.5f))};
            case "studded" -> new Object[]{n(p(v, "per_stud", 1)), n(p(v, "max", 3)), n(p(v, "wear", 1))};
            case "cramped" -> new Object[]{n(p(v, "sneak_mult", 0.7f) * 100)};
            case "crown_lever" -> new Object[]{n(p(v, "knock_mult", 1.3f) * 100)};
            case "leg_drag" -> new Object[]{n(p(v, "sprint_exhaust", 0.01f)), n(p(v, "water_mult", 0.85f) * 100)};
            case "shaft_seal" -> new Object[]{n(p(v, "water_mult", 0.9f) * 100)};
            case "cushion_sole" -> new Object[]{n(p(v, "fall_mult", 0.8f) * 100)};
            case "rigid" -> new Object[]{n(p(v, "absorb_mult", 0.7f))};
            case "mail" -> new Object[]{n(p(v, "slash_mult", 0.75f)), n(p(v, "blunt_mult", 1.3f))};
            case "push_through" -> new Object[]{n(p(v, "max", 0.8f) * 100), n(p(v, "exhaustion", 0.3f)), n(p(v, "wear", 1)),
                    n(p(v, "cooldown_ticks", 30) / FTuning.TICKS_PER_SECOND), n(p(v, "ref_mu", 200))};
            case "braced" -> new Object[]{n(p(v, "knock_mult", 0.6f)), n(p(v, "swim_slow", 0.15f) * 100)};
            case "blowback" -> new Object[]{n(p(v, "pressure_limit", 1.2f) * GunTuning.GUN_PROPELLANT_PEAK_PU), n(p(v, "wear_mult", 2f))};
            case "lockup" -> new Object[]{n(p(v, "rating_mult", 1f) * 100), n((1 - p(v, "spread_mult", 1f)) * 100)};
            case "gas_operated" -> new Object[]{n((1 - p(v, "cycle_mult", 0.9f)) * 100), n((p(v, "heat_mult", 1.15f) - 1) * 100), n(p(v, "mass", 0.15f))};
            case "gun_rifling" -> new Object[]{n(p(v, "spread_mult", 0.6f) * 100)};
            case "gun_braced", "gun_foregrip" -> new Object[]{n((1 - p(v, "kick_mult", 0.7f)) * 100), n((1 - p(v, "spread_mult", 0.6f)) * 100)};
            case "open_bolt" -> new Object[]{n(p(v, "idle_ms", 1500) / 1000), n(p(v, "first_shot_spread", 2f))};
            case "belt_fed" -> new Object[]{n(p(v, "reload_mult", 2f))};
            case "trample" -> new Object[]{n(p(v, "min_fall", 3)), n(p(v, "radius", 1.5f)), n(p(v, "weight", 40)),
                    n(p(v, "wear", 1))};
            case "collar" -> new Object[]{n(p(v, "stiff_share", 0.5f) * 100), n(p(v, "flex_share", 0.2f) * 100)};
            case "pauldron" -> new Object[]{n((1 - p(v, "overhead_mult", 0.7f)) * 100), n((1 - p(v, "falling_mult", 0.6f)) * 100)};
            case "poleyn" -> new Object[]{n((1 - p(v, "fall_mult", 0.75f)) * 100), n((1 - p(v, "stagger_mult", 0.5f)) * 100)};
            case "vambrace" -> new Object[]{n(p(v, "light_damage", 4)), n((1 - p(v, "parry_mult", 0.6f)) * 100), n((1 - p(v, "stagger_mult", 0.5f)) * 100)};
            case "hobnails" -> new Object[]{n(p(v, "grip_mult", 0.3f) * 100), n((p(v, "visibility_mult", 1.15f) - 1) * 100)};
            case "spurs" -> new Object[]{n(p(v, "boost_ticks", 60) / FTuning.TICKS_PER_SECOND), n(p(v, "level", 1)), n(p(v, "cooldown_ticks", 200) / FTuning.TICKS_PER_SECOND)};
            default -> new Object[0];
        };
        return Optional.of(new Modifier(Kind.TRAIT, id, name(Kind.TRAIT, id),
                Component.translatable("modular.feedback.desc.trait." + id, args), null));
    }

    private static float p(Map<String, Float> values, String name, float fallback) {
        return values.getOrDefault(name, fallback);
    }

    private static String n(float value) {
        return Instruments.format(value, Instrument.TRUTH);
    }
}

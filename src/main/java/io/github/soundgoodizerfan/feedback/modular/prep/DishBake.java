// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign.Part;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.DishFigures;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;

/**
 * What a dish is, from its parts: a pure function of the
 * design and the material table, so it reads each part's {@link FoodState} off {@link Part#measures} where the
 * Tool Table put it. A dish is as good as its worst part for hazards, and a bowl can only hold so much meal.
 *
 * <p>The dish also leaves with a {@link FoodState} of its own (rot of the worst part, the rest blended by part
 * volume) that the lazy clock then ages. Wet parts wet the dry ones (migration, spec 2.3): the blend is conserved, a
 * dry part beside a wet one is soaked, and the container's seal scales how far the water travels.
 */
public final class DishBake {

    private DishBake() {
    }

    /**
     * The meal the parts make. {@code litres} is the container's volume; the rest are the figures the stack's
     * {@code food} and {@code meal} components are written from. {@code pathogen} and {@code toxin} are over the
     * salt's tolerance (what is shown); {@code state} holds them raw, as {@link Cooking#apply} divides them again.
     * {@code overflow} is the mB of food over the container's volume; {@code wetHunger} and {@code wetSaturation} are the
     * wettest part's share of the figures, which spilling takes from; {@code seal} is the container's;
     * {@code cut} is the food parts' mean cut level (0 whole, 1 sliced, 2 minced), which shortens the eating.
     */
    public record Dish(float hunger, float saturation, float pathogen, float toxin, float charred,
                       float fat, float fibre, float litres, Map<String, Float> compounds, FoodState state,
                       float overflow, float wetHunger, float wetSaturation, int seal, float cut) {}

    /** The pot serving words, so a soup's name can say which one it was poured from. */
    public static final java.util.List<String> SERVINGS = java.util.List.of("broth", "stew", "scorched");

    /** A pot serving's figures as part state: its baked nutrition, load, fat and fibre, its compounds as {@code c:name}. */
    public static Map<String, Float> servingState(net.minecraft.world.item.ItemStack stack) {
        Map<String, Float> out = new HashMap<>();
        FoodProperties food = stack.has(DataComponents.FOOD) ? stack.get(DataComponents.FOOD) : stack.getItem().components().get(DataComponents.FOOD);
        io.github.soundgoodizerfan.feedback.item.Meal meal = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.MEAL.get());
        if (food != null) {
            out.put(HUNGER, (float) food.nutrition());
            out.put(SATURATION, food.saturation());
            food.effects().stream().filter(e -> e.effect().getEffect().equals(net.minecraft.world.effect.MobEffects.POISON))
                    .findFirst().ifPresent(e -> out.put(TOXIN, e.probability()));
        }
        if (meal != null) {
            out.put(PATHOGEN, meal.pathogen());
            out.put("fat", meal.fat());
            out.put("fibre", meal.fibre());
            out.put(SERVING, (float) Math.max(0, SERVINGS.indexOf(meal.dish())));
            meal.compounds().forEach((name, strength) -> out.put(COMPOUND + name, strength));
            meal.ingredients().forEach((name, share) -> out.put(ING + name, share));
        }
        return out;
    }

    /** The part state that carries a food's state ({@link FoodState}), written by the Tool Table. */
    private static final String COOK = "cook", MOISTURE = "moisture", PATHOGEN = "pathogen", TOXIN = "toxin",
            CHARRED = "charred", ROT = "rot", SMOKE = "smoke", SALT = "salt",
            HUNGER = "hunger", SATURATION = "saturation", COMPOUND = "c:";
    /** The dim a kneaded dough part carries: its {@link io.github.soundgoodizerfan.feedback.process.FoodKnead} grade. Absent is unkneaded. */
    public static final String KNEAD = "knead";
    /** The dim prefix of a serving's ingredient share: {@code ing:<material path>}. */
    public static final String ING = "ing:";
    /** The dim a serving part carries: which of {@link #SERVINGS} it is. A dish's name reads it. */
    public static final String SERVING = "serving";

    /** A food's state as state on its part: the one place the key names are spelled. */
    public static Map<String, Float> stateOf(FoodState s) {
        Map<String, Float> out = new HashMap<>();
        out.put(COOK, s.cook());
        out.put(MOISTURE, s.moisture());
        out.put(PATHOGEN, s.pathogen());
        out.put(TOXIN, s.toxin());
        out.put(CHARRED, s.charred());
        out.put(ROT, s.rot());
        out.put(SMOKE, s.smoke());
        out.put(SALT, s.salt());
        return out;
    }

    /** The state of a food that nothing has happened to: its material's own, cooked through if the item is the cooked form. */
    public static FoodState fresh(Material.Food food, String form) {
        boolean cooked = form.equals("cooked");
        return new FoodState(cooked ? 1f : 0f, food.moisture(), cooked ? 0f : food.pathogen(), food.toxin(), 0f, 0f, 0L, ThermalTuning.AMBIENT_TU.value(), 0f, 0f);
    }

    /** A food part's cut (level, grade) and pour off its state; absent state is whole, and a finish nobody poured is the automation floor. */
    private static final String CUT = "cut", EVENNESS = "evenness", POUR = "pour";

    public static FoodState stateOf(Part p, Material.Food food) {
        FoodState f = fresh(food, p.form());
        return new FoodState(p.state(COOK, f.cook()), p.state(MOISTURE, f.moisture()), p.state(PATHOGEN, f.pathogen()),
                p.state(TOXIN, f.toxin()), p.state(CHARRED, f.charred()), p.state(ROT, f.rot()), 0L, f.envTu(), p.state(SMOKE, 0f), p.state(SALT, 0f));
    }

    /** The same read off a loose piece (a fill). */
    public static FoodState stateOf(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill p, Material.Food food) {
        FoodState f = fresh(food, p.form());
        return new FoodState(p.state(COOK, f.cook()), p.state(MOISTURE, f.moisture()), p.state(PATHOGEN, f.pathogen()),
                p.state(TOXIN, f.toxin()), p.state(CHARRED, f.charred()), p.state(ROT, f.rot()), 0L, f.envTu(), p.state(SMOKE, 0f), p.state(SALT, 0f));
    }

    /** How the knead scales a dough part, as {@link Cooking#apply} scales a loaf: its class, or the unskilled floor for dough nobody kneaded; 1 for anything else. */
    private static float kneaded(Part p, Material m) {
        if (!m.traits().contains(Material.Trait.KNEADABLE))
            return 1f;
        float grade = p.state(KNEAD, -1f);
        // a drawing is dough as a baker would knead it (a good one), not the floor of dough nobody has touched yet
        if (grade < 0f && io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.drawing())
            return new io.github.soundgoodizerfan.feedback.process.FoodKnead(io.github.soundgoodizerfan.feedback.process.FoodKnead.GOOD).scale();
        return grade < 0f ? FTuning.KNEAD_UNKNEADED_SCALE : new io.github.soundgoodizerfan.feedback.process.FoodKnead(Math.round(grade)).scale();
    }

    private static Optional<FoodProperties> eaten(Material m, String form) {
        ResourceLocation id = m.forms().get(form);
        return id == null ? Optional.empty()
                : BuiltInRegistries.ITEM.getOptional(id).map(i -> i.components().get(DataComponents.FOOD));
    }

    /**
     * Water across each neighbouring pair of food parts: {@code k} of the gap moves from the wetter to the drier, so the sum is
     * conserved. A part under the dry line beside one over the soggy line is soaked.
     */
    private static float[] migrate(float[] m, int n, boolean[] soaked, float k) {
        float[] out = java.util.Arrays.copyOf(m, n);
        if (k <= 0f)
            return out;
        for (int i = 0; i + 1 < n; i++) {
            int lo = m[i] < m[i + 1] ? i : i + 1, hi = i + i + 1 - lo;
            float t = k * (m[hi] - m[lo]) / 2f;
            out[lo] += t;
            out[hi] -= t;
            if (m[lo] < ModularTuning.DISH_DRY_MOISTURE && m[hi] > ModularTuning.DISH_SOGGY_MOISTURE)
                soaked[lo] = true;
        }
        return out;
    }

    /** The dish design on {@code stack} (old schema, ruled for dishes): {@link FModular#DISH_DESIGN}, else the stack's build read through {@link #design}; null for a stack that is no dish. */
    public static ModularDesign designOf(net.minecraft.world.item.ItemStack stack) {
        ModularDesign held = stack.get(io.github.soundgoodizerfan.feedback.registry.FModular.DISH_DESIGN.get());
        if (held != null)
            return held;
        io.github.soundgoodizerfan.feedback.modular.schema.GearBuild build = ModularStacks.build(stack);
        return build == null || ModularTypes.known(build.type()) == null ? null : design(build);
    }

    /**
     * The dish boundary: a build whose type is an old-schema dish type, as the {@link ModularDesign} the dish code reads. Each old role
     * is the socket of its name; the first fill of a socket becomes the part, its other materials the part's slots.
     * shortcut: a socket holding several fills keeps only the first, until a dish role takes more than one part.
     */
    public static ModularDesign design(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild build) {
        ModularType type = ModularTypes.known(build.type());
        List<Part> parts = new java.util.ArrayList<>();
        if (type != null)
            for (var e : type.roles().entrySet()) {
                var f = build.fill(e.getValue().name());
                if (f == null)
                    continue;
                java.util.Map<String, io.github.soundgoodizerfan.feedback.process.Measures.Slot> slots = new HashMap<>();
                f.materials().forEach((slotName, id) -> {
                    if (!id.equals(f.material()))
                        slots.put(slotName, new io.github.soundgoodizerfan.feedback.process.Measures.Slot(id, ""));
                });
                var m = new io.github.soundgoodizerfan.feedback.process.Measures(f.axes(), f.work(), f.attuned(), f.state(), slots, f.aimed(), f.dye());
                String kind = f.form().equals(f.part().getPath()) ? "" : f.part().getPath();
                parts.add(new Part(e.getKey(), f.material(), f.form(), f.count(), kind, f.variant(), f.flaw(), m, f.held()));
            }
        return new ModularDesign(build.type(), parts, build.edge(), build.colour(), build.fine());
    }

    /** The dish a build makes: the build read through {@link #design}, baked by the old dish type. */
    public static Optional<Dish> of(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild build,
                                    io.github.soundgoodizerfan.feedback.modular.schema.GearData data, Map<ResourceLocation, Material> materials) {
        ModularType type = ModularTypes.known(build.type());
        return type == null ? Optional.empty() : of(design(build), type, materials);
    }

    /** The dish {@code design} makes, or empty with no container or no food, or a food part with no {@code food} block. */
    public static Optional<Dish> of(ModularDesign design, ModularType type, Map<ResourceLocation, Material> materials) {
        Part container = design.part(type.primary());
        if (container == null)
            return Optional.empty();
        ModularType.Role containerRole = type.roles().get(type.primary());
        // The container's form moves what it holds (a crock holds more, a satay stick fewer pieces) and how well it covers (a crock has a lid).
        // A hand-laid dough's crust does the same: a rolled one holds more filling, a flat or lattice one lets the heat and steam through.
        float litres = containerRole.litres() * container.count()
                * containerRole.paramOf(container, "holds", type.shapeParam(container, "holds", 1f));
        int seal = Math.round(containerRole.paramOf(container, "seal", type.shapeParam(container, "seal", containerRole.seal())));
        // Moisture migration: each food part's water in laying order, and where it ends up for its doneness and soaking.
        java.util.IdentityHashMap<Part, Integer> slot = new java.util.IdentityHashMap<>();
        float[] water = new float[design.parts().size()];
        int foods = 0;
        for (Part p : design.parts()) {
            Material m = (p == container && !container.kind().isEmpty()) ? null : materials.get(p.material());
            if (m == null)
                continue;
            if (m.traits().contains(Material.Trait.BROTH))
                water[foods] = ModularTuning.SERVING_MOISTURE;
            else if (m.food().isPresent())
                water[foods] = stateOf(p, m.food().get()).moisture();
            else
                continue;
            slot.put(p, foods++);
        }
        boolean[] soaked = new boolean[foods];
        float[] migrated = migrate(water, foods, soaked, ModularTuning.MIGRATION * DishFigures.sealScale(seal));
        float fill = 0, wetMoisture = -1, wetHunger = 0, wetSaturation = 0;
        float hunger = 0, saturation = 0, pathogen = 0, toxinMass = 0, charred = 0, fatMass = 0, fibreMass = 0, volume = 0;
        int foodParts = 0;
        float cutSum = 0, moistureSum = 0, smokeSum = 0, saltSum = 0, salineMb = 0, rot = 0, rawest = 1f;
        Map<String, Float> compoundMass = new HashMap<>();
        for (Part p : design.parts()) {
            // A shaped container (bowl, skewer) is no food; a flatbread is both container and food, and counts as any food part.
            if (p == container && !container.kind().isEmpty())
                continue;
            Material m = materials.get(p.material());
            if (m == null)
                return Optional.empty();
            // A pot serving is a food already baked: its nutrition counts once, and the pot's water is in it.
            if (m.traits().contains(Material.Trait.BROTH)) {
                float v = FTuning.DISH_PART_MB;
                // a drawing has no ladle to fill: its serving is read as a bowl of stew
                boolean ladled = !io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.drawing() || p.measures().state().containsKey(HUNGER);
                float servedHunger = ladled ? p.state(HUNGER, 0f) : ModularTuning.SERVING_REF_HUNGER;
                float servedSaturation = ladled ? p.state(SATURATION, 0f) : ModularTuning.SERVING_REF_SATURATION;
                hunger += servedHunger;
                saturation += servedSaturation;
                if (ModularTuning.SERVING_MOISTURE > wetMoisture) {
                    wetMoisture = ModularTuning.SERVING_MOISTURE;
                    wetHunger = servedHunger;
                    wetSaturation = servedSaturation;
                }
                fill += v;
                pathogen = Math.max(pathogen, p.state(PATHOGEN, 0f));
                toxinMass += p.state(TOXIN, 0f) * v;
                fatMass += p.state("fat", 0f) * v;
                fibreMass += p.state("fibre", 0f) * v;
                p.measures().state().forEach((key, strength) -> {
                    if (key.startsWith(COMPOUND))
                        compoundMass.merge(key.substring(COMPOUND.length()), strength * v, Float::sum);
                });
                moistureSum += ModularTuning.SERVING_MOISTURE * v;
                volume += v;
                continue;
            }
            // A salt is no food but a seasoning: it feeds nothing, and it raises what the dish tolerates.
            if (m.food().isEmpty()) {
                if (!m.traits().contains(Material.Trait.SALINE))
                    return Optional.empty();
                saltSum += FTuning.DISH_PART_MB;
                salineMb += FTuning.DISH_PART_MB;
                continue;
            }
            Material.Food food = m.food().get();
            FoodState s = stateOf(p, food);
            rawest = Math.min(rawest, s.cook());
            int at = slot.get(p);
            boolean soak = soaked[at];
            // The water that has crept in decides whether it still counts as dried out; the dish keeps its own blend.
            FoodState wetted = new FoodState(s.cook(), migrated[at], s.pathogen(), s.toxin(), s.charred(), s.rot(), 0L, s.envTu(), s.smoke(), s.salt());
            int cutLevel = Math.round(p.state(CUT, 0f));
            cutSum += cutLevel;
            foodParts++;
            boolean ragged = cutLevel > 0 && Math.round(p.state(EVENNESS, 0f)) == FoodCut.RAGGED;
            // Part.role is the role's letter; the finish is the type's after role.
            float pour = p.role().equals(type.afterRole()) ? p.state(POUR, ModularTuning.POUR_AUTOMATION) : 1f;
            // The same raw-to-done interpolation the pot makes, then the ladder's scale and what rot has taken.
            FoodProperties held = eaten(m, p.form()).orElse(null);
            FoodProperties done = eaten(m, "cooked").orElse(held);
            if (held == null && done == null)
                continue;
            // A raw form that is no food (an egg, a pumpkin) feeds nothing until it is cooked: interpolate from zero.
            if (held == null)
                held = new FoodProperties(0, 0f, false, done.eatSeconds(), Optional.empty(), java.util.List.of());
            if (p.form().equals("cooked"))
                done = held;
            float scale = switch (Cooking.doneness(new Cooking.Entry(food, FTuning.FOOD_CHAR_TU, Optional.empty()), wetted)) {
                case DRIED -> soak ? 1f : FTuning.FOOD_DRIED_SCALE;
                case CHARRED -> FTuning.FOOD_CHARRED_SCALE;
                default -> 1f;
            } * (soak ? ModularTuning.SOAK_SCALE : 1f) * kneaded(p, m);
            float h = (held.nutrition() + (done.nutrition() - held.nutrition()) * s.cook()) * scale;
            float sat = (held.saturation() + (done.saturation() - held.saturation()) * s.cook()) * scale;
            hunger += h;
            saturation += sat;
            if (s.moisture() > wetMoisture) {
                wetMoisture = s.moisture();
                wetHunger = h;
                wetSaturation = sat;
            }
            pathogen = Math.max(pathogen, Math.max(s.pathogen(), s.rot() * FTuning.FOOD_ROT_PATHOGEN));
            // A ragged cut's thick middle stays underdone: a cooked part keeps a residue the later heat step has to clear.
            if (ragged && s.cook() >= 1f)
                pathogen = Math.max(pathogen, Math.min(food.pathogen(), FTuning.CUT_RAGGED_PATHOGEN_FLOOR));
            charred = Math.max(charred, s.charred());
            float v = FTuning.DISH_PART_MB;
            // Rot is the worst part's, and takes its share off the whole dish when it is read; the rest blend by volume.
            rot = Math.max(rot, s.rot());
            moistureSum += s.moisture() * v;
            smokeSum += s.smoke() * v;
            saltSum += s.salt() * v;
            toxinMass += s.toxin() * v;
            fatMass += food.fat() * v;
            // Small pieces give up what is in them sooner: less fibre holding it back.
            fibreMass += food.fibre() * Math.max(0f, 1f - ModularTuning.CUT_FIBRE_LOSS_PER_LEVEL * cutLevel) * v;
            food.actives().forEach((name, strength) -> compoundMass.merge(name, strength * pour * v, Float::sum));
            volume += v;
            if (p != container)
                fill += v;
        }
        if (volume <= 0)
            return Optional.empty();
        // A bowl cannot hold a feast: the cap falls on hunger and saturation together, so a small bowl is a small meal.
        float cap = litres * ModularTuning.DISH_HUNGER_PER_LITRE;
        if (hunger > cap) {
            wetHunger *= cap / hunger;
            wetSaturation *= cap / hunger;
            saturation *= cap / hunger;
            hunger = cap;
        }
        Map<String, Float> compounds = new HashMap<>();
        float total = volume;
        compoundMass.forEach((name, mass) -> compounds.put(name, mass / total));
        float salt = saltSum / (volume + salineMb);
        float pathogenTol = Cooking.tolerance(salt, compounds, "pathogen");
        float toxinTol = Cooking.tolerance(salt, compounds, "toxin");
        // A dish is served: cooked through, unstamped until first read (the lazy clock treats that as now). One that bakes is as raw as its rawest part.
        FoodState state = new FoodState(type.bakes() ? rawest : 1f, moistureSum / volume, pathogen, toxinMass / volume, charred, rot, 0L, ThermalTuning.AMBIENT_TU.value(), smokeSum / volume, salt);
        return Optional.of(new Dish(hunger, saturation, pathogen / pathogenTol, toxinMass / volume / toxinTol, charred, fatMass / volume, fibreMass / volume, litres, compounds, state,
                Math.max(0f, fill - litres * 1000f), wetHunger, wetSaturation, seal, foodParts == 0 ? 0f : cutSum / foodParts));
    }

    /**
     * A dish was carried (picked up or dropped): if it is overfull it loses a share of the wettest part, until it is down to what
     * its container holds. Server side; the baked hunger and saturation fall, the toxin and pathogen load do not (the water went,
     * the load stayed). A covered container spills less, a sealed one not at all.
     */
    public static void carry(net.minecraft.world.item.ItemStack stack) {
        DishFigures f = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.DISH_FIGURES.get());
        if (f == null || !f.spilling())
            return;
        float lost = Math.min(f.room(), f.spilled() + ModularTuning.SPILL_SHARE * f.room() * DishFigures.sealScale(f.seal()));
        if (lost <= f.spilled())
            return;
        stack.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.DISH_FIGURES.get(),
                new DishFigures(f.hunger(), f.saturation(), f.eatSeconds(), f.moisture(), lost, f.overflow(), f.seal()));
        // shortcut: a dish stack holds no build to rebake, so the spill shows from its figures only; rebake once dish stacks carry a build.
        ModularStacks.rebake(stack);
    }
}

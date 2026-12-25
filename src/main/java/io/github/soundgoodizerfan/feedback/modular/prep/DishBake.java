// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.DishFigures;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;

/**
 * What a dish is, from its parts: a pure function of the
 * build and the material table, so it reads each fill's {@link FoodState} off {@link Fill#state} where the
 * Prep Table put it. A dish is as good as its worst part for hazards, and a bowl can only hold so much meal.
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

    /** The part state that carries a food's state ({@link FoodState}), written by the Prep Table. */
    private static final String COOK = "cook", MOISTURE = "moisture", PATHOGEN = "pathogen", TOXIN = "toxin",
            CHARRED = "charred", ROT = "rot", SMOKE = "smoke", SALT = "salt", ENV = "env",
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
        out.put(ENV, s.tempTu());
        return out;
    }

    /** The state of a food that nothing has happened to: its material's own, cooked through if the item is the cooked form. */
    public static FoodState fresh(Material.Food food, String form) {
        boolean cooked = form.equals("cooked");
        return new FoodState(cooked ? 1f : 0f, food.moisture(), cooked ? 0f : food.pathogen(), food.toxin(), 0f, 0f, 0L, ThermalTuning.AMBIENT_TU.value(), 0f, 0f);
    }

    /** A food part's cut (level, grade) and pour off its state; absent state is whole, and a finish nobody poured is the automation floor. */
    private static final String CUT = "cut", EVENNESS = "evenness", POUR = "pour";
    /** How much of the whole food a part is ({@link FoodCut#share}): its volume and nutrition go by it. Absent is a whole food. */
    public static final String SHARE = "share";

    public static FoodState stateOf(Fill p, Material.Food food) {
        FoodState f = fresh(food, p.form());
        return new FoodState(p.state(COOK, f.cook()), p.state(MOISTURE, f.moisture()), p.state(PATHOGEN, f.pathogen()),
                p.state(TOXIN, f.toxin()), p.state(CHARRED, f.charred()), p.state(ROT, f.rot()), 0L, p.state(ENV, f.tempTu()), p.state(SMOKE, 0f), p.state(SALT, 0f));
    }

    /** How the knead scales a dough part, as {@link Cooking#apply} scales a loaf: its class, or the unskilled floor for dough nobody kneaded; 1 for anything else. */
    private static float kneaded(Fill p, Material m) {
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
     * Water across each touching pair of food parts ({@link DishZones#exchange}): {@code k} of the gap moves from the wetter to the drier, so
     * the sum is conserved. A part under the dry line beside one over the soggy line is soaked.
     */
    private static float[] migrate(float[] m, List<int[]> pairs, boolean[] soaked, float k) {
        float[] out = DishZones.exchange(m, pairs, k);
        if (k <= 0f)
            return out;
        for (int[] p : pairs) {
            int lo = m[p[0]] < m[p[1]] ? p[0] : p[1], hi = p[0] + p[1] - lo;
            if (m[lo] < ModularTuning.DISH_DRY_MOISTURE && m[hi] > ModularTuning.DISH_SOGGY_MOISTURE)
                soaked[lo] = true;
        }
        return out;
    }

    /**
     * Which food parts touch: with the plate's zones ({@link DishZones}, each part's {@link DishZones#ZONE} state) only the cells that touch
     * (a dough container touches all, a rolled container folds every cell together); a build with no zone state keeps laying order, each
     * part against the next.
     */
    private static List<int[]> touching(GearType type, Fill container, boolean shell, List<Fill> foods) {
        DishZones zones = DishZones.of(type);
        int n = foods.size();
        boolean placed = zones.any() && foods.stream().anyMatch(f -> f.state(DishZones.ZONE, -1f) >= 0f);
        List<int[]> out = new java.util.ArrayList<>();
        if (!placed) {
            for (int i = 0; i + 1 < n; i++)
                out.add(new int[] {i, i + 1});
            return out;
        }
        int[] zone = new int[n];
        boolean[] box = new boolean[n];
        for (int i = 0; i < n; i++) {
            Fill f = foods.get(i);
            zone[i] = Math.round(f.state(DishZones.ZONE, -1f));
            box[i] = f == container && !shell;
        }
        return zones.pairs(zone, box, container != null && zones.rolledBy(container.variant()));
    }

    /** The dish build on {@code stack}, or null for a stack that is no dish. */
    public static GearBuild buildOf(net.minecraft.world.item.ItemStack stack) {
        GearBuild build = ModularStacks.build(stack);
        return build == null || GearData.known().dishes().get(build.type()) == null ? null : build;
    }

    /** The word a dish's finish socket asks for: the seasoning a minigame pours on once the dish is made. */
    public static final String FINISH = "dish_finish";

    /** The socket of {@code type} its finish goes in, or null for a dish with none (a loaf). */
    public static String finish(GearType type) {
        return type.sockets().entrySet().stream().filter(e -> FINISH.equals(e.getValue().wants().word())).map(Map.Entry::getKey)
                .findFirst().orElse(null);
    }

    /** Whether {@code f} in {@code socket} is a shaped container (a bowl, a skewer): no food, and named by its part. */
    public static boolean shell(GearType type, String socket, Fill f, GearData data) {
        GearPart part = data.parts().get(f.part());
        return socket.equals(type.primary()) && part != null && part.stockFills().isEmpty();
    }

    /** The word a container goes by: its part when shaped ({@code ceramic_bowl}), else its material ({@code dough}). */
    public static String containerKind(GearType type, Fill f, GearData data) {
        return shell(type, type.primary(), f, data) ? f.part().getPath() : f.material().getPath();
    }

    /** Whether the dish is baked after it is put together (a loaf, a pie): it leaves as raw as its rawest part. */
    public static boolean bakes(GearType type) {
        var c = type.carried();
        return c.has("bakes") && c.get("bakes").getAsBoolean();
    }

    /** A number of the fill's part: its variant's own over the part's. */
    private static float param(GearPart part, Fill f, String name, float fallback) {
        Float own = part.variant(f.variant()).map(v -> v.params().get(name)).orElse(null);
        return own != null ? own : part.params().getOrDefault(name, fallback);
    }

    /** The dish a build makes, or empty for a build of no dish type, with no container or no food, or a food part with no {@code food} block. */
    public static Optional<Dish> of(GearBuild build, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.dishes().get(build.type());
        Fill container = type == null ? null : build.fill(type.primary());
        GearPart containerPart = container == null ? null : data.parts().get(container.part());
        if (containerPart == null)
            return Optional.empty();
        // The container's shape moves what it holds (a crock holds more, a satay stick fewer pieces) and how well it covers (a crock has a lid).
        // A hand-laid dough's crust does the same: a rolled one holds more filling, a flat or lattice one lets the heat and steam through.
        float litres = containerPart.litres() * container.count() * param(containerPart, container, "holds", 1f);
        int seal = Math.round(param(containerPart, container, "seal", 0f));
        // A shaped container (bowl, skewer) is no food; a dough one (a loaf, a flatbread) is both container and food.
        boolean shell = containerPart.stockFills().isEmpty();
        String finish = finish(type);
        List<Map.Entry<String, Fill>> parts = new java.util.ArrayList<>();
        // A drawing holds several of one food as one fill with a count; on the plate each is its own piece.
        build.sockets().forEach((socket, fills) -> fills.forEach(f -> {
            if (f == container || f.count() <= 1)
                parts.add(Map.entry(socket, f));
            else
                for (int i = 0; i < f.count(); i++)
                    parts.add(Map.entry(socket, f.withCount(1)));
        }));
        // Moisture migration: each food part's water in laying order, and where it ends up for its doneness and soaking.
        java.util.IdentityHashMap<Fill, Integer> slot = new java.util.IdentityHashMap<>();
        float[] water = new float[parts.size()];
        float[] heat = new float[parts.size()];
        List<Fill> foodFills = new java.util.ArrayList<>();
        int foods = 0;
        for (Map.Entry<String, Fill> e : parts) {
            Fill p = e.getValue();
            Material m = (p == container && shell) ? null : materials.get(p.material());
            if (m == null)
                continue;
            if (m.traits().contains(Material.Trait.BROTH)) {
                water[foods] = ModularTuning.SERVING_MOISTURE;
                heat[foods] = p.state(ENV, ThermalTuning.AMBIENT_TU.value());
            } else if (m.get(MaterialFacets.FOOD).isPresent()) {
                FoodState own = stateOf(p, m.get(MaterialFacets.FOOD).get());
                water[foods] = own.moisture();
                heat[foods] = own.tempTu();
            } else
                continue;
            foodFills.add(p);
            slot.put(p, foods++);
        }
        boolean[] soaked = new boolean[foods];
        List<int[]> pairs = touching(type, container, shell, foodFills);
        float exchangeK = ModularTuning.MIGRATION * DishFigures.sealScale(seal);
        float[] migrated = migrate(water, pairs, soaked, exchangeK);
        // Warmth walks the same touching pairs: a warm end warms what it touches, the sum kept. The dish leaves at the mean of its parts.
        float[] warmed = DishZones.exchange(java.util.Arrays.copyOf(heat, foods), pairs, exchangeK);
        float warmth = 0f;
        for (float w : warmed)
            warmth += w;
        warmth = foods == 0 ? ThermalTuning.AMBIENT_TU.value() : warmth / foods;
        float fill = 0, wetMoisture = -1, wetHunger = 0, wetSaturation = 0;
        float hunger = 0, saturation = 0, pathogen = 0, toxinMass = 0, charred = 0, fatMass = 0, fibreMass = 0, volume = 0;
        int foodParts = 0;
        float cutSum = 0, moistureSum = 0, smokeSum = 0, saltSum = 0, salineMb = 0, rot = 0, rawest = 1f;
        Map<String, Float> compoundMass = new HashMap<>();
        for (Map.Entry<String, Fill> e : parts) {
            Fill p = e.getValue();
            if (p == container && shell)
                continue;
            Material m = materials.get(p.material());
            if (m == null)
                return Optional.empty();
            // A pot serving is a food already baked: its nutrition counts once, and the pot's water is in it.
            if (m.traits().contains(Material.Trait.BROTH)) {
                float v = FTuning.DISH_PART_MB;
                // a drawing has no ladle to fill: its serving is read as a bowl of stew
                boolean ladled = !io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.drawing() || p.state().containsKey(HUNGER);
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
                p.state().forEach((key, strength) -> {
                    if (key.startsWith(COMPOUND))
                        compoundMass.merge(key.substring(COMPOUND.length()), strength * v, Float::sum);
                });
                moistureSum += ModularTuning.SERVING_MOISTURE * v;
                volume += v;
                continue;
            }
            // A salt is no food but a seasoning: it feeds nothing, and it raises what the dish tolerates.
            if (m.get(MaterialFacets.FOOD).isEmpty()) {
                if (!m.traits().contains(Material.Trait.SALINE))
                    return Optional.empty();
                saltSum += FTuning.DISH_PART_MB;
                salineMb += FTuning.DISH_PART_MB;
                continue;
            }
            Material.Food food = m.get(MaterialFacets.FOOD).get();
            FoodState s = stateOf(p, food);
            rawest = Math.min(rawest, s.cook());
            int at = slot.get(p);
            boolean soak = soaked[at];
            // The water that has crept in decides whether it still counts as dried out; the dish keeps its own blend.
            FoodState wetted = new FoodState(s.cook(), migrated[at], s.pathogen(), s.toxin(), s.charred(), s.rot(), 0L, s.tempTu(), s.smoke(), s.salt());
            int cutLevel = Math.round(p.state(CUT, 0f));
            cutSum += cutLevel;
            foodParts++;
            boolean ragged = cutLevel > 0 && Math.round(p.state(EVENNESS, 0f)) == FoodCut.RAGGED;
            float pour = e.getKey().equals(finish) ? p.state(POUR, ModularTuning.POUR_AUTOMATION) : 1f;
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
            float share = p.state(SHARE, 1f);
            float scale = share * switch (Cooking.doneness(new Cooking.Entry(food, FTuning.FOOD_CHAR_TU, Optional.empty()), wetted)) {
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
            float v = FTuning.DISH_PART_MB * share;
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
        FoodState state = new FoodState(bakes(type) ? rawest : 1f, moistureSum / volume, pathogen, toxinMass / volume, charred, rot, 0L, warmth, smokeSum / volume, salt);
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
        ModularStacks.rebake(stack);
    }
}

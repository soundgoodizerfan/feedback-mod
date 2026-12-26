// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.DishFigures;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodKnead;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.process.HostDish;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * What a dish is, from its container and the foods in it: a pure function of the build and the material table, so it reads each fill's
 * {@link FoodState} off {@link Fill#state}, where {@link Plating} put it. A dish has two sockets: the container, and {@link #FOOD}, whose
 * fills are the foods in the order they were laid. No food has a role: any food goes in any container, and the container decides physics
 * only (its volume, whether a liquid stays in, how well it covers, whether it is baked whole).
 *
 * <p>A dish is as good as its worst part for hazards, and a bowl can only hold so much meal. It leaves with a {@link FoodState} of its own
 * (rot of the worst part, the rest blended by volume) that the lazy clock then ages. Each food touches the one below it and the one above:
 * water and warmth cross between them, a dry food beside a wet one is soaked, and the container's seal scales how far the water travels.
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

    /** The socket of every dish type its foods lie in, in laying order. */
    public static final String FOOD = "food";

    /** The pot serving words, so a soup's name can say which one it was poured from. */
    public static final List<String> SERVINGS = List.of("broth", "stew", "scorched", "sauce");

    /** A sauce fill's figures as part state: the water it is, how well it holds, and the share of that hold only an emulsion gives. {@link #SHARE} is how much of a serving it is. */
    public static final String SAUCE_WATER = "water", SAUCE_HOLD = "hold", SAUCE_BOUND = "bound";
    /** A sauce fill's fat nothing holds, and the fat its binder can still take, both shares of the whole. */
    public static final String SAUCE_LOOSE = "loose", SAUCE_BINDER = "binder";
    /** How cooked what is in a sauce fill is, 0..1. */
    public static final String SAUCE_COOK = "done";

    /** The part state that carries a food's state ({@link FoodState}), written when it is laid. */
    private static final String COOK = "cook", MOISTURE = "moisture", PATHOGEN = "pathogen", TOXIN = "toxin",
            CHARRED = "charred", ROT = "rot", SMOKE = "smoke", SALT = "salt", ENV = "env",
            HUNGER = "hunger", SATURATION = "saturation", COMPOUND = "c:";
    /** The dim a kneaded dough part carries: its {@link FoodKnead} grade. Absent is unkneaded. */
    public static final String KNEAD = "knead";
    /** The dim prefix of a serving's ingredient share: {@code ing:<material path>}. */
    public static final String ING = "ing:";
    /** The dim prefix of how a food was cooked ({@code FOOD_METHOD}): {@code by:<method>}, 1. */
    public static final String METHOD = "by:";
    /** The dim a serving part carries: which of {@link #SERVINGS} it is. A dish's name reads it. */
    public static final String SERVING = "serving";
    /** A food part's cut, level and grade; absent is whole. */
    public static final String CUT = "cut", EVENNESS = "evenness";
    /** How much of the whole food a part is ({@link FoodCut#share}): its volume and nutrition go by it. Absent is a whole food. */
    public static final String SHARE = "share";

    /** A pot serving's figures as part state: its baked nutrition, load, fat and fibre, its compounds as {@code c:name}. */
    public static Map<String, Float> servingState(ItemStack stack) {
        // The words aging a dish writes are there from the start, so two ladles of one pot stay alike.
        Map<String, Float> out = new HashMap<>(Map.of(PATHOGEN, 0f, TOXIN, 0f, ENV, ThermalTuning.AMBIENT_TU.value()));
        FoodProperties food = stack.has(DataComponents.FOOD) ? stack.get(DataComponents.FOOD) : stack.getItem().components().get(DataComponents.FOOD);
        Meal meal = stack.get(FDataComponents.MEAL.get());
        if (food != null) {
            out.put(HUNGER, (float) food.nutrition());
            out.put(SATURATION, food.saturation());
            food.effects().stream().filter(e -> e.effect().getEffect().equals(MobEffects.POISON))
                    .findFirst().ifPresent(e -> out.put(TOXIN, e.probability()));
        }
        if (meal != null) {
            out.put(PATHOGEN, meal.pathogen());
            out.put("fat", meal.fat());
            out.put("fibre", meal.fibre());
            out.put(SERVING, (float) Math.max(0, SERVINGS.indexOf(meal.dish())));
            meal.sauce().ifPresent(s -> out.putAll(coating(s)));
            meal.compounds().forEach((name, strength) -> out.put(COMPOUND + name, strength));
            meal.ingredients().forEach((name, share) -> out.put(ING + name, share));
        }
        return out;
    }

    /** What makes a serving fill a coat ({@link #sauce(Fill)}). A thick stew gets it only when it is poured over food: in a bowl it is what the rest lies in. */
    static Map<String, Float> coating(Meal.Sauce s) {
        return Map.of(SAUCE_WATER, s.water(), SAUCE_HOLD, s.hold(), SAUCE_BOUND, s.bound(), SAUCE_LOOSE, s.loose(), SAUCE_BINDER, s.binder(), SAUCE_COOK, s.cook(),
                SMOKE, s.smoke(), SALT, s.salt());
    }

    /** The inverse of {@link #servingState}: the whole pot serving a serving fill is, as the meal stack it was laid from (its warmth is the caller's to set from {@link #ENV}). */
    public static ItemStack servingOf(Fill f) {
        Map<String, Float> compounds = new HashMap<>(), ingredients = new HashMap<>();
        f.state().forEach((key, v) -> {
            if (key.startsWith(COMPOUND))
                compounds.put(key.substring(COMPOUND.length()), v);
            else if (key.startsWith(ING))
                ingredients.put(key.substring(ING.length()), v);
        });
        Optional<Meal.Sauce> sauce = sauce(f)
                ? Optional.of(new Meal.Sauce(f.state(SAUCE_WATER, 0f), f.state(SAUCE_HOLD, 0f), f.state(SAUCE_BOUND, 0f), f.state(SALT, 0f),
                f.state(SAUCE_LOOSE, 0f), f.state(SAUCE_BINDER, 0f), f.state(SAUCE_COOK, 0f), f.state(SMOKE, 0f))) : Optional.empty();
        float pathogen = f.state(PATHOGEN, 0f);
        ItemStack out = new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.MEAL.get());
        String word = SERVINGS.get(Math.round(f.state(SERVING, 0f)));
        boolean stew = word.equals("stew");
        out.set(FDataComponents.MEAL.get(), new Meal(word, pathogen, compounds, f.state("fat", 0f), f.state("fibre", 0f), ingredients, stew ? Optional.empty() : sauce, stew ? sauce : Optional.empty()));
        out.set(DataComponents.FOOD, new FoodProperties(Math.round(f.state(HUNGER, 0f)), f.state(SATURATION, 0f), false, 1.6f, Optional.empty(),
                Cooking.hazards(pathogen, f.state(TOXIN, 0f), 0f)));
        io.github.soundgoodizerfan.feedback.process.FoodNames.sauce(out);
        return out;
    }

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

    public static FoodState stateOf(Fill p, Material.Food food) {
        FoodState f = fresh(food, p.form());
        return new FoodState(p.state(COOK, f.cook()), p.state(MOISTURE, f.moisture()), p.state(PATHOGEN, f.pathogen()),
                p.state(TOXIN, f.toxin()), p.state(CHARRED, f.charred()), p.state(ROT, f.rot()), 0L, p.state(ENV, f.tempTu()), p.state(SMOKE, 0f), p.state(SALT, 0f));
    }

    // --- what a food is to a dish --------------------------------------------------------------------

    /** Whether it runs: a pot serving or a finished soup or stew. Only a container that holds liquid takes it, and a knife cannot lift it out. */
    public static boolean liquid(Material m) {
        return m.traits().contains(Material.Trait.BROTH) || m.kind().orElse(null) == Material.Kind.DISH;
    }

    /** Whether a serving fill is a sauce, or a thick stew poured as one: it lies on the foods and is none of the eight places. */
    public static boolean sauce(Fill f) {
        return f.state().containsKey(SERVING) && (f.state().containsKey(SAUCE_HOLD) || Math.round(f.state(SERVING, 0f)) == SERVINGS.indexOf("sauce"));
    }

    /** Whether the fill {@code f} of {@code m} is a sauce coating foods. */
    public static boolean coat(Fill f, Material m) {
        return m.traits().contains(Material.Trait.BROTH) && sauce(f);
    }

    /** As {@link #liquid(Material)} for a laid fill: a sauce is a coat and stays where it lies, and a knife still cannot lift it. */
    public static boolean runs(Fill f, Material m) {
        return liquid(m) && !coat(f, m);
    }

    /** Whether it is a dry seasoning (salt, sugar, pepper): a pinch over the dish. It takes no room and lies between no two foods. */
    public static boolean pinch(Material m) {
        return (m.traits().contains(Material.Trait.SALINE) || m.traits().contains(Material.Trait.SEASONING)) && PrepWork.powder(m);
    }

    /** Whether a dish takes it at all: it is eaten raw or cooked, or it is a serving, a seasoning, an enrichment (sugar, butter) or an edible mushroom, which vanilla only lets a stew hold. */
    public static boolean edible(Material m) {
        return m.traits().contains(Material.Trait.BROTH) || m.get(MaterialFacets.FOOD).isPresent()
                && (m.traits().contains(Material.Trait.SALINE) || m.traits().contains(Material.Trait.SEASONING) || m.traits().contains(Material.Trait.ENRICHING)
                        || m.traits().contains(Material.Trait.FUNGAL) || eaten(m, "raw").isPresent() || eaten(m, "cooked").isPresent());
    }

    /** Whether a food in {@code form} can be laid in a dish: as it comes, cooked, or packed into a sausage (a rod). */
    public static boolean laid(String form) {
        return form.equals("raw") || form.equals("cooked") || form.equals("rod");
    }

    private static Optional<FoodProperties> eaten(Material m, String form) {
        // A sausage is one raw item's worth of the same meat.
        ResourceLocation id = m.forms().get(form.equals("rod") ? "raw" : form);
        return id == null ? Optional.empty()
                : BuiltInRegistries.ITEM.getOptional(id).map(i -> i.components().get(DataComponents.FOOD));
    }

    /** How the knead scales a dough part, as {@link Cooking#apply} scales a loaf: its class, or the unskilled floor for dough nobody kneaded; 1 for anything else. */
    private static float kneaded(Fill p, Material m) {
        if (!m.traits().contains(Material.Trait.KNEADABLE))
            return 1f;
        float grade = p.state(KNEAD, -1f);
        // a drawing is dough as a baker would knead it (a good one), not the floor of dough nobody has touched yet
        if (grade < 0f && ModularBake.drawing())
            return new FoodKnead(FoodKnead.GOOD).scale();
        return grade < 0f ? FTuning.KNEAD_UNKNEADED_SCALE : new FoodKnead(Math.round(grade)).scale();
    }

    // --- the container -------------------------------------------------------------------------------

    /** The dish build on {@code stack}, or null for a stack that is no dish. */
    public static GearBuild buildOf(ItemStack stack) {
        GearBuild build = ModularStacks.build(stack);
        return build == null || GearData.known().dishes().get(build.type()) == null ? null : build;
    }

    /** The foods of a dish build, in the order they were laid; a fill's count is how many alike lie there. */
    public static List<Fill> foods(GearBuild build) {
        return build.sockets().getOrDefault(FOOD, List.of());
    }

    /** How much of a dish the food {@code f} is, in whole foods: its share of one, times how many lie there. */
    public static float amount(Fill f) {
        return f.state(SHARE, 1f) * Math.max(1, f.count());
    }

    /** Everything laid in a dish, seasonings and lid too: material to how much of it, in whole foods. */
    public static Map<ResourceLocation, Float> amounts(GearBuild build) {
        Map<ResourceLocation, Float> out = new HashMap<>();
        foods(build).forEach(f -> out.merge(f.material(), amount(f), Float::sum));
        return out;
    }

    /** Whether a meal is a broth, a soup or a stew: one ladled from a pot, a bowl with one in it, or another mod's. Never a sauce. */
    public static boolean soup(ItemStack stack) {
        HostDish host = stack.get(FDataComponents.HOST_DISH.get());
        if (host != null && host.soup())
            return true;
        Meal meal = stack.get(FDataComponents.MEAL.get());
        GearBuild build = buildOf(stack);
        if (build == null)
            return meal != null && SOUPS.contains(meal.dish());
        return foods(build).stream().anyMatch(f -> f.state().containsKey(SERVING) && !sauce(f) && SOUPS.contains(SERVINGS.get(Math.round(f.state(SERVING, 0f)))));
    }

    private static final List<String> SOUPS = List.of("broth", "stew");

    /** How many different foods a meal is made of: what lies in it, what was in the pot it was ladled from, and the dough it lies in; no seasonings. */
    public static int variety(ItemStack stack, GearData data, Map<ResourceLocation, Material> materials) {
        java.util.Set<ResourceLocation> kinds = new java.util.HashSet<>();
        GearBuild build = buildOf(stack);
        if (build == null) {
            Meal meal = stack.get(FDataComponents.MEAL.get());
            if (meal != null)
                meal.ingredients().keySet().forEach(name -> kinds.add(Feedback.id(name)));
        } else {
            for (Fill f : foods(build)) {
                if (!f.state().containsKey(SERVING))
                    kinds.add(f.material());
                f.state().keySet().stream().filter(k -> k.startsWith(ING)).forEach(k -> kinds.add(Feedback.id(k.substring(ING.length()))));
            }
            Fill container = build.fill(data.dishes().get(build.type()).primary());
            if (container != null && !shell(container, data))
                kinds.add(container.material());
        }
        kinds.removeIf(id -> !materials.containsKey(id) || pinch(materials.get(id)));
        return kinds.size();
    }

    /** One fill for each different thing to eat in a dish, the most of it first (in laying order when level): no pinches, and not the pastry closing a pie. */
    public static List<Fill> leading(GearBuild build, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.dishes().get(build.type());
        Fill container = type == null ? null : build.fill(type.primary());
        Fill lid = container == null ? null : lid(container, foods(build), materials);
        Map<ResourceLocation, Fill> first = new java.util.LinkedHashMap<>();
        Map<ResourceLocation, Float> amounts = new HashMap<>();
        List<Fill> coats = new ArrayList<>();
        for (Fill f : foods(build)) {
            Material m = materials.get(f.material());
            if (m == null || pinch(m) || f == lid)
                continue;
            if (coat(f, m)) {
                coats.add(f);
                continue;
            }
            first.putIfAbsent(f.material(), f);
            amounts.merge(f.material(), amount(f), Float::sum);
        }
        // Sauce over nothing is a bowl of sauce, and leads it.
        if (first.isEmpty())
            return coats;
        List<Fill> out = new ArrayList<>(first.values());
        out.sort(java.util.Comparator.comparingDouble(f -> -amounts.get(f.material())));
        return out;
    }

    /** Whether the container {@code f} is a shaped one (a bowl, a skewer): no food, and named by its part. */
    public static boolean shell(Fill f, GearData data) {
        GearPart part = data.parts().get(f.part());
        return part != null && part.stockFills().isEmpty();
    }

    /** The word a container goes by: its part when shaped ({@code ceramic_bowl}), else its material ({@code dough}). */
    public static String containerKind(Fill f, GearData data) {
        return shell(f, data) ? f.part().getPath() : f.material().getPath();
    }

    /** Whether the dish is baked after it is put together (a loaf, a pie): it leaves as raw as its rawest part. */
    public static boolean bakes(GearType type) {
        var c = type.carried();
        return c.has("bakes") && c.get("bakes").getAsBoolean();
    }

    /** A number of a part: its variant's own over the part's. */
    private static float param(GearPart part, String variant, String name, float fallback) {
        Float own = part.variant(variant).map(v -> v.params().get(name)).orElse(null);
        return own != null ? own : part.params().getOrDefault(name, fallback);
    }

    /** What the container {@code f} holds before it is overfull, in litres. */
    public static float litres(Fill f, GearData data) {
        GearPart part = data.parts().get(f.part());
        return part == null ? 0f : part.litres() * f.count() * param(part, f.variant(), "holds", 1f);
    }

    /** Whether a liquid stays in the container {@code f}. */
    public static boolean holdsLiquid(Fill f, GearData data) {
        GearPart part = data.parts().get(f.part());
        return part != null && param(part, f.variant(), "liquid", 0f) > 0f;
    }

    /**
     * What closes the dish: the last food laid, when it is the same stuff as the container it lies in, a pastry over a crust or a second slice
     * over a slice of bread with something between them. Null while it is open, and for a dish nothing laid can close.
     */
    public static Fill lid(Fill container, List<Fill> foods, Map<ResourceLocation, Material> materials) {
        if (foods.isEmpty())
            return null;
        Fill last = foods.get(foods.size() - 1);
        boolean closes = is(container, Material.Trait.PASTRY, materials) ? is(last, Material.Trait.PASTRY, materials)
                : is(container, Material.Trait.LOAF, materials) && foods.size() > 1 && last.count() == 1
                && is(last, Material.Trait.LOAF, materials) && Math.round(last.state(CUT, 0f)) == FoodCut.SLICED;
        return closes ? last : null;
    }

    /** Whether something laid last can close a dish in {@code container} ({@link #lid}): a pie's crust, a sandwich's slice. */
    public static boolean closable(Fill container, Map<ResourceLocation, Material> materials) {
        return is(container, Material.Trait.PASTRY, materials) || is(container, Material.Trait.LOAF, materials);
    }

    private static boolean is(Fill f, Material.Trait trait, Map<ResourceLocation, Material> materials) {
        Material m = materials.get(f.material());
        return m != null && m.traits().contains(trait);
    }

    /**
     * How well the container covers what is in it: 0 open, 1 covered, 2 sealed. Its shape says so (a crock has a lid, a rolled flatbread is
     * shut), except that a crust or a slice of bread is as open as the piece laid over it: none is an open pie, a lattice lets the steam out.
     */
    private static int seal(GearPart part, Fill container, List<Fill> foods, Map<ResourceLocation, Material> materials) {
        if (!closable(container, materials))
            return Math.round(param(part, container.variant(), "seal", 0f));
        Fill lid = lid(container, foods, materials);
        if (lid == null)
            return 0;
        String shape = lid.variant().isEmpty() && !part.variants().isEmpty() ? part.variants().get(0).name() : lid.variant();
        return Math.round(param(part, shape, "seal", 0f));
    }

    // --- what touches what ---------------------------------------------------------------------------

    /**
     * One step of exchange across {@code pairs}: {@code k} of the gap moves from the larger to the smaller, so the sum is conserved (water and
     * warmth share it). A part touching many shares its step, so the largest never overshoots. {@code pass} is how much of its water each part lets
     * through (a fat coat keeps it in), or null when all of it.
     */
    private static float[] exchange(float[] values, List<int[]> pairs, float k, float[] pass) {
        float[] out = values.clone();
        if (k <= 0f)
            return out;
        int[] degree = new int[values.length];
        for (int[] p : pairs) {
            degree[p[0]]++;
            degree[p[1]]++;
        }
        for (int[] p : pairs) {
            float share = Math.max(1, Math.max(degree[p[0]], degree[p[1]]) - 1);
            float t = k * (values[p[1]] - values[p[0]]) / (2f * share) * (pass == null ? 1f : pass[p[0]] * pass[p[1]]);
            out[p[0]] += t;
            out[p[1]] -= t;
        }
        return out;
    }

    /** Places that are no food's: a pinch touches nothing, a sauce coats the foods (its {@code under} is the last food laid before it, {@code -1} for none). */
    private static final int PINCH = -1, COAT = -2;

    /** One food unit of the dish: its fill, its material, and its place in the stack ({@link #PINCH} or {@link #COAT} for what lies between none). */
    private record Piece(Fill fill, Material material, int at, int under) {
    }

    /** What a sauce does to the dish: its share of a serving once what ran off is gone, and the foods it touches. */
    private record Coat(float share, int[] touched) {
    }

    private static boolean dough(Material m) {
        return m.traits().contains(Material.Trait.KNEADABLE) || m.traits().contains(Material.Trait.LOAF) || m.traits().contains(Material.Trait.PASTRY)
                || m.traits().contains(Material.Trait.WRAPPER);
    }

    /** The foods a sauce touches: all of them while it pours, only the one laid just before it once it is too thick to. */
    private static int[] touches(float hold, int under, int n) {
        if (hold <= VesselTuning.POT_DIP_HOLD) {
            int[] all = new int[n];
            for (int i = 0; i < n; i++)
                all[i] = i;
            return all;
        }
        return under >= 0 ? new int[] {under} : new int[0];
    }

    /**
     * The dish a build makes, or empty for a build of no dish type, with nothing to eat in it, with something no dish takes ({@link #edible}),
     * or with a liquid in a container that lets it run out.
     */
    public static Optional<Dish> of(GearBuild build, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.dishes().get(build.type());
        Fill container = type == null ? null : build.fill(type.primary());
        GearPart containerPart = container == null ? null : data.parts().get(container.part());
        if (containerPart == null)
            return Optional.empty();
        List<Fill> foods = foods(build);
        float litres = litres(container, data);
        int seal = seal(containerPart, container, foods, materials);
        // A shaped container (bowl, skewer) is no food; a dough one (a loaf, a flatbread) is both container and food.
        boolean shell = shell(container, data);
        boolean wet = holdsLiquid(container, data);
        List<Fill> units = new ArrayList<>();
        if (!shell)
            units.add(container);
        // Several alike are one fill with a count; in the dish each is its own piece.
        for (Fill f : foods)
            for (int i = 0; i < Math.max(1, f.count()); i++)
                units.add(f.withCount(1));
        List<Piece> pieces = new ArrayList<>();
        float[] water = new float[units.size()], heat = new float[units.size()];
        Material[] stuff = new Material[units.size()];
        int n = 0;
        for (Fill f : units) {
            Material m = materials.get(f.material());
            if (m == null || !edible(m) || runs(f, m) && !wet)
                return Optional.empty();
            if (pinch(m)) {
                pieces.add(new Piece(f, m, PINCH, -1));
                continue;
            }
            // A sauce is no link in the laying chain: the foods either side of it still touch each other.
            if (coat(f, m)) {
                pieces.add(new Piece(f, m, COAT, n - 1));
                continue;
            }
            stuff[n] = m;
            if (m.traits().contains(Material.Trait.BROTH)) {
                water[n] = ModularTuning.SERVING_MOISTURE;
                heat[n] = f.state(ENV, ThermalTuning.AMBIENT_TU.value());
            } else {
                FoodState own = stateOf(f, m.get(MaterialFacets.FOOD).get());
                water[n] = own.moisture();
                heat[n] = own.tempTu();
            }
            pieces.add(new Piece(f, m, n++, -1));
        }
        // Warmth walks the touching pairs, the sum kept, so the dish leaves at the mean of its parts.
        float warmth = 0f;
        for (int i = 0; i < n; i++)
            warmth += heat[i];
        // Sauce alone is as warm as it is itself.
        if (n == 0)
            for (Piece piece : pieces)
                if (piece.at() == COAT)
                    warmth = Math.max(warmth, piece.fill().state(ENV, ThermalTuning.AMBIENT_TU.value()));
        warmth /= Math.max(1, n);
        // What each sauce does: it wets the foods it touches (a dry one is rescued, dough goes soggy), and fat on a coated food keeps its water in.
        float[] pass = new float[n], coatWater = new float[units.size()];
        java.util.Arrays.fill(pass, 1f);
        boolean[] lifted = new boolean[units.size()], soggy = new boolean[units.size()];
        Map<Piece, Coat> coats = new java.util.IdentityHashMap<>();
        List<int[]> wets = new ArrayList<>();
        for (Piece piece : pieces) {
            if (piece.at() != COAT)
                continue;
            Fill p = piece.fill();
            // Only the fat that is held shields; loose fat floats off the food.
            float fat = Math.max(0f, p.state("fat", 0f) - p.state(SAUCE_LOOSE, 0f)), share = p.state(SHARE, 1f);
            int[] touched = touches(p.state(SAUCE_HOLD, 0f), piece.under(), n);
            float wetness = share / ModularTuning.SAUCE_COAT * p.state(SAUCE_WATER, 0f) * (1f - fat) / Math.max(1, touched.length);
            for (int t : touched) {
                lifted[t] |= water[t] < ModularTuning.DISH_DRY_MOISTURE && wetness >= ModularTuning.SAUCE_RESCUE_WET;
                soggy[t] |= stuff[t] != null && dough(stuff[t]) && wetness >= ModularTuning.SAUCE_SOGGY_WET;
                pass[t] = Math.min(pass[t], 1f - fat);
                wets.add(new int[] {t, n + coats.size()});
            }
            coatWater[coats.size()] = p.state(SAUCE_WATER, 0f);
            coats.put(piece, new Coat(share, touched));
        }
        // Each food touches the next one laid; a dough shut over its filling touches the last one too.
        List<int[]> pairs = new ArrayList<>();
        for (int i = 0; i + 1 < n; i++)
            pairs.add(new int[] {i, i + 1});
        if (!shell && seal > 0 && n > 2)
            pairs.add(new int[] {0, n - 1});
        float k = ModularTuning.MIGRATION * DishFigures.sealScale(seal);
        float[] migrated = exchange(water, pairs, k, pass);
        boolean[] soaked = new boolean[units.size()];
        if (k > 0f)
            for (int[] p : pairs) {
                int lo = water[p[0]] < water[p[1]] ? p[0] : p[1], hi = p[0] + p[1] - lo;
                if (water[lo] < ModularTuning.DISH_DRY_MOISTURE && water[hi] > ModularTuning.DISH_SOGGY_MOISTURE && pass[lo] * pass[hi] > ModularTuning.SAUCE_SOAK_PASS)
                    soaked[lo] = true;
            }
        // A sauce trades water with each food it touches by the same step, so what it gives is what the food takes.
        if (!coats.isEmpty()) {
            float[] both = java.util.Arrays.copyOf(migrated, n + coats.size());
            System.arraycopy(coatWater, 0, both, n, coats.size());
            migrated = exchange(both, wets, ModularTuning.MIGRATION, null);
        }

        float fill = 0, wetMoisture = -1, wetHunger = 0, wetSaturation = 0;
        float hunger = 0, saturation = 0, pathogen = 0, toxinMass = 0, charred = 0, fatMass = 0, fibreMass = 0, volume = 0;
        int foodParts = 0;
        float cutSum = 0, moistureSum = 0, smokeSum = 0, saltSum = 0, salineMb = 0, rot = 0, rawest = 1f;
        Map<String, Float> compoundMass = new HashMap<>();
        for (Piece piece : pieces) {
            Fill p = piece.fill();
            Material m = piece.material();
            // A sauce is a serving by its share: what runs off is gone, and it feeds and flavours as much of a serving as is left.
            if (piece.at() == COAT) {
                float part = coats.get(piece).share(), v = FTuning.DISH_PART_MB * part, sauceWater = p.state(SAUCE_WATER, 0f);
                boolean ladled = !ModularBake.drawing() || p.state().containsKey(HUNGER);
                float servedHunger = (ladled ? p.state(HUNGER, 0f) : ModularTuning.SERVING_REF_HUNGER) * part;
                float servedSaturation = (ladled ? p.state(SATURATION, 0f) : ModularTuning.SERVING_REF_SATURATION) * part;
                hunger += servedHunger;
                saturation += servedSaturation;
                if (sauceWater > wetMoisture) {
                    wetMoisture = sauceWater;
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
                moistureSum += sauceWater * v;
                smokeSum += p.state(SMOKE, 0f) * v;
                saltSum += p.state(SALT, 0f) * v;
                volume += v;
                continue;
            }
            // A pot serving is a food already baked: its nutrition counts once, and the pot's water is in it.
            if (m.traits().contains(Material.Trait.BROTH)) {
                float v = FTuning.DISH_PART_MB;
                // a drawing has no ladle to fill: its serving is read as a bowl of stew
                boolean ladled = !ModularBake.drawing() || p.state().containsKey(HUNGER);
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
            if (m.traits().contains(Material.Trait.SALINE)) {
                saltSum += FTuning.DISH_PART_MB;
                salineMb += FTuning.DISH_PART_MB;
                continue;
            }
            Material.Food food = m.get(MaterialFacets.FOOD).get();
            FoodState s = stateOf(p, food);
            float share = p.state(SHARE, 1f), v = FTuning.DISH_PART_MB * share;
            if (piece.at() < 0) {
                // A pinch of a dry seasoning gives its compounds and nothing to eat.
                food.actives().forEach((name, strength) -> compoundMass.merge(name, strength * v, Float::sum));
                volume += v;
                continue;
            }
            rawest = Math.min(rawest, s.cook());
            // A food soaked by a wet one is revived and goes soft; a sauce revives a dry food without the soft, and soaks dough soft.
            boolean soak = soaked[piece.at()], revived = soak || lifted[piece.at()], soft = soak || soggy[piece.at()];
            // The water that has crept in decides whether it still counts as dried out; the dish keeps its own blend.
            FoodState wetted = new FoodState(s.cook(), migrated[piece.at()], s.pathogen(), s.toxin(), s.charred(), s.rot(), 0L, s.tempTu(), s.smoke(), s.salt());
            int cutLevel = Math.round(p.state(CUT, 0f));
            cutSum += cutLevel;
            foodParts++;
            boolean ragged = cutLevel > 0 && Math.round(p.state(EVENNESS, 0f)) == FoodCut.RAGGED;
            // The same raw-to-done interpolation the pot makes, then the ladder's scale and what rot has taken.
            // A raw form that is no food (an egg, a pumpkin) feeds nothing until it is cooked: interpolate from zero.
            FoodProperties none = new FoodProperties(0, 0f, false, 1.6f, Optional.empty(), List.of());
            FoodProperties held = eaten(m, p.form()).orElse(none);
            FoodProperties done = p.form().equals("cooked") ? held : eaten(m, "cooked").orElse(held);
            float scale = share * switch (Cooking.doneness(new Cooking.Entry(food, FTuning.FOOD_CHAR_TU, Optional.empty()), wetted)) {
                case DRIED -> revived ? 1f : FTuning.FOOD_DRIED_SCALE;
                case CHARRED -> FTuning.FOOD_CHARRED_SCALE;
                default -> 1f;
            } * (soft ? ModularTuning.SOAK_SCALE : 1f) * kneaded(p, m);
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
            // Rot is the worst part's, and takes its share off the whole dish when it is read; the rest blend by volume.
            rot = Math.max(rot, s.rot());
            moistureSum += s.moisture() * v;
            smokeSum += s.smoke() * v;
            saltSum += s.salt() * v;
            toxinMass += s.toxin() * v;
            fatMass += food.fat() * v;
            // Small pieces give up what is in them sooner: less fibre holding it back.
            fibreMass += food.fibre() * Math.max(0f, 1f - ModularTuning.CUT_FIBRE_LOSS_PER_LEVEL * cutLevel) * v;
            food.actives().forEach((name, strength) -> compoundMass.merge(name, strength * v, Float::sum));
            volume += v;
            if (p != container)
                fill += v;
        }
        // Salt or sugar alone in a bowl is no meal; sauce alone is one only where it cannot run off.
        if (volume <= 0 || n == 0 && (coats.isEmpty() || !wet))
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
     * What time has done to a dish since it was baked, put back on its foods, so it can be baked again with one more or one fewer: the rot and
     * the load it has gained are added to each food, the water it has lost is taken from each, and a pie half through the oven has half-baked
     * foods. {@code now} is the dish's own settled state.
     */
    public static List<Fill> aged(GearBuild build, FoodState now, GearData data, Map<ResourceLocation, Material> materials) {
        List<Fill> foods = foods(build);
        Dish baked = of(build, data, materials).orElse(null);
        if (baked == null || now == null)
            return foods;
        FoodState was = baked.state();
        float dry = Math.min(1f, now.moisture() / Math.max(0.01f, was.moisture()));
        List<Fill> out = new ArrayList<>();
        for (Fill f : foods)
            out.add(aged(f, was, now, dry, materials));
        return out;
    }

    /** As {@link #aged(GearBuild, FoodState, GearData, Map)} for the dough a dish is laid in; a shaped container does not age. */
    public static Fill agedContainer(GearBuild build, Fill container, FoodState now, GearData data, Map<ResourceLocation, Material> materials) {
        Dish baked = of(build, data, materials).orElse(null);
        return baked == null || now == null || shell(container, data) ? container
                : aged(container, baked.state(), now, Math.min(1f, now.moisture() / Math.max(0.01f, baked.state().moisture())), materials);
    }

    private static Fill aged(Fill f, FoodState was, FoodState now, float dry, Map<ResourceLocation, Material> materials) {
        Material m = materials.get(f.material());
        if (m == null || pinch(m))
            return f;
        Map<String, Float> state = new HashMap<>(f.state());
        float load = Math.max(0f, now.pathogen() - was.pathogen()), poison = Math.max(0f, now.toxin() - was.toxin());
        if (m.traits().contains(Material.Trait.BROTH)) {
            state.put(PATHOGEN, f.state(PATHOGEN, 0f) + load);
            state.put(TOXIN, f.state(TOXIN, 0f) + poison);
            state.put(ENV, now.tempTu());
            return f.withState(state);
        }
        FoodState s = stateOf(f, m.get(MaterialFacets.FOOD).get());
        state.putAll(stateOf(new FoodState(Math.min(1f, s.cook() + Math.max(0f, now.cook() - was.cook())), s.moisture() * dry,
                Math.min(1f, s.pathogen() + load), Math.min(1f, s.toxin() + poison), Math.min(1f, s.charred() + Math.max(0f, now.charred() - was.charred())),
                Math.min(1f, s.rot() + Math.max(0f, now.rot() - was.rot())), 0L, now.tempTu(), Math.max(0f, s.smoke() + now.smoke() - was.smoke()), s.salt())));
        return f.withState(state);
    }

    /**
     * A dish was carried (picked up or dropped): if it is overfull it loses a share of the wettest part, until it is down to what
     * its container holds. Server side; the baked hunger and saturation fall, the toxin and pathogen load do not (the water went,
     * the load stayed). A covered container spills less, a sealed one not at all.
     */
    public static void carry(ItemStack stack) {
        DishFigures f = stack.get(FDataComponents.DISH_FIGURES.get());
        if (f == null || !f.spilling())
            return;
        float lost = Math.min(f.room(), f.spilled() + ModularTuning.SPILL_SHARE * f.room() * DishFigures.sealScale(f.seal()));
        if (lost <= f.spilled())
            return;
        stack.set(FDataComponents.DISH_FIGURES.get(),
                new DishFigures(f.hunger(), f.saturation(), f.eatSeconds(), f.moisture(), lost, f.overflow(), f.seal()));
        ModularStacks.rebake(stack);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * What a food is called: rules over what it is made of and what was done to it ({@code data/<ns>/food_name/*.json}). The rule that asks for the
 * most wins, whatever its file is called. Nothing in play depends on a name; hunger, hazards and buffs come from the state.
 *
 * <p>A food is known by its words ({@link #words}): its traits, its material, its kind, how it is cut and how it was cooked. A dish rule asks for
 * foods anywhere in the dish, by their words, and may ask for the container, its shape, whether anything was poured in, and the cuisine most of
 * the foods share. {@link #stamp} writes {@code ITEM_NAME} and {@code CUSTOM_MODEL_DATA}, and removes them again when nothing matches.
 */
public final class FoodNames extends SimpleJsonResourceReloadListener {

    /**
     * One name.
     *
     * @param name  lang key tail ({@code food.feedback.name.<name>}).
     * @param is    facts that must be one of the alternatives. A single food's: {@code doneness}, {@code method}, {@code salted}, {@code smoked}. A
     *              dish's: {@code type} (every dish rule has it), {@code container}, {@code shape}, {@code wet} (dry, broth, stew, scorched),
     *              {@code cuisine} (absent on a tie), {@code most} ({@link #most}), {@code lead} (the material there is most of). A sauce's:
     *              {@code type} (sauce), {@code cook} (raw, cooked), {@code body} (runny, clings, thick), {@code emulsion}, {@code smoked},
     *              {@code salted}, {@code most} and {@code lead}.
     * @param food  words the single food has.
     * @param has   a dish's foods, each entry the words of one, no food counted twice.
     * @param lacks words the single food has not, or that none of the dish's other foods has.
     * @param args  which of {@code has} fill the name, by place.
     * @param model a sprite of its own, 0 for none.
     * @param proper a proper name (philosophy 21): these foods and no other, and it beats every rule that is not one.
     */
    private record Rule(String name, Map<String, Set<String>> is, Want food, List<Want> has, List<Want> lacks, List<Integer> args, int model, boolean proper) {
        private static final Codec<Set<String>> ANY = Codec.STRING.xmap(s -> Set.of(s.split("\\|")), s -> String.join("|", s));
        private static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(Rule::name),
                Codec.unboundedMap(Codec.STRING, ANY).optionalFieldOf("is", Map.of()).forGetter(Rule::is),
                Want.CODEC.optionalFieldOf("food", Want.NONE).forGetter(Rule::food),
                Want.CODEC.listOf().optionalFieldOf("has", List.of()).forGetter(Rule::has),
                Want.CODEC.listOf().optionalFieldOf("lacks", List.of()).forGetter(Rule::lacks),
                Codec.INT.listOf().optionalFieldOf("args", List.of()).forGetter(Rule::args),
                Codec.INT.optionalFieldOf("model", 0).forGetter(Rule::model),
                Codec.BOOL.optionalFieldOf("proper", false).forGetter(Rule::proper)).apply(i, Rule::new));

        boolean dish() {
            return is.containsKey("type");
        }

        /** How much the rule asks for: one for each fact, word and food. */
        int weight() {
            return is.size() + food.words.size() + has.size() + has.stream().mapToInt(w -> w.words.size()).sum();
        }

        /** How many alternatives it leaves open in all: the fewer, the closer it says what it means. */
        int loose() {
            return is.values().stream().mapToInt(Set::size).sum() + java.util.stream.Stream.concat(has.stream(), java.util.stream.Stream.of(food))
                    .flatMap(w -> w.words.stream()).mapToInt(Set::size).sum();
        }

        boolean facts(Map<String, String> facts) {
            for (Map.Entry<String, Set<String>> e : is.entrySet())
                if (!e.getValue().contains(facts.getOrDefault(e.getKey(), "")))
                    return false;
            return true;
        }
    }

    /** Words one food must have, written with spaces between them; each may list alternatives with {@code |}. */
    private record Want(List<Set<String>> words) {
        static final Want NONE = new Want(List.of());
        static final Codec<Want> CODEC = Codec.STRING.xmap(
                s -> new Want(Arrays.stream(s.split(" ")).filter(w -> !w.isEmpty()).map(w -> Set.of(w.split("\\|"))).toList()),
                w -> String.join(" ", w.words.stream().map(a -> String.join("|", a)).toList()));

        boolean fits(Set<String> has) {
            for (Set<String> any : words)
                if (any.stream().noneMatch(has::contains))
                    return false;
            return true;
        }
    }

    /** A food of a dish as the rules see it; those alike in material, cut and cooking are one, with an amount in whole foods. */
    private record Food(ResourceLocation material, Set<String> words, float amount, boolean pinch) {
    }

    /** A rule that held and the foods that met it, in the order it asks for them. */
    private record Match(Rule rule, List<Food> foods) {
    }

    /** Least share of a pot an ingredient needs to count as a food of the dish its serving is in. */
    private static final float ING_SHARE = 0.15f;

    /** Least share of a sauce a seasoning (garlic, chile, sugar) needs to count in its name: a little of one flavours all of it. */
    private static final float SEASONING_SHARE = 0.04f;

    /** Salt and smoke a sauce needs to answer to {@code salted} and {@code smoked}. */
    private static final float SAUCE_SALTED = 0.1f, SAUCE_SMOKED = 0.25f;

    private static final List<Material.Trait> CUISINES = List.of(Material.Trait.ITALIAN, Material.Trait.EAST_ASIAN, Material.Trait.MEXICAN, Material.Trait.EASTERN_EUROPEAN);

    private static final FoodNames INSTANCE = new FoodNames();

    /** The one that asks for the most first, so the first that holds is the name; between equals the one that also rules something out, then the one that leaves less open. */
    private List<Rule> dishes = List.of(), singles = List.of();

    private FoodNames() {
        super(new com.google.gson.GsonBuilder().create(), "food_name");
    }

    public static FoodNames get() {
        return INSTANCE;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> json, ResourceManager resources, ProfilerFiller profiler) {
        Map<ResourceLocation, Rule> loaded = new TreeMap<>();
        json.forEach((id, element) -> Rule.CODEC.parse(JsonOps.INSTANCE, element)
                .resultOrPartial(error -> Feedback.LOGGER.error("Bad food name {}: {}", id, error))
                .filter(r -> {
                    boolean ok = r.args.stream().allMatch(a -> a >= 0 && a < r.has.size());
                    if (!ok)
                        Feedback.LOGGER.error("Bad food name {}: args names a food that 'has' does not list", id);
                    return ok;
                }).ifPresent(r -> loaded.put(id, r)));
        // The sort is stable: rules alike in all of these keep their file order.
        List<Rule> sorted = loaded.values().stream().sorted(Comparator.comparing((Rule r) -> !r.proper).thenComparingInt(r -> -r.weight()).thenComparingInt(r -> -r.lacks.size())
                .thenComparingInt(Rule::loose)).toList();
        dishes = sorted.stream().filter(Rule::dish).toList();
        singles = sorted.stream().filter(r -> !r.dish()).toList();
        Feedback.LOGGER.info("Loaded {} food names", sorted.size());
    }

    // --- naming a stack ------------------------------------------------------------------------------

    /** Name and sprite this stack from its facts, or restore the vanilla ones when no rule holds. Server side. */
    public static void stamp(ItemStack stack, Cooking.Entry entry, FoodState state) {
        FoodCut cut = FoodCut.of(stack);
        HostDish host = stack.get(FDataComponents.HOST_DISH.get());
        GearBuild laid = host == null ? null : DishBake.buildOf(stack);
        // Another mod's dish goes by its own name until something is added to it or taken off.
        boolean hosted = laid != null && host.host().isPresent() && host.intact(DishBake.amounts(laid));
        Optional<Named> named = hosted ? Optional.of(new Named(null, new ItemStack(host.host().get()).getHoverName(), false, -1, null))
                : stack.has(FDataComponents.DISH_FIGURES.get()) ? dish(stack)
                : single(stack, entry, state).map(r -> new Named(r, Component.translatable("food.feedback.name." + r.name), cut != null && cut.ragged(), -1,
                        cut != null && cut.grade() == FoodCut.EVEN ? "hand_cut" : null));
        if (named.isPresent()) {
            stack.set(DataComponents.ITEM_NAME, prefixed(named.get(), state));
        } else
            stack.remove(DataComponents.ITEM_NAME);
        // A default name (a dish in a sauce) is no dish of the codex.
        Rule rule = named.map(Named::rule).orElse(null);
        if (rule != null)
            stack.set(FDataComponents.FOOD_DISH.get(), rule.name);
        else
            stack.remove(FDataComponents.FOOD_DISH.get());
        if (rule != null && rule.model > 0)
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(rule.model));
        else
            stack.remove(DataComponents.CUSTOM_MODEL_DATA);
    }

    /** The name with the one word its state earns: spoiled, stale, burnt, unbaked (a dish not yet baked), chunky the dough's knead (glossy, crumbly, tough) or an even cut (hand-cut), in that order of say. */
    private static Component prefixed(Named named, FoodState state) {
        int spoilage = Cooking.spoilage(state);
        String word = spoilage == 2 ? "spoiled" : spoilage == 1 ? "stale" : state.charred() >= 1f ? "burnt"
                : (named.rule == null || named.rule.dish()) && state.cook() < 1f ? "unbaked" : named.ragged ? "chunky"
                : named.knead == FoodKnead.GLOSSY ? "glossy" : named.knead == FoodKnead.CRUMBLY ? "crumbly" : named.knead == FoodKnead.TOUGH ? "tough" : named.grade;
        return word == null ? named.name : Component.translatable("food.feedback.prefix." + word, named.name);
    }

    /** A rule that held (null for a default name no rule gives), with the name it gives (its lang key filled from the dish's foods); {@code knead} is the container dough's grade, -1 for none; {@code grade} the word a clean hand-work class earns (hand_cut) or null. */
    private record Named(Rule rule, Component name, boolean ragged, int knead, String grade) {
    }

    private static Optional<Rule> single(ItemStack stack, Cooking.Entry entry, FoodState state) {
        // Salt and smoke past half a coat are facts a rule may test (biltong, cured meat, pickles).
        Map<String, String> facts = new HashMap<>(Map.of("doneness", Cooking.doneness(entry, state).name().toLowerCase(java.util.Locale.ROOT)));
        String method = stack.get(FDataComponents.FOOD_METHOD.get());
        if (method != null)
            facts.put("method", method);
        if (state.salt() >= 0.5f)
            facts.put("salted", "yes");
        if (state.smoke() >= 0.5f)
            facts.put("smoked", "yes");
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, entry.material());
        return single(facts, words(id, MaterialTable.get().materials().get(id), FoodCut.levelOf(stack)));
    }

    private static Optional<Rule> single(Map<String, String> facts, Set<String> words) {
        for (Rule r : INSTANCE.singles)
            if (r.facts(facts) && r.food.fits(words) && r.lacks.stream().noneMatch(w -> w.fits(words)))
                return Optional.of(r);
        return Optional.empty();
    }

    /** What a food answers to: its traits, its material, {@code kind:<kind>}, {@code meat} or {@code fish}, and {@code cut} with {@code sliced} or {@code minced}. */
    private static Set<String> words(ResourceLocation id, Material m, int cut) {
        Set<String> out = new HashSet<>();
        if (m == null)
            return out;
        m.traits().forEach(t -> out.add(t.getSerializedName()));
        out.add(id.getPath());
        m.kind().ifPresent(k -> out.add("kind:" + k.getSerializedName()));
        // An egg is animal protein too, and no meat.
        if (m.kind().orElse(null) == Material.Kind.ANIMAL && m.traits().contains(Material.Trait.PROTEIN) && !m.traits().contains(Material.Trait.ENRICHING))
            out.add("meat");
        if (m.kind().orElse(null) == Material.Kind.SEAFOOD)
            out.add("fish");
        if (cut > 0) {
            out.add("cut");
            out.add(cut >= FoodCut.MINCED ? "minced" : "sliced");
        }
        return out;
    }

    /** The rule this dish answers to, if any, with its name. */
    private static Optional<Named> dish(ItemStack stack) {
        GearBuild design = DishBake.buildOf(stack);
        GearData data = GearData.known();
        GearType type = design == null ? null : data.dishes().get(design.type());
        GearBuild.Fill container = type == null ? null : design.fill(type.primary());
        if (container == null)
            return Optional.empty();
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        List<GearBuild.Fill> laid = DishBake.foods(design);
        GearBuild.Fill lid = DishBake.lid(container, laid, materials);
        Map<String, Food> foods = new LinkedHashMap<>();
        String wet = "dry";
        boolean cut = false, ragged = false;
        GearBuild.Fill sauce = null;
        for (GearBuild.Fill f : laid) {
            Material m = materials.get(f.material());
            if (m == null || f == lid)
                continue;
            int level = Math.round(f.state(DishBake.CUT, 0f));
            cut |= level > 0;
            ragged |= level > 0 && Math.round(f.state(DishBake.EVENNESS, 0f)) == FoodCut.RAGGED;
            // A sauce is on the foods, not in the pot: it makes no wet dish and no foods of its own here.
            if (DishBake.coat(f, m)) {
                if (sauce == null || DishBake.amount(f) > DishBake.amount(sauce))
                    sauce = f;
                continue;
            }
            if (DishBake.liquid(m)) {
                wet = DishBake.SERVINGS.get(Math.round(f.state(DishBake.SERVING, 0f)));
                // What was in the pot is in the dish: the big shares are foods of their own.
                f.state().forEach((key, share) -> {
                    if (key.startsWith(DishBake.ING) && share >= ING_SHARE) {
                        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, key.substring(DishBake.ING.length()));
                        add(foods, new Food(id, words(id, materials.get(id), 0), share * DishBake.amount(f), false));
                    }
                });
                continue;
            }
            Set<String> words = words(f.material(), m, level);
            words.add(f.form());
            f.state().keySet().stream().filter(k -> k.startsWith(DishBake.METHOD)).forEach(k -> words.add(k.substring(DishBake.METHOD.length())));
            add(foods, new Food(f.material(), words, DishBake.amount(f), DishBake.pinch(m)));
        }
        Map<String, String> facts = new HashMap<>(Map.of("type", design.type().getPath(), "container", DishBake.containerKind(container, data), "wet", wet,
                "shape", DishBake.closable(container, materials) ? lid == null ? "open" : lid.variant().isEmpty() ? "closed" : lid.variant() : container.variant()));
        List<Food> all = new ArrayList<>(foods.values());
        // A bowl of nothing but sauce is that sauce.
        if (sauce != null && all.isEmpty() && lid == null) {
            ItemStack serving = DishBake.servingOf(sauce);
            Match named = sauce(serving.get(FDataComponents.MEAL.get())).orElse(null);
            return Optional.of(new Named(named == null ? null : named.rule, Component.translatable("item.feedback.soup_name", serving.getHoverName()), false, -1, null));
        }
        Match hit = match(facts, all, materials).orElse(null);
        int knead = Math.round(container.state(DishBake.KNEAD, -1f));
        String grade = cut && !ragged ? "hand_cut" : null;
        if (hit != null)
            return Optional.of(new Named(hit.rule, name(hit), ragged, knead, grade));
        // No rule: a dish under a sauce reads as its foods in it. The match sorted them, the most first and the pinches last.
        List<Component> lead = all.stream().filter(f -> !f.pinch).map(f -> f.material).distinct().limit(3).<Component>map(Material::name).toList();
        if (sauce == null || lead.isEmpty() || !wet.equals("dry"))
            return Optional.empty();
        Component of = lead.size() == 1 ? lead.get(0) : Component.translatable("item.feedback.dish_name." + (lead.size() == 2 ? "pair" : "three"), lead.toArray());
        return Optional.of(new Named(null, Component.translatable("item.feedback.dish_name.in_sauce", of, DishBake.servingOf(sauce).getHoverName()), ragged, knead, grade));
    }

    private static Component name(Match hit) {
        return Component.translatable("food.feedback.name." + hit.rule.name, hit.rule.args.stream().map(a -> Material.name(hit.foods.get(a).material)).toArray());
    }

    /** Writes a sauce serving's own name on it; a serving that is no sauce, or one fat and nothing else, is left as it is. Server side: a client knows no rules. */
    public static void sauce(ItemStack serving) {
        sauce(serving.get(FDataComponents.MEAL.get())).ifPresent(hit -> serving.set(DataComponents.ITEM_NAME, name(hit)));
    }

    /** The rule a sauce answers to: what is in it by share, and its figures. A seasoning counts from a small share, and salt and pepper never do. */
    private static Optional<Match> sauce(io.github.soundgoodizerfan.feedback.item.Meal meal) {
        if (meal == null || meal.sauce().isEmpty())
            return Optional.empty();
        var s = meal.sauce().get();
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        List<Food> foods = new ArrayList<>();
        meal.ingredients().forEach((path, share) -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, path);
            Material m = materials.get(id);
            boolean flavour = m != null && m.traits().contains(Material.Trait.SEASONING);
            if (m != null && share >= (flavour ? SEASONING_SHARE : ING_SHARE) && !(DishBake.pinch(m) && !m.traits().contains(Material.Trait.ENRICHING)))
                foods.add(new Food(id, words(id, m, 0), share, false));
        });
        Map<String, String> facts = new HashMap<>(Map.of("type", "sauce", "cook", s.cook() >= 0.5f ? "cooked" : "raw",
                "body", s.hold() > VesselTuning.POT_DIP_HOLD ? "thick" : s.hold() >= VesselTuning.POT_SAUCE_HOLD ? "clings" : "runny"));
        if (s.bound() > 0.5f)
            facts.put("emulsion", "yes");
        if (s.smoke() >= SAUCE_SMOKED)
            facts.put("smoked", "yes");
        if (s.salt() >= SAUCE_SALTED)
            facts.put("salted", "yes");
        return match(facts, foods, materials);
    }

    private static void add(Map<String, Food> foods, Food food) {
        foods.merge(food.material + " " + new java.util.TreeSet<>(food.words), food, (a, b) -> new Food(a.material, a.words, a.amount + b.amount, a.pinch));
    }

    /** The dish rule that holds of these foods. The most of a food is asked first, a pinch last, so a name says what the dish is mostly made of. */
    private static Optional<Match> match(Map<String, String> facts, List<Food> foods, Map<ResourceLocation, Material> materials) {
        foods.sort(Comparator.comparing(Food::pinch).thenComparingDouble(f -> -f.amount));
        String cuisine = cuisine(foods, materials);
        Map<String, String> all = new HashMap<>(facts);
        if (cuisine != null)
            all.put("cuisine", cuisine);
        all.put("most", most(foods));
        if (!foods.isEmpty())
            all.put("lead", foods.get(0).material.getPath());
        for (Rule r : INSTANCE.dishes) {
            if (!r.facts(all))
                continue;
            List<Food> used = new ArrayList<>();
            if (fill(r, foods, used))
                return Optional.of(new Match(r, used));
        }
        return Optional.empty();
    }

    /** Finds a different food for each one {@code r} still asks for, trying another where a choice leaves none for the next, and nothing it rules out left over. */
    private static boolean fill(Rule r, List<Food> foods, List<Food> used) {
        if (used.size() == r.has.size())
            return (!r.proper || used.size() == foods.size()) && foods.stream().noneMatch(f -> !used.contains(f) && r.lacks.stream().anyMatch(w -> w.fits(f.words)));
        for (Food f : foods) {
            if (used.contains(f) || !r.has.get(used.size()).fits(f.words))
                continue;
            used.add(f);
            if (fill(r, foods, used))
                return true;
            used.remove(used.size() - 1);
        }
        return false;
    }

    /** What more than half of the dish is, pinches aside: {@code grain} (with bread and noodles), {@code vegetal} (fruit and mushrooms too), else {@code other}. */
    private static String most(List<Food> foods) {
        float grain = 0f, vegetal = 0f, all = 0f;
        for (Food f : foods) {
            if (f.pinch)
                continue;
            all += f.amount;
            // A soybean is a grain and a plant, and is eaten for its protein.
            if (f.words.contains("protein"))
                continue;
            if (f.words.contains("kind:grain") || f.words.contains("kind:dough"))
                grain += f.amount;
            else if (f.words.contains("vegetal"))
                vegetal += f.amount;
        }
        return grain * 2 > all ? "grain" : vegetal * 2 > all ? "vegetal" : "other";
    }

    /** The cuisine most of the foods share, one vote for each material; null when none leads. */
    private static String cuisine(List<Food> foods, Map<ResourceLocation, Material> materials) {
        Map<Material.Trait, Integer> votes = new EnumMap<>(Material.Trait.class);
        foods.stream().map(Food::material).distinct().map(materials::get).filter(java.util.Objects::nonNull)
                .forEach(m -> m.traits().stream().filter(CUISINES::contains).forEach(t -> votes.merge(t, 1, Integer::sum)));
        int best = votes.values().stream().max(Integer::compare).orElse(0);
        List<Material.Trait> top = votes.entrySet().stream().filter(e -> e.getValue() == best).map(Map.Entry::getKey).toList();
        return top.size() == 1 ? top.get(0).getSerializedName() : null;
    }

    // --- the audit -----------------------------------------------------------------------------------

    /** Dishes the audit builds for one rule before it gives up on it. */
    private static final int AUDIT_TRIES = 50_000;

    /**
     * Names nothing can earn: for each rule, foods and containers that exist are put together to meet it, and the rule is listed when another
     * always takes the name. A check for whoever writes the rules, run at load in a development build only.
     */
    public static List<String> unreachable(GearData data, Map<ResourceLocation, Material> materials) {
        // A pot takes what a dish does not (a raw mushroom), so what a name can be made of differs with it.
        List<Food> foods = new ArrayList<>(), potted = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.get(MaterialFacets.FOOD).isEmpty() || DishBake.liquid(m))
                return;
            potted.add(new Food(id, words(id, m, 0), 1f, false));
            if (!DishBake.edible(m))
                return;
            for (int cut = 0; cut <= FoodCut.MINCED; cut++)
                for (String form : List.of("raw", "cooked", "rod"))
                    if (m.item(id, form).isPresent()) {
                        Set<String> words = words(id, m, cut);
                        words.add(form);
                        foods.add(new Food(id, words, 1f, DishBake.pinch(m)));
                    }
        });
        List<String> out = new ArrayList<>();
        for (Rule r : INSTANCE.singles) {
            Map<String, String> facts = new HashMap<>();
            r.is.forEach((k, v) -> facts.put(k, v.iterator().next()));
            if (foods.stream().noneMatch(f -> single(facts, f.words).orElse(null) == r))
                out.add(r.name + " (one food)");
        }
        List<Map<String, String>> containers = containers(data, materials);
        for (Rule r : INSTANCE.dishes) {
            boolean met = false;
            // A sauce lies in no container: its facts are its own, and it is made of what a pot or a beaten bowl takes.
            if (r.is.get("type").contains("sauce")) {
                Map<String, String> facts = new HashMap<>();
                r.is.forEach((k, v) -> facts.put(k, v.iterator().next()));
                facts.putIfAbsent("cook", "cooked");
                facts.putIfAbsent("body", "clings");
                if (!earned(r, facts, potted, new ArrayList<>(), materials, new int[] {AUDIT_TRIES}))
                    out.add(r.name + " (" + r.is + ")");
                continue;
            }
            for (Map<String, String> c : containers) {
                Map<String, String> facts = new HashMap<>(c);
                facts.put("wet", r.is.getOrDefault("wet", Set.of("dry")).iterator().next());
                // The cuisine and what the dish is mostly come from the foods, never from here.
                boolean fits = r.is.entrySet().stream().allMatch(e -> e.getKey().equals("cuisine") || e.getKey().equals("most") ||e.getValue().contains(facts.getOrDefault(e.getKey(), "")));
                if (fits && (met = earned(r, facts, facts.get("wet").equals("dry") ? foods : potted, new ArrayList<>(), materials, new int[] {AUDIT_TRIES})))
                    break;
            }
            if (!met)
                out.add(r.name + " (" + r.is + ")");
        }
        return out;
    }

    /** Whether some choice of foods for {@code r}, alone or with one more to settle the cuisine or what the dish mostly is, is named by it. */
    private static boolean earned(Rule r, Map<String, String> facts, List<Food> foods, List<Food> chosen, Map<ResourceLocation, Material> materials, int[] tries) {
        if (chosen.size() < r.has.size()) {
            for (Food f : foods)
                if (r.has.get(chosen.size()).fits(f.words) && chosen.stream().noneMatch(c -> c.material.equals(f.material))) {
                    chosen.add(f);
                    if (earned(r, facts, foods, chosen, materials, tries))
                        return true;
                    chosen.remove(chosen.size() - 1);
                    if (tries[0] <= 0)
                        return false;
                }
            return false;
        }
        tries[0]--;
        if (match(facts, new ArrayList<>(chosen), materials).filter(m -> m.rule == r).isPresent())
            return true;
        boolean most = r.is.containsKey("most");
        if (!most && !r.is.containsKey("cuisine"))
            return false;
        for (Food more : foods) {
            if (chosen.contains(more) || !most && CUISINES.stream().noneMatch(t -> more.words.contains(t.getSerializedName())))
                continue;
            tries[0]--;
            List<Food> with = new ArrayList<>(chosen);
            // Enough of it to be most of the dish.
            with.add(most ? new Food(more.material, more.words, chosen.size() + 1f, more.pinch) : more);
            if (match(facts, with, materials).filter(m -> m.rule == r).isPresent())
                return true;
        }
        return false;
    }

    /** Every container a dish can be laid in, as the facts a rule asks after: its dish type, its kind and its shape. */
    private static List<Map<String, String>> containers(GearData data, Map<ResourceLocation, Material> materials) {
        List<Map<String, String>> out = new ArrayList<>();
        data.dishes().forEach((typeId, type) -> {
            GearType.Want wants = type.sockets().get(type.primary()).wants();
            data.parts().forEach((partId, part) -> {
                if (!wants.answeredBy(part))
                    return;
                List<String> shapes = new ArrayList<>(part.variants().stream().map(GearPart.Variant::name).toList());
                shapes.add("open");
                if (part.params().containsKey("sliced"))
                    shapes.add("closed");
                List<String> kinds = part.stockFills().isEmpty() ? List.of(partId.getPath())
                        : materials.keySet().stream().filter(id -> materials.get(id).kind().orElse(null) == Material.Kind.DOUGH).map(ResourceLocation::getPath).toList();
                for (String kind : kinds)
                    for (String shape : shapes)
                        out.add(Map.of("type", typeId.getPath(), "container", kind, "shape", shape));
            });
        });
        return out;
    }
}

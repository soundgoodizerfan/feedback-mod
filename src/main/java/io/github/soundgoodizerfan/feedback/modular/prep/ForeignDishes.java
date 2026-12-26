// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.DataTable;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;
import io.github.soundgoodizerfan.feedback.modular.item.ModularConvert;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.process.HostDish;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * An assembled food of another mod (a sandwich, a stew), and vanilla's own stews, made into a dish of the same foods. The build is read off the recipe that
 * makes the item: each ingredient is what the material table says it is, so a mod needs no list here. {@code data/<ns>/foreign_dish/*.json} says only what a
 * recipe cannot: a portion of something bigger, a container the ingredients do not show, or a whole build. An item with a material file of its own is a
 * single food and stays one, unless that file is of the {@code dish} kind.
 *
 * <p>Server side. A build is worked out the first time its item is seen and kept until the recipes, the materials or the modular data reload.
 */
public final class ForeignDishes extends DataTable<ForeignDishes.Row> {

    /**
     * What a recipe does not say about {@code item}.
     *
     * @param of        what it is a portion of: a dish, whose recipe is read (a slice of pie), or a single food, whose material it then is (a slice of cod)
     * @param servings  how many of {@code item} one {@code of} holds
     * @param splits    {@code of} itself turns into its servings when a player holds it
     * @param container {@code bowl}, {@code plate}, {@code sandwich}, {@code pie}, {@code wrap} or {@code skewer}; read off the ingredients when absent
     * @param cooked    the foods are cooked through, though the recipe is no cooking recipe
     * @param build     the dish itself, in place of any recipe
     */
    public record Row(ResourceLocation item, Optional<ResourceLocation> of, int servings, boolean splits, Optional<String> container, boolean cooked,
                      Optional<GearBuild> build) {

        static final Codec<Row> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Row::item),
                ResourceLocation.CODEC.optionalFieldOf("of").forGetter(Row::of),
                Codec.intRange(1, MAX_STACK).optionalFieldOf("servings", 1).forGetter(Row::servings),
                Codec.BOOL.optionalFieldOf("splits", false).forGetter(Row::splits),
                Codec.STRING.optionalFieldOf("container").forGetter(Row::container),
                Codec.BOOL.optionalFieldOf("cooked", false).forGetter(Row::cooked),
                GearBuild.CODEC.optionalFieldOf("build").forGetter(Row::build)
        ).apply(i, Row::new));

        static Row plain(ResourceLocation item) {
            return new Row(item, Optional.empty(), 1, false, Optional.empty(), false, Optional.empty());
        }
    }

    /** How many alike dishes stack. */
    public static final int MAX_STACK = 16;

    /** An item's dish, and how many of it one item is. */
    private record Made(GearBuild build, HostDish host, int count) {}

    private static final ForeignDishes INSTANCE = new ForeignDishes();

    private Map<ResourceLocation, Row> byItem = Map.of(), bySplit = Map.of();

    private final Map<Item, Optional<Made>> made = new HashMap<>();
    private Map<Item, List<RecipeHolder<?>>> recipes = Map.of();
    private RecipeManager recipesOf;
    private int generation = -1;
    private Map<ResourceLocation, GearType> typesOf;

    private ForeignDishes() {
        super("foreign_dish", Row.CODEC, (Codec<Row>) null, "foreign dishes");
    }

    public static ForeignDishes get() {
        return INSTANCE;
    }

    @Override
    protected void loaded(List<Row> rows) {
        Map<ResourceLocation, Row> items = new HashMap<>(), splits = new HashMap<>();
        for (Row r : rows) {
            items.put(r.item(), r);
            if (r.splits())
                r.of().ifPresent(of -> splits.put(of, r));
        }
        byItem = Map.copyOf(items);
        bySplit = Map.copyOf(splits);
        recipesOf = null; // worked out again at the next look
    }

    // --- turning stacks ------------------------------------------------------------------------------

    /** The dishes in slot {@code slot} of {@code inv}, in place. What does not fit one stack goes to free slots, and stays the other mod's item while there is none. */
    public static void convert(Inventory inv, int slot) {
        ItemStack stack = inv.getItem(slot);
        Made m = INSTANCE.madeOf(stack);
        if (m == null)
            return;
        int per = Math.max(1, MAX_STACK / m.count());
        while (stack.getCount() > per) {
            int free = inv.getFreeSlot();
            if (free < 0)
                return;
            inv.setItem(free, dish(stack.split(per), m));
        }
        inv.setItem(slot, dish(stack, m));
    }

    /** {@code stack} as the dishes it becomes, or itself alone when it is none. */
    public static List<ItemStack> convert(ItemStack stack) {
        Made m = INSTANCE.madeOf(stack);
        if (m == null)
            return List.of(stack);
        int per = Math.max(1, MAX_STACK / m.count());
        List<ItemStack> out = new ArrayList<>();
        ItemStack rest = stack.copy();
        while (!rest.isEmpty())
            out.add(dish(rest.split(per), m));
        return out;
    }

    /** What a dish keeps of the stack it was: how far it has spoiled, how hot it is, its given name and any potion in it. */
    private static final List<java.util.function.Supplier<? extends DataComponentType<?>>> KEPT = List.of(FDataComponents.FOOD_STATE, FDataComponents.TEMPERATURE,
            FDataComponents.HEATED_AT, FDataComponents.LACING, () -> DataComponents.CUSTOM_NAME);

    private static ItemStack dish(ItemStack from, Made m) {
        ItemStack out = new ItemStack(BuiltInRegistries.ITEM.get(m.build().type()), from.getCount() * m.count());
        KEPT.forEach(kept -> keep(from, out, kept.get()));
        out.set(FDataComponents.HOST_DISH.get(), m.host());
        ModularStacks.assemble(out, m.build(), MaterialTable.get().materials());
        return out;
    }

    private static <T> void keep(ItemStack from, ItemStack to, DataComponentType<T> type) {
        T value = from.get(type);
        if (value != null)
            to.set(type, value);
    }

    // --- working out the build -----------------------------------------------------------------------

    private Made madeOf(ItemStack stack) {
        if (stack.isEmpty() || BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(Feedback.MOD_ID))
            return null;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null)
            return null;
        Map<ResourceLocation, GearType> types = GearData.get().dishes();
        if (server.getRecipeManager() != recipesOf || MaterialTable.generation() != generation || types != typesOf) {
            made.clear();
            recipesOf = server.getRecipeManager();
            generation = MaterialTable.generation();
            typesOf = types;
            recipes = byResult(server);
        }
        Optional<Made> known = made.get(stack.getItem());
        if (known == null)
            made.put(stack.getItem(), known = Optional.ofNullable(work(stack.getItem())));
        return known.orElse(null);
    }

    /** The recipes that make each item, an item's own mod's first. */
    private static Map<Item, List<RecipeHolder<?>>> byResult(MinecraftServer server) {
        Map<Item, List<RecipeHolder<?>>> out = new HashMap<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            ItemStack result;
            try {
                result = holder.value().getResultItem(server.registryAccess());
            } catch (RuntimeException e) {
                continue; // another mod's recipe with no answer outside its own station makes no dish we can read
            }
            if (result != null && !result.isEmpty())
                out.computeIfAbsent(result.getItem(), k -> new ArrayList<>()).add(holder);
        }
        out.forEach((item, list) -> {
            String mod = BuiltInRegistries.ITEM.getKey(item).getNamespace();
            list.sort(Comparator.<RecipeHolder<?>, Boolean>comparing(h -> !h.id().getNamespace().equals(mod)).thenComparing(RecipeHolder::id));
        });
        return out;
    }

    private Made work(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        Row split = bySplit.get(id);
        if (split != null) {
            Item served = BuiltInRegistries.ITEM.getOptional(split.item()).orElse(null);
            Made one = served == null ? null : work(served);
            return one == null ? null : new Made(one.build(), one.host(), split.servings());
        }
        Row row = byItem.get(id);
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        Material own = Material.find(materials, item).map(Material.Located::material).orElse(null);
        boolean soup = own != null && own.kind().orElse(null) == Material.Kind.DISH;
        ItemStack one = new ItemStack(item);
        // A piece of a single food (a slice of cod, of cake) is on its own a food like any other.
        if (row != null && row.of().flatMap(BuiltInRegistries.ITEM::getOptional).flatMap(i -> Material.find(materials, i)).isPresent())
            return null;
        if (row == null && (own != null && !soup || !one.has(DataComponents.FOOD) || one.getUseAnimation() == UseAnim.DRINK))
            return null;
        Row asked = row == null ? Row.plain(id) : row;
        GearData data = GearData.get();
        String container = asked.container().orElse(returnsBowl(one) ? "bowl" : null);
        GearBuild build = asked.build().orElse(null);
        boolean plate = false;
        if (build == null) {
            Item source = asked.of().flatMap(BuiltInRegistries.ITEM::getOptional).orElse(item);
            for (RecipeHolder<?> holder : recipes.getOrDefault(source, List.of())) {
                Read read = read(holder, asked, container, soup, data, materials);
                if (read == null)
                    continue;
                build = read.build();
                plate = read.plate();
                break;
            }
        }
        if (build == null) {
            if (row != null || soup)
                Feedback.LOGGER.info("Foreign dish {} stays as it is: no recipe of it gives foods with a material", id);
            return null;
        }
        if (!data.dishes().containsKey(build.type()) || DishBake.of(build, data, materials).isEmpty()) {
            Feedback.LOGGER.warn("Foreign dish {} stays as it is: its build makes no dish", id);
            return null;
        }
        return new Made(build, new HostDish(id, DishBake.amounts(build), plate, soup), 1);
    }

    private static boolean returnsBowl(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food != null && food.usingConvertsTo().filter(s -> s.is(Items.BOWL)).isPresent() || stack.getCraftingRemainingItem().is(Items.BOWL);
    }

    private record Read(GearBuild build, boolean plate) {}

    /** A food an ingredient puts on a dish, one of {@code pieces} of the whole. */
    private record Part(Material.Located food, int pieces) {

        ResourceLocation id() {
            return food.id();
        }

        Material material() {
            return food.material();
        }
    }

    /** The dish {@code holder} makes, or null when it is not one: fewer than two different foods, or a container that cannot be made. */
    private Read read(RecipeHolder<?> holder, Row row, String container, boolean soup, GearData data, Map<ResourceLocation, Material> materials) {
        Recipe<?> recipe = holder.value();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        List<Part> foods = new ArrayList<>();
        boolean bowl = false, stick = false;
        for (Ingredient in : recipe.getIngredients()) {
            if (in.isEmpty())
                continue;
            if (in.test(new ItemStack(Items.BOWL)))
                bowl = true;
            else if (in.test(new ItemStack(Items.STICK)))
                stick = true;
            else
                foods.addAll(foodsOf(in, materials, new HashSet<>()));
        }
        Set<ResourceLocation> kinds = new HashSet<>();
        foods.stream().filter(f -> !DishBake.pinch(f.material())).forEach(f -> kinds.add(f.id()));
        // A dish named in a file is one whatever is in it; what is only read off a recipe takes two foods, or every biscuit would be one.
        if (kinds.isEmpty() || kinds.size() < 2 && !soup && !byItem.containsKey(row.item()))
            return null;
        ResourceLocation station = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
        boolean heated = soup || row.cooked() || station != null && station.getPath().contains("cooking");
        String in = container != null ? container : bowl ? "bowl" : heated ? "plate" : has(foods, Material.Trait.PASTRY) ? "pie"
                : has(foods, Material.Trait.LOAF) ? "sandwich" : has(foods, Material.Trait.WRAPPER) ? "wrap" : stick ? "skewer" : "plate";
        int parts = Math.max(1, recipe.getResultItem(server.registryAccess()).getCount()) * row.servings();
        Fill holds;
        Fill lid = null;
        ResourceLocation type;
        switch (in) {
            case "bowl", "plate", "skewer" -> {
                type = in.equals("skewer") ? FModular.SKEWER.getId() : FModular.DISH.getId();
                // The same wooden bowl a player holds, so the one left over stacks with theirs.
                holds = in.equals("bowl") ? ModularConvert.convert(new ItemStack(Items.BOWL)).get(FModular.FILL.get())
                        : Fill.stock(Feedback.id("wood"), in.equals("plate") ? "ceramic_plate" : "wooden_skewer", in.equals("plate") ? 4 : 1, in.equals("plate") ? "" : "shish_skewer", 0);
            }
            case "sandwich" -> {
                type = FModular.SANDWICH.getId();
                // One loaf is the two slices.
                Part loaf = take(foods, Material.Trait.LOAF);
                holds = loaf == null ? null : fill(type, "container", loaf, parts * 2, false, data);
                lid = loaf == null ? null : fill(type, DishBake.FOOD, loaf, parts * 2, false, data);
            }
            case "pie" -> {
                type = FModular.PIE.getId();
                heated = true;
                Part crust = take(foods, Material.Trait.PASTRY);
                holds = crust == null ? null : fill(type, "container", crust, parts, true, data);
            }
            case "wrap" -> {
                type = FModular.WRAP.getId();
                Part sheet = take(foods, Material.Trait.WRAPPER);
                if (sheet == null) {
                    // Written as a wrap, made with a loaf: it is rolled in a flatbread of that much dough.
                    take(foods, Material.Trait.LOAF);
                    ResourceLocation flat = Feedback.id("flatbread");
                    sheet = materials.containsKey(flat) ? new Part(new Material.Located(flat, materials.get(flat), "cooked"), 1) : null;
                }
                holds = sheet == null ? null : fill(type, "container", sheet, parts, true, data);
            }
            default -> {
                Feedback.LOGGER.warn("Foreign dish {}: no container is called {}", row.item(), in);
                return null;
            }
        }
        if (holds == null)
            return null;
        // Alike foods are one fill with a count, the most of it kept when there are more than a dish has places for.
        Map<String, Fill> laid = new java.util.LinkedHashMap<>();
        for (Part food : foods) {
            Fill f = fill(type, DishBake.FOOD, food, parts, heated, data);
            if (f != null)
                laid.merge(f.material() + "|" + f.form() + "|" + food.pieces(), f, (a, b) -> a.withCount(a.count() + 1));
        }
        List<Fill> on = new ArrayList<>(laid.values());
        while (on.size() > Plating.MAX_FOODS - (lid == null ? 0 : 1))
            on.remove(on.stream().min(Comparator.comparingInt(Fill::count)).get());
        if (on.isEmpty())
            return null;
        if (lid != null)
            on.add(lid);
        return new Read(new GearBuild(type, Map.of("container", List.of(holds), DishBake.FOOD, on)), in.equals("plate"));
    }

    /** What an ingredient puts on the dish: its first item the material table knows as a food, or the foods of its first item that is a dish itself. */
    private List<Part> foodsOf(Ingredient in, Map<ResourceLocation, Material> materials, Set<Item> through) {
        for (ItemStack s : in.getItems()) {
            Row portion = byItem.get(BuiltInRegistries.ITEM.getKey(s.getItem()));
            Material.Located l = portion == null ? food(new ItemStack(s.getItem()), materials) : whole(portion, materials);
            if (l != null)
                return List.of(new Part(l, portion == null ? 1 : portion.servings()));
        }
        for (ItemStack s : in.getItems()) {
            // A dish that goes into itself (a pie of its own slices) is no recipe for it.
            if (!s.has(DataComponents.FOOD) || !through.add(s.getItem()))
                continue;
            for (RecipeHolder<?> holder : recipes.getOrDefault(s.getItem(), List.of())) {
                List<Part> inner = new ArrayList<>();
                for (Ingredient part : holder.value().getIngredients())
                    inner.addAll(foodsOf(part, materials, new HashSet<>(through)));
                if (!inner.isEmpty())
                    return inner;
            }
        }
        return List.of();
    }

    /** What {@code stack} is as a food a dish takes, or null. */
    private static Material.Located food(ItemStack stack, Map<ResourceLocation, Material> materials) {
        return Material.find(materials, stack)
                .filter(l -> DishBake.laid(l.form()) && !DishBake.liquid(l.material()) && DishBake.edible(l.material())).orElse(null);
    }

    /** The single food {@code row}'s item is a piece of, or null when it is a portion of a dish or of nothing. */
    private static Material.Located whole(Row row, Map<ResourceLocation, Material> materials) {
        return row.of().flatMap(BuiltInRegistries.ITEM::getOptional).map(i -> food(new ItemStack(i), materials)).orElse(null);
    }

    private static boolean has(List<Part> foods, Material.Trait trait) {
        return foods.stream().anyMatch(f -> f.material().traits().contains(trait));
    }

    private static Part take(List<Part> foods, Material.Trait trait) {
        for (Part f : foods)
            if (f.material().traits().contains(trait)) {
                foods.remove(f);
                return f;
            }
        return null;
    }

    /**
     * {@code food} as a fill of {@code socket}, laid as a player would lay it. A food cut up or shared out is a slice, so the foods of a recipe that makes two
     * {@code dishes} are not whole in both; {@code heated} cooks it through.
     */
    private static Fill fill(ResourceLocation type, String socket, Part part, int dishes, boolean heated, GearData data) {
        Material.Located food = part.food();
        int parts = part.pieces() * dishes;
        String form = heated && food.form().equals("raw") && food.material().item(food.id(), "cooked").isPresent() ? "cooked" : food.form();
        Item item = food.material().item(food.id(), form).orElse(null);
        if (item == null)
            return null;
        ItemStack stack = new ItemStack(item);
        if (parts > 1) {
            stack = new ItemStack(FItems.FOOD_SLICE.get());
            stack.set(FDataComponents.FOOD_CUT.get(), new FoodCut(item, Math.min(64, parts), FoodCut.SLICED, FoodCut.EVEN));
        }
        if (heated) {
            FoodState raw = DishBake.fresh(food.material().get(MaterialFacets.FOOD).get(), form);
            stack.set(FDataComponents.FOOD_STATE.get(), new FoodState(1f, raw.moisture(), 0f, raw.toxin(), 0f, 0f, 0L, raw.tempTu(), 0f, 0f));
        }
        return ModularAssembly.fillFor(data.dishes().get(type).sockets().get(socket), data, stack, new Material.Located(food.id(), food.material(), form), true, false, new int[1]);
    }

    // --- the development check -----------------------------------------------------------------------

    /**
     * On a development server, one line for every food of another mod that has no material file: the dish it becomes, or that it stays as it is. What a new
     * mod still needs is read off this.
     */
    @EventBusSubscriber(modid = Feedback.MOD_ID)
    static final class Audit {

        @SubscribeEvent
        public static void onStarted(ServerStartedEvent event) {
            if (FMLEnvironment.production)
                return;
            Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
            BuiltInRegistries.ITEM.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
                ItemStack stack = new ItemStack(e.getValue());
                Made m = INSTANCE.madeOf(stack);
                if (m != null)
                    Feedback.LOGGER.info("Foreign dish {}: {} x {} {}", e.getKey().location(), m.count(), m.build().type().getPath(), m.host().foods());
                else if (stack.has(DataComponents.FOOD) && !INSTANCE.byItem.containsKey(e.getKey().location()) && !e.getKey().location().getNamespace().equals(Feedback.MOD_ID)
                        && Material.find(materials, e.getValue()).isEmpty())
                    Feedback.LOGGER.info("Foreign food {}: no dish and no material", e.getKey().location());
            });
        }
    }
}

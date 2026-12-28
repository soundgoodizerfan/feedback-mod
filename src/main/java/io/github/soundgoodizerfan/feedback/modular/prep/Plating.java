// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.potion.Lacing;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.FoodClock;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodKnead;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.process.HostDish;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Putting a dish together by hand, one food at a time: what the placed dish ({@code machine/feast}) does to its stack. Every step takes the
 * dish as it stands (a bare container, or a dish) and gives the one it becomes, baked again by {@link DishBake}; the stack handed in is never
 * changed. The foods lie in the order they are laid, and what time has done to the dish since its last bake goes back onto them first
 * ({@link DishBake#aged}), so taking a food off and laying it again neither freshens nor spoils it.
 */
public final class Plating {

    /** Different foods one dish holds; pieces alike laid one on another are one food with a number, so volume is what really limits a dish. */
    public static final int MAX_FOODS = 8;
    /** Pinches of one dry seasoning a dish takes. */
    private static final int MAX_PINCHES = 4;
    /** How far over its container's volume food can be heaped before no more stays on. */
    private static final float HEAPED = 2f;

    private Plating() {
    }

    /** What laying a food came to: the dish it makes ({@link ItemStack#EMPTY} when it was refused) and what to tell the player (null for nothing). */
    public record Laid(ItemStack dish, Component said) {
        private static Laid refused(String why) {
            return new Laid(ItemStack.EMPTY, Component.translatable("plating.feedback." + why));
        }
    }

    /** The dish left after a piece was lifted off, and the piece. */
    public record Taken(ItemStack dish, ItemStack piece) {
    }

    /** Whether {@code stack} is something foods can be laid in: a dish already begun, or a container of some dish type (a bowl, a skewer, a flatbread, a crust, a dough). */
    public static boolean container(Level level, ItemStack stack) {
        return open(stack, GearData.on(level), ClientMaterials.on(level)).isPresent();
    }

    /** The container foods are laid in, of a dish or of a bare container; null for anything else. */
    public static Fill containerIn(ItemStack stack, Level level) {
        GearData data = GearData.on(level);
        return open(stack, data, ClientMaterials.on(level)).map(build -> containerOf(build, data)).orElse(null);
    }

    /** Whether {@code stack} is something a dish takes ({@link DishBake#edible}), whatever the dish. */
    public static boolean food(Level level, ItemStack stack) {
        return !(stack.getItem() instanceof DishItem) && located(stack, level).filter(l -> DishBake.edible(l.material())).isPresent();
    }

    /** What a food is made of: a slice is its whole food. */
    private static Optional<Material.Located> located(ItemStack stack, Level level) {
        return Material.find(ClientMaterials.on(level), FoodCut.whole(stack)).filter(l -> DishBake.laid(l.form()));
    }

    /**
     * The build of a dish, or the empty one a bare container starts. A bare flatbread starts flat, whatever it was shaped to: it is rolled over
     * its filling. A slice starts only a part that is one (its {@code sliced} figure: a sandwich's bread), and a whole food never does.
     */
    private static Optional<GearBuild> open(ItemStack stack, GearData data, Map<ResourceLocation, Material> materials) {
        if (stack.isEmpty())
            return Optional.empty();
        GearBuild made = DishBake.buildOf(stack);
        if (made != null)
            return Optional.of(made);
        int cut = FoodCut.levelOf(stack);
        Optional<Material.Located> what = stack.getItem() instanceof DishItem ? Optional.empty() : Material.find(materials, FoodCut.whole(stack));
        if (what.isEmpty() || cut > FoodCut.SLICED)
            return Optional.empty();
        for (Map.Entry<ResourceLocation, GearType> e : data.dishes().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            GearType.Socket socket = e.getValue().sockets().get(e.getValue().primary());
            Fill fill = ModularAssembly.fillFor(socket, data, stack.copyWithCount(1), what.get(), true, false, new int[1]);
            if (fill != null && data.parts().get(fill.part()).params().getOrDefault("sliced", 0f) == cut)
                return Optional.of(new GearBuild(e.getKey(), Map.of(e.getValue().primary(), List.of(rolls(fill, data, materials) ? shaped(fill, "flat") : fill))));
        }
        return Optional.empty();
    }

    /** {@code f} in the shape {@code variant}. */
    private static Fill shaped(Fill f, String variant) {
        return new Fill(f.part(), variant, f.materials(), f.form(), f.count(), f.axes(), f.aimed(), f.work(), f.flaw(), f.attuned(), f.state(), f.dye(), f.held(), f.look());
    }

    /** Whether a container is a sheet that rolls up over its filling. */
    private static boolean rolls(Fill container, GearData data, Map<ResourceLocation, Material> materials) {
        GearPart part = data.parts().get(container.part());
        Material m = materials.get(container.material());
        return part != null && m != null && m.traits().contains(Material.Trait.WRAPPER) && part.variant("roll").isPresent() && part.variant("flat").isPresent();
    }

    /** Whether {@code dish} is a sheet with food on it, rolled up or flat. */
    public static boolean rolls(ItemStack dish, Level level) {
        GearBuild build = DishBake.buildOf(dish);
        GearData data = GearData.on(level);
        return build != null && rolls(containerOf(build, data), data, ClientMaterials.on(level));
    }

    /** Whether {@code dish} is rolled up over its filling: nothing goes in or comes out until it is opened. */
    public static boolean rolled(ItemStack dish, Level level) {
        GearBuild build = DishBake.buildOf(dish);
        GearData data = GearData.on(level);
        return build != null && containerOf(build, data).variant().equals("roll") && rolls(containerOf(build, data), data, ClientMaterials.on(level));
    }

    private static Fill containerOf(GearBuild build, GearData data) {
        return build.fill(data.dishes().get(build.type()).primary());
    }

    /** The dish {@code build} makes on the stack of {@code from}, or empty when it makes none; a dish keeps what it has spilled. */
    private static ItemStack bake(GearBuild build, ItemStack from, GearData data, Map<ResourceLocation, Material> materials) {
        if (DishBake.of(build, data, materials).isEmpty())
            return ItemStack.EMPTY;
        ItemStack out = DishBake.buildOf(from) != null ? from.copyWithCount(1) : ModularStacks.blank(build.type()).orElse(ItemStack.EMPTY);
        // Its state is on its foods now: an old one left on the stack would be read as the worse of the two.
        out.remove(FDataComponents.FOOD_STATE.get());
        return !out.isEmpty() && ModularStacks.assemble(out, build, materials) ? out : ItemStack.EMPTY;
    }

    /** The build with what time has done to the dish put back on its foods and its dough. */
    private static GearBuild aged(GearBuild build, ItemStack dish, GearData data, Map<ResourceLocation, Material> materials) {
        FoodState now = dish.get(FDataComponents.FOOD_STATE.get());
        String primary = data.dishes().get(build.type()).primary();
        Fill container = DishBake.buildOf(dish) == null ? build.fill(primary) : DishBake.agedContainer(build, build.fill(primary), now, data, materials);
        return build.with(DishBake.FOOD, DishBake.foods(build).isEmpty() ? List.of() : DishBake.aged(build, now, data, materials)).with(primary, List.of(container));
    }

    /**
     * One of {@code food} laid on top of {@code base}. Null when {@code base} holds no food at all or {@code food} is none, so the click means
     * something else. Server side; both stacks are settled by the caller.
     */
    public static Laid lay(ItemStack base, ItemStack food, Level level) {
        GearData data = GearData.on(level);
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        GearBuild open = open(base, data, materials).orElse(null);
        Material.Located what = food(level, food) ? located(food, level).orElse(null) : null;
        if (open == null || what == null)
            return null;
        Fill container = containerOf(open, data);
        // A whole ladled bowl of sauce is poured over the dish, not laid in it, and so is a thick stew where there is no bowl to lie in.
        Meal meal = food.get(FDataComponents.MEAL.get());
        if (meal != null && (meal.sauce().isPresent() || meal.thick().isPresent() && !DishBake.holdsLiquid(container, data)))
            return pour(base, food, 1f, level);
        if (rolled(base, level))
            return Laid.refused("rolled");
        if (DishBake.lid(container, DishBake.foods(open), materials) != null)
            return Laid.refused("closed");
        if (DishBake.liquid(what.material()) && !DishBake.holdsLiquid(container, data))
            return Laid.refused("runs_out");
        Fill add = ModularAssembly.fillFor(data.dishes().get(open.type()).sockets().get(DishBake.FOOD), data, food.copyWithCount(1), what, true, false, new int[1]);
        if (add == null)
            return Laid.refused("no");
        String shape = food.getOrDefault(FDataComponents.FOOD_SHAPE.get(), "");
        if (!shape.isEmpty())
            add = shaped(add, shape);
        boolean pinch = DishBake.pinch(what.material());
        open = aged(open, base, data, materials);
        List<Fill> foods = new ArrayList<>(DishBake.foods(open));
        // A pinch joins the same seasoning wherever it was shaken on; a piece only what it lands on, since order is what touches what.
        int into = -1;
        for (int i = foods.size() - 1; i >= 0 && into < 0 && (pinch || i == foods.size() - 1); i--)
            if (alike(foods.get(i), add))
                into = i;
        if (pinch && into >= 0 && foods.get(into).count() >= MAX_PINCHES)
            return Laid.refused("seasoned");
        if (into >= 0)
            foods.set(into, merged(foods.get(into), add));
        else if (places(foods, materials) >= MAX_FOODS)
            return Laid.refused("full");
        else
            foods.add(add);
        GearBuild made = open.with(DishBake.FOOD, foods);
        DishBake.Dish baked = DishBake.of(made, data, materials).orElse(null);
        // Salt in an empty bowl is no dish: something to eat goes in first.
        if (baked == null)
            return Laid.refused(pinch ? "nothing_to_season" : "no");
        if (!pinch && baked.overflow() > baked.litres() * 1000f * (HEAPED - 1f))
            return Laid.refused("heaped");
        ItemStack out = bake(made, base, data, materials);
        if (out.isEmpty())
            return Laid.refused("no");
        if (!pinch)
            warm(out, base, pieces(open), food, 1f, level);
        laced(out, food);
        return heated(new Laid(out, baked.overflow() > 0f && baked.seal() < 2 ? Component.translatable("plating.feedback.overfull") : null), level);
    }

    /** The different foods a dish holds: a sauce coats them and takes none of the {@link #MAX_FOODS} places. */
    private static int places(List<Fill> foods, Map<ResourceLocation, Material> materials) {
        return (int) foods.stream().filter(f -> !isCoat(f, materials)).count();
    }

    private static boolean isCoat(Fill f, Map<ResourceLocation, Material> materials) {
        Material m = materials.get(f.material());
        return m != null && DishBake.coat(f, m);
    }

    /**
     * The same sauce, however much of it, however warm (what is on a hot dish has warmed to it) and however filling: a settled pot ladles thin
     * first and rich after, and it is one sauce.
     */
    private static boolean sameSauce(Fill a, Fill b) {
        return alike(a.withState(without(a.state())), b.withState(without(b.state())));
    }

    private static Map<String, Float> without(Map<String, Float> state) {
        Map<String, Float> out = new HashMap<>(state);
        out.keySet().removeAll(List.of(DishBake.SHARE, "env", "hunger", "saturation", DishBake.SAUCE_LOOSE, DishBake.SAUCE_BINDER));
        return out;
    }

    /** {@code add} run into the same sauce {@code on} a dish: more of it, as filling as the two together, with the worst of what is dangerous. */
    private static Fill thickened(Fill on, Fill add) {
        float have = on.state(DishBake.SHARE, 1f), more = add.state(DishBake.SHARE, 1f);
        Map<String, Float> state = new HashMap<>(on.state());
        for (String key : List.of("hunger", "saturation", DishBake.SAUCE_LOOSE, DishBake.SAUCE_BINDER))
            state.put(key, (on.state(key, 0f) * have + add.state(key, 0f) * more) / (have + more));
        for (String key : List.of("pathogen", "toxin"))
            state.put(key, Math.max(on.state(key, 0f), add.state(key, 0f)));
        state.put(DishBake.SHARE, have + more);
        return on.withState(state);
    }

    /**
     * {@code share} of a serving of the sauce in {@code sauce} poured over {@code dish}. The same sauce already on the dish, wherever it lies, only
     * thickens; a different one lies on its own. A sauce too thick to pour lands as a dollop and is no refusal. Null when {@code dish} is no container
     * or {@code sauce} no sauce. Server side; both stacks are settled by the caller.
     */
    public static Laid pour(ItemStack dish, ItemStack sauce, float share, Level level) {
        GearData data = GearData.on(level);
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        GearBuild open = open(dish, data, materials).orElse(null);
        Meal meal = sauce.get(FDataComponents.MEAL.get());
        Material.Located what = meal == null || meal.coating().isEmpty() ? null : located(sauce, level).orElse(null);
        if (open == null || what == null)
            return null;
        if (rolled(dish, level))
            return Laid.refused("rolled");
        if (DishBake.lid(containerOf(open, data), DishBake.foods(open), materials) != null)
            return Laid.refused("closed");
        Fill add = ModularAssembly.fillFor(data.dishes().get(open.type()).sockets().get(DishBake.FOOD), data, sauce.copyWithCount(1), what, true, false, new int[1]);
        if (add == null)
            return Laid.refused("no");
        // Oil films over a food instead of running off it.
        Meal.Sauce coating = meal.coating().get();
        boolean oil = meal.fat() > 0.5f && coating.water() < ModularTuning.SAUCE_OIL_WATER;
        if (!oil && coating.hold() < VesselTuning.POT_SAUCE_HOLD && !DishBake.holdsLiquid(containerOf(open, data), data))
            return Laid.refused("runs_out");
        Map<String, Float> state = new HashMap<>(add.state());
        state.putAll(DishBake.coating(coating));
        state.put(DishBake.SHARE, share);
        add = add.withState(state);
        open = aged(open, dish, data, materials);
        List<Fill> foods = new ArrayList<>(DishBake.foods(open));
        float coats = 0f;
        int into = -1;
        for (int i = 0; i < foods.size(); i++)
            if (isCoat(foods.get(i), materials)) {
                coats += DishBake.amount(foods.get(i));
                if (sameSauce(foods.get(i), add))
                    into = i;
            }
        // A bowl of nothing but sauce is limited by its volume alone: only sauce over foods can drench them.
        boolean sauceOnly = DishBake.holdsLiquid(containerOf(open, data), data) && foods.stream().allMatch(f -> isCoat(f, materials));
        if (!sauceOnly && coats + share > ModularTuning.SAUCE_MAX_SHARE)
            return Laid.refused("drenched");
        if (into >= 0)
            foods.set(into, thickened(foods.get(into), add));
        else
            foods.add(add);
        GearBuild made = open.with(DishBake.FOOD, foods);
        DishBake.Dish baked = DishBake.of(made, data, materials).orElse(null);
        // A sauce over a bare plate is no dish: something to coat goes on first. A bowl holds it by itself.
        if (baked == null)
            return Laid.refused("nothing_to_season");
        if (baked.overflow() > baked.litres() * 1000f * (HEAPED - 1f))
            return Laid.refused("heaped");
        ItemStack out = bake(made, dish, data, materials);
        if (out.isEmpty())
            return Laid.refused("no");
        warm(out, dish, pieces(open), sauce, share, level);
        // Only as much of a potion as the sauce that was poured carries.
        Lacing dose = sauce.get(FDataComponents.LACING.get()), there = out.get(FDataComponents.LACING.get());
        if (dose != null)
            out.set(FDataComponents.LACING.get(), there == null ? dose.scaled(share) : there.plus(dose.scaled(share)));
        return heated(new Laid(out, baked.overflow() > 0f && baked.seal() < 2 ? Component.translatable("plating.feedback.overfull") : null), level);
    }

    /**
     * An emulsion on a dish warmer than {@link ModularTuning#SAUCE_SPLIT_TU} splits once, as its fat comes loose; on a container that lets liquid
     * out half of that sauce runs off. {@code laid} unchanged when nothing splits; nothing ticks, so it is checked where heat meets sauce.
     */
    private static Laid heated(Laid laid, Level level) {
        if (laid.dish().isEmpty() || !ItemHeat.tracked(laid.dish(), level) || ItemHeat.get(laid.dish(), level).value() <= ModularTuning.SAUCE_SPLIT_TU.value())
            return laid;
        GearData data = GearData.on(level);
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        GearBuild build = DishBake.buildOf(laid.dish());
        if (build == null)
            return laid;
        boolean wet = DishBake.holdsLiquid(containerOf(build, data), data);
        List<Fill> foods = new ArrayList<>(DishBake.foods(build));
        boolean split = false;
        for (int i = 0; i < foods.size(); i++) {
            Fill f = foods.get(i);
            if (!isCoat(f, materials) || f.state(DishBake.SAUCE_BOUND, 0f) <= ModularTuning.SAUCE_SPLIT_BOUND)
                continue;
            float hold = f.state(DishBake.SAUCE_HOLD, 0f), bound = f.state(DishBake.SAUCE_BOUND, 0f);
            Map<String, Float> state = new HashMap<>(f.state());
            state.put(DishBake.SAUCE_LOOSE, f.state(DishBake.SAUCE_LOOSE, 0f) + hold * bound / ModularTuning.SAUCE_EMULSION_HOLD);
            state.put(DishBake.SAUCE_HOLD, hold * (1f - bound));
            state.put(DishBake.SAUCE_BOUND, 0f);
            state.put(DishBake.SAUCE_BINDER, 0f);
            if (!wet)
                state.put(DishBake.SHARE, f.state(DishBake.SHARE, 1f) * 0.5f);
            foods.set(i, f.withState(state));
            split = true;
        }
        if (!split)
            return laid;
        ItemStack out = bake(build.with(DishBake.FOOD, foods), laid.dish(), data, materials);
        if (out.isEmpty())
            return laid;
        ItemHeat.set(out, ItemHeat.get(laid.dish(), level), level);
        return new Laid(out, Component.translatable("plating.feedback.split_hot"));
    }

    /** Whether {@code dish} is a bowl with something in it that a spoon can beat ({@link #beat} says what of it cannot). */
    public static boolean beatable(ItemStack dish, Level level) {
        GearBuild build = DishBake.buildOf(dish);
        return build != null && !DishBake.foods(build).isEmpty() && DishBake.holdsLiquid(containerOf(build, GearData.on(level)), GearData.on(level)) && !rolled(dish, level);
    }

    /** Everything beaten into one sauce, as sums over the whole mix in servings: {@code amount} is its size, the rest are shares of it still to be divided. */
    private static final class Mix {
        float amount, water, fat, solid, salt, loose, fresh, binder, emulsion, cook, smoke;
        final Map<String, Float> ingredients = new HashMap<>(), pinches = new HashMap<>();
    }

    /** An ingredient share a pinch of salt or sugar adds to a name. */
    private static final float PINCH_INGREDIENT = 0.05f;

    private static Laid refusedWith(String why, Component arg) {
        return new Laid(ItemStack.EMPTY, Component.translatable("plating.feedback." + why, arg));
    }

    /**
     * One second of beating {@code dish} at {@code strength}: everything in the bowl becomes one sauce. Only what can break down goes in (a
     * sauce, a pinch, a minced food, a powder, a pulpy food cooked through, a fat, an egg or garlic); fat added faster than it is beaten splits it,
     * and heat does too. Null for a dish that is not a bowl holding something. Server side; the caller settles the dish.
     */
    public static Laid beat(ItemStack dish, float strength, Level level) {
        GearData data = GearData.on(level);
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        GearBuild open = DishBake.buildOf(dish);
        if (open == null || !DishBake.holdsLiquid(containerOf(open, data), data) || rolled(dish, level))
            return null;
        open = aged(open, dish, data, materials);
        List<Fill> foods = DishBake.foods(open);
        DishBake.Dish baked = foods.isEmpty() ? null : DishBake.of(open, data, materials).orElse(null);
        if (baked == null)
            return null;
        Mix mix = new Mix();
        for (Fill f : foods) {
            Material m = materials.get(f.material());
            if (m == null)
                return null;
            float a = DishBake.amount(f);
            String name = f.material().getPath();
            if (DishBake.coat(f, m)) {
                float hold = f.state(DishBake.SAUCE_HOLD, 0f), bound = f.state(DishBake.SAUCE_BOUND, 0f), water = f.state(DishBake.SAUCE_WATER, 0f), fat = f.state("fat", 0f);
                mix.amount += a;
                mix.water += a * water;
                mix.fat += a * fat;
                mix.salt += a * f.state("salt", 0f);
                mix.cook += a * f.state(DishBake.SAUCE_COOK, 0f);
                mix.smoke += a * f.state("smoke", 0f);
                mix.solid += a * hold * (1f - bound);
                mix.binder += a * f.state(DishBake.SAUCE_BINDER, 0f);
                mix.emulsion += a * hold * bound / ModularTuning.SAUCE_EMULSION_HOLD;
                // Oil nobody has beaten yet is fat poured in on this step; the rest was loose already.
                float was = f.state(DishBake.SAUCE_LOOSE, 0f);
                mix.loose += a * was;
                if (water < ModularTuning.SAUCE_OIL_WATER)
                    mix.fresh += a * Math.max(0f, fat - was);
                f.state().forEach((key, v) -> {
                    if (key.startsWith(DishBake.ING))
                        mix.ingredients.merge(key.substring(DishBake.ING.length()), v * a, Float::sum);
                });
                continue;
            }
            if (DishBake.liquid(m))
                return refusedWith("soup", Component.translatable(m.item(f.material(), f.form()).map(i -> i.getDescriptionId()).orElse(name)));
            if (DishBake.pinch(m)) {
                if (m.traits().contains(Material.Trait.SALINE))
                    mix.salt += f.count();
                mix.pinches.merge(name, PINCH_INGREDIENT * f.count(), Float::sum);
                continue;
            }
            Material.Food food = m.get(MaterialFacets.FOOD).orElse(null);
            if (food == null)
                return null;
            FoodState s = DishBake.stateOf(f, food);
            boolean fat = m.traits().contains(Material.Trait.FAT), binder = m.traits().contains(Material.Trait.EMULSIFIER);
            boolean fine = Math.round(f.state(DishBake.CUT, 0f)) >= FoodCut.MINCED || m.kind().orElse(null) == Material.Kind.GRANULAR || PrepWork.runs(m)
                    || m.traits().contains(Material.Trait.PULPY) && s.cook() >= 1f;
            // An egg is already soft; a fat melts in; the rest must be cut small first.
            if (!fat && !fine && !(binder && food.fibre() <= 0f)) {
                ItemStack shown = item(f, m, level);
                return refusedWith("chunks", shown.isEmpty() ? Component.literal(name) : shown.getHoverName());
            }
            mix.amount += a;
            mix.water += a * s.moisture();
            mix.fat += a * food.fat();
            mix.salt += a * s.salt();
            mix.cook += a * s.cook();
            mix.smoke += a * s.smoke();
            if (fat)
                mix.fresh += a * food.fat();
            if (binder)
                mix.binder += ModularTuning.SAUCE_BINDER_FAT * a;
            else if (!fat)
                mix.solid += a * (1f - 0.5f * s.moisture());
            mix.ingredients.merge(name, a, Float::sum);
        }
        if (mix.amount <= 0f)
            return null;
        float all = mix.amount;
        float temp = ItemHeat.tracked(dish, level) ? ItemHeat.get(dish, level).value() : baked.state().tempTu();
        boolean hot = temp > ModularTuning.SAUCE_SPLIT_TU.value();
        float loose = mix.loose + mix.fresh, binder = mix.binder, emulsion = mix.emulsion;
        boolean fatIn = mix.fresh > 0f, split = fatIn && loose / all > ModularTuning.SAUCE_SPLIT_LOOSE || hot;
        Component said = null;
        if (split) {
            if (emulsion > 0f || fatIn)
                said = Component.translatable(hot ? "plating.feedback.split_hot" : "plating.feedback.split_beaten");
            loose += emulsion;
            emulsion = 0f;
            binder = 0f;
        } else {
            float taken = Math.min(Math.min(loose, binder), ModularTuning.SAUCE_BEAT_PER_SECOND * strength);
            loose -= taken;
            binder -= taken;
            emulsion += taken;
        }
        float gives = ModularTuning.SAUCE_EMULSION_HOLD * emulsion / all;
        float hold = Math.min(1f, mix.solid / all + gives), bound = hold > 0f ? Math.min(1f, gives / hold) : 0f;
        Map<String, Float> ingredients = new HashMap<>(mix.pinches);
        mix.ingredients.forEach((key, v) -> ingredients.merge(key, v / all, Float::sum));
        float pathogen = baked.state().pathogen();
        ItemStack mealStack = new ItemStack(FItems.MEAL.get());
        mealStack.set(FDataComponents.MEAL.get(), new Meal("sauce", pathogen, baked.compounds(), mix.fat / all, baked.fibre(), ingredients,
                Optional.of(new Meal.Sauce(mix.water / all, hold, bound, Math.min(1f, mix.salt / all), loose / all, binder / all, mix.cook / all, mix.smoke / all))));
        mealStack.set(DataComponents.FOOD, new FoodProperties(Math.round(baked.hunger() / all), baked.saturation() / all, false, 1.6f, Optional.empty(),
                Cooking.hazards(pathogen, baked.state().toxin(), 0f)));
        Material.Located what = located(mealStack, level).orElse(null);
        Fill sauce = what == null ? null : ModularAssembly.fillFor(data.dishes().get(open.type()).sockets().get(DishBake.FOOD), data, mealStack, what, true, false, new int[1]);
        if (sauce == null)
            return Laid.refused("no");
        Map<String, Float> state = new HashMap<>(sauce.state());
        state.put(DishBake.SHARE, all);
        state.put("env", temp);
        GearBuild made = open.with(DishBake.FOOD, List.of(sauce.withState(state)));
        ItemStack out = DishBake.of(made, data, materials).isPresent() ? bake(made, dish, data, materials) : ItemStack.EMPTY;
        if (out.isEmpty())
            return Laid.refused("no");
        if (ItemHeat.tracked(dish, level))
            ItemHeat.set(out, ItemHeat.get(dish, level), level);
        return new Laid(out, said);
    }

    /** The dish left after sauce was drawn up, the sauce as a serving, and how much of a serving it is. */
    public record Drawn(ItemStack dish, ItemStack sauce, float servings) {
    }

    /**
     * Up to {@code most} servings of the sauce on top of {@code dish} drawn off it, the rest left; the dish must hold sauce and nothing else. Null
     * for any other dish. The bare container comes back when it is all drawn. Server side; the caller settles the dish.
     */
    public static Drawn draw(ItemStack dish, float most, Level level) {
        GearData data = GearData.on(level);
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        if (DishBake.buildOf(dish) == null)
            return null;
        GearBuild build = aged(DishBake.buildOf(dish), dish, data, materials);
        List<Fill> foods = new ArrayList<>(DishBake.foods(build));
        if (foods.isEmpty() || !foods.stream().allMatch(f -> isCoat(f, materials)))
            return null;
        int at = foods.size() - 1;
        Fill top = foods.get(at);
        float have = DishBake.amount(top), take = Math.min(have, most);
        ItemStack sauce = DishBake.servingOf(top);
        // A thick stew's chunks do not go up a bottle's neck.
        if (sauce.get(FDataComponents.MEAL.get()).sauce().isEmpty())
            return null;
        if (ItemHeat.tracked(dish, level))
            ItemHeat.set(sauce, ItemHeat.get(dish, level), level);
        Lacing dose = dish.get(FDataComponents.LACING.get());
        float all = (float) foods.stream().mapToDouble(DishBake::amount).sum();
        if (dose != null)
            sauce.set(FDataComponents.LACING.get(), dose.scaled(1f / all));
        if (have - take > ModularTuning.SAUCE_LEAST)
            foods.set(at, top.withCount(1).withState(DishBake.SHARE, have - take));
        else
            foods.remove(at);
        GearBuild left = build.with(DishBake.FOOD, foods);
        ItemStack rest = foods.isEmpty() ? bare(left, level) : bake(left, dish, data, materials);
        if (rest.isEmpty())
            return null;
        if (dose != null && !foods.isEmpty())
            rest.set(FDataComponents.LACING.get(), dose.scaled((all - take) / all));
        if (!foods.isEmpty() && ItemHeat.tracked(dish, level))
            ItemHeat.set(rest, ItemHeat.get(dish, level), level);
        return new Drawn(rest, sauce, take);
    }

    /** The sauce {@code sauce} would lie as on a dish, or null when it is none or no dish takes it. */
    private static Fill coatOf(ItemStack sauce, Level level) {
        GearData data = GearData.on(level);
        Material.Located what = sauce.has(FDataComponents.MEAL.get()) ? located(sauce, level).orElse(null) : null;
        return what == null ? null : data.dishes().values().stream().map(t -> t.sockets().get(DishBake.FOOD)).filter(java.util.Objects::nonNull).findFirst()
                .map(socket -> ModularAssembly.fillFor(socket, data, sauce.copyWithCount(1), what, true, false, new int[1])).orElse(null);
    }

    /** Whether two sauce servings are the same sauce, by the rule that merges coats on a dish. */
    public static boolean sameSauce(ItemStack a, ItemStack b, Level level) {
        Fill fa = coatOf(a, level), fb = coatOf(b, level);
        return fa != null && fb != null && sameSauce(fa, fb);
    }

    /** A potion laced into {@code from} goes with it into {@code to}; the first one in stays, as when pouring a bottle. */
    private static void laced(ItemStack to, ItemStack from) {
        var lacing = from.get(FDataComponents.LACING.get());
        if (lacing != null && !to.has(FDataComponents.LACING.get()))
            to.set(FDataComponents.LACING.get(), lacing);
    }

    private static int pieces(GearBuild build) {
        return DishBake.foods(build).stream().mapToInt(Fill::count).sum();
    }

    /** A hot piece warms the dish it is laid on, a piece among as many as lie there; a sauce counts for its share of one. */
    private static void warm(ItemStack out, ItemStack base, int pieces, ItemStack food, float weight, Level level) {
        if (!ItemHeat.tracked(base, level) && !ItemHeat.tracked(food, level))
            return;
        ItemHeat.set(out, new Tu((ItemHeat.get(base, level).value() * pieces + ItemHeat.get(food, level).value() * weight) / (pieces + weight)), level);
    }

    /** State words that must match exactly for two pieces to be the same food; the rest (its water, its cook) may differ a little. */
    private static boolean exact(String key) {
        return key.equals(DishBake.CUT) || key.equals(DishBake.EVENNESS) || key.equals(DishBake.SHARE) || key.equals(DishBake.KNEAD) || key.equals(DishBake.SERVING);
    }

    /** Whether two foods are alike enough to lie as one food with a number: the same thing cut and cooked the same way, within a twentieth. */
    private static boolean alike(Fill a, Fill b) {
        if (!a.part().equals(b.part()) || !a.variant().equals(b.variant()) || !a.materials().equals(b.materials()) || !a.form().equals(b.form())
                || !a.state().keySet().equals(b.state().keySet()))
            return false;
        for (Map.Entry<String, Float> e : a.state().entrySet()) {
            float gap = Math.abs(e.getValue() - b.state().get(e.getKey()));
            if (gap > (exact(e.getKey()) ? 0f : e.getKey().equals("env") ? 5f : 0.05f))
                return false;
        }
        return true;
    }

    /** {@code add} joined to the pieces of {@code to}: the mean of their states, the worst of what is dangerous. */
    private static Fill merged(Fill to, Fill add) {
        Map<String, Float> state = new HashMap<>();
        to.state().forEach((key, v) -> {
            float w = add.state().get(key);
            state.put(key, key.equals("pathogen") || key.equals("toxin") || key.equals("rot") || key.equals("charred") ? Math.max(v, w) : (v * to.count() + w) / (to.count() + 1));
        });
        return to.withState(state).withCount(to.count() + 1);
    }

    /**
     * The topmost piece a knife can lift, taken off {@code base}: a liquid and a seasoning stay where they are. Null when there is none. A dish
     * with nothing left on it but seasoning is its bare container again. Server side.
     */
    public static Taken takeOff(ItemStack base, Level level) {
        GearData data = GearData.on(level);
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        if (DishBake.buildOf(base) == null)
            return null;
        GearBuild build = aged(DishBake.buildOf(base), base, data, materials);
        List<Fill> foods = new ArrayList<>(DishBake.foods(build));
        for (int i = foods.size() - 1; i >= 0; i--) {
            Fill f = foods.get(i);
            ItemStack piece = piece(f, level, materials);
            if (piece.isEmpty())
                continue;
            if (f.count() > 1)
                foods.set(i, f.withCount(f.count() - 1));
            else
                foods.remove(i);
            // Sauce stays in a bowl; off a plate it goes with the last food it was on.
            boolean bowl = DishBake.holdsLiquid(containerOf(build, data), data);
            boolean any = foods.stream().anyMatch(p -> materials.containsKey(p.material()) && !DishBake.pinch(materials.get(p.material())) && (bowl || !isCoat(p, materials)));
            GearBuild left = build.with(DishBake.FOOD, foods);
            HostDish host = base.get(FDataComponents.HOST_DISH.get());
            boolean gone = !any && host != null && host.bare(); // it came on nothing, so nothing is left under it
            ItemStack rest = any ? bake(left, base, data, materials) : gone ? ItemStack.EMPTY : bare(left, level);
            if (rest.isEmpty() && !gone)
                return null;
            if (ItemHeat.tracked(base, level)) {
                ItemHeat.set(piece, ItemHeat.get(base, level), level);
                if (!any && !gone)
                    ItemHeat.clear(rest);
            }
            if (!any)
                laced(piece, base);
            return new Taken(rest, piece);
        }
        return null;
    }

    /** One of a food fill as the item it was laid from, with its state, cut, knead and shape; empty for what cannot be lifted out (a liquid, a dry or poured seasoning). */
    private static ItemStack piece(Fill f, Level level, Map<ResourceLocation, Material> materials) {
        Material m = materials.get(f.material());
        if (m == null || DishBake.liquid(m) || DishBake.pinch(m))
            return ItemStack.EMPTY;
        ItemStack out = item(f, m, level);
        // Honey went in out of its bottle and the bottle was given back, so there is none to lift out.
        return remainder(out).isEmpty() ? out : ItemStack.EMPTY;
    }

    private static ItemStack item(Fill f, Material m, Level level) {
        var item = m.item(f.material(), f.form()).orElse(null);
        if (item == null)
            return ItemStack.EMPTY;
        ItemStack out = new ItemStack(item);
        float share = f.state(DishBake.SHARE, 1f);
        if (f.state(DishBake.CUT, 0f) > 0f) {
            out = new ItemStack(FItems.FOOD_SLICE.get());
            out.set(FDataComponents.FOOD_CUT.get(), new FoodCut(item, Math.max(1, Math.round(1f / share)), Math.round(f.state(DishBake.CUT, 1f)), Math.round(f.state(DishBake.EVENNESS, 0f))));
        }
        if (f.state().containsKey(DishBake.KNEAD))
            out.set(FDataComponents.FOOD_KNEAD.get(), new FoodKnead(Math.round(f.state(DishBake.KNEAD, 0f))));
        if (!f.variant().isEmpty())
            out.set(FDataComponents.FOOD_SHAPE.get(), f.variant());
        for (String key : f.state().keySet())
            if (key.startsWith(DishBake.METHOD))
                out.set(FDataComponents.FOOD_METHOD.get(), key.substring(DishBake.METHOD.length()));
        if (m.get(MaterialFacets.FOOD).isPresent()) {
            FoodState s = DishBake.stateOf(f, m.get(MaterialFacets.FOOD).get());
            // Stamped in the same buckets as a fresh food, so pieces taken off together stack.
            FoodState stamped = new FoodState(s.cook(), s.moisture(), s.pathogen(), s.toxin(), s.charred(), s.rot(),
                    FoodClock.now(level) / ProcessTuning.FOOD_STAMP_BUCKET * ProcessTuning.FOOD_STAMP_BUCKET, s.tempTu(), s.smoke(), s.salt());
            out.set(FDataComponents.FOOD_STATE.get(), stamped);
            ItemStack made = out;
            Cooking.find(level, out).ifPresent(entry -> Cooking.apply(made, entry, stamped));
        }
        return out;
    }

    /** What is left in the hand once a food is out of what it came in: a stew's bowl, a honey bottle's glass. */
    public static ItemStack remainder(ItemStack food) {
        FoodProperties eaten = food.get(DataComponents.FOOD);
        return eaten != null && eaten.usingConvertsTo().isPresent() ? eaten.usingConvertsTo().get().copy() : food.getCraftingRemainingItem();
    }

    /** The empty container of a dish build as the item it was: a bowl as its part, a dough as the dough. */
    private static ItemStack bare(GearBuild build, Level level) {
        GearData data = GearData.on(level);
        Fill f = containerOf(build, data);
        Material m = ClientMaterials.on(level).get(f.material());
        if (!DishBake.shell(f, data)) {
            // A dough in its part's first shape, or a sheet that rolls, is the plain item: it stacks with one nobody shaped.
            boolean plain = rolls(f, data, ClientMaterials.on(level)) || f.variant().equals(data.parts().get(f.part()).variants().stream().findFirst().map(GearPart.Variant::name).orElse(""));
            return m == null ? ItemStack.EMPTY : item(plain ? shaped(f, "") : f, m, level);
        }
        List<ItemStack> back = ToolDesigns.items(f, ClientMaterials.on(level), f.count());
        return back.isEmpty() ? ItemStack.EMPTY : back.get(0);
    }

    /** The shaped container (bowl, plate, skewer) a dish was built on, which is left when it is eaten; empty for a dough one, which is eaten with it. */
    public static ItemStack leftBehind(ItemStack dish, Level level) {
        GearBuild build = DishBake.buildOf(dish);
        HostDish host = dish.get(FDataComponents.HOST_DISH.get());
        return build == null || host != null && host.bare() || !DishBake.shell(containerOf(build, GearData.on(level)), GearData.on(level)) ? ItemStack.EMPTY : bare(build, level);
    }

    /** The flatbread of {@code dish} rolled up over its filling, or laid flat again; empty for a dish that does not roll or has nothing in it. Server side. */
    public static ItemStack roll(ItemStack dish, Level level) {
        GearData data = GearData.on(level);
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        GearBuild build = DishBake.buildOf(dish);
        if (build == null || !rolls(containerOf(build, data), data, materials))
            return ItemStack.EMPTY;
        GearBuild now = aged(build, dish, data, materials);
        Fill container = containerOf(now, data);
        return bake(now.with(data.dishes().get(now.type()).primary(), List.of(shaped(container, container.variant().equals("roll") ? "flat" : "roll"))), dish, data, materials);
    }

    /** The kinds of food in a dish, one for each piece laid, its dough included: what a Recipe Card is checked against. */
    public static List<Material.Kind> kinds(ItemStack dish, Level level) {
        GearBuild build = DishBake.buildOf(dish);
        List<Material.Kind> out = new ArrayList<>();
        if (build == null)
            return out;
        GearData data = GearData.on(level);
        for (Fill f : build.fills()) {
            Material m = ClientMaterials.on(level).get(f.material());
            if (m != null && m.kind().isPresent() && !(f.equals(containerOf(build, data)) && DishBake.shell(f, data)))
                for (int i = 0; i < f.count(); i++)
                    out.add(m.kind().get());
        }
        return out;
    }
}

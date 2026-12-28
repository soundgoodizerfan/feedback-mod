// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The cooking ladder ({@code docs/specs/feedback_food_spec.md} 4.3-4.5): heat applied to whatever food is
 * in a vessel, and what that does to hunger, saturation and the hazards when it is eaten.
 *
 * <p>A vessel does not know what it is cooking. It calls {@link #tick} on any stack whose item is a
 * form of a material with a {@code food} block; the stack's {@link FoodState} moves, and when it is
 * done the item becomes the material's {@code cooked} form. Hunger and saturation of the done state
 * are the vanilla figures, read off that item; state scales them, and what is left of the pathogen
 * and toxin becomes {@code Hunger} and {@code Poison} when eaten, so nothing new enters the
 * player's meters.
 *
 * <p>One temperature for the whole item; its material's {@code mass} sets how fast it cooks and dries
 * through (food spec 3), so a thick cut wants low and slow.
 */
public final class Cooking {

    /**
     * Where an item sits: its material's food block, the item it cooks into, and the item it becomes once dried through
     * (the file's {@code dried} form: a rotten hide-flesh dries to leather; absent, it stays the same food, only drier).
     *
     * @param jerky the item is another mod's dried cut of the food ({@code accepts.dried}): it starts dry, its germs dead and its toxin
     *              still in it, and its own hunger is already a dried food's.
     */
    public record Entry(Material.Food food, Tu charTemperature, Optional<Item> cooked, boolean kneadable, List<Material.Trait> traits, String material,
                        Optional<Item> dried, boolean jerky) {
        public Entry(Material.Food food, Tu charTemperature, Optional<Item> cooked, boolean kneadable, List<Material.Trait> traits, String material,
                     Optional<Item> dried) {
            this(food, charTemperature, cooked, kneadable, traits, material, dried, false);
        }

        public Entry(Material.Food food, Tu charTemperature, Optional<Item> cooked) {
            this(food, charTemperature, cooked, false, List.of(), "", Optional.empty());
        }
    }

    public enum Doneness { RAW, DONE, DRIED, CHARRED }

    private static Map<Item, Entry> serverIndex = Map.of();
    private static int serverGeneration = -1;
    private static Map<Item, Entry> clientIndex = Map.of();
    private static Map<ResourceLocation, Material> clientSource;

    private Cooking() {
    }

    public static Optional<Entry> find(Level level, ItemStack stack) {
        Map<Item, Entry> index;
        if (level.isClientSide) {
            Map<ResourceLocation, Material> source = ClientMaterials.get();
            if (source != clientSource) {
                clientIndex = index(source);
                clientSource = source;
            }
            index = clientIndex;
        } else {
            if (serverGeneration != MaterialTable.generation()) {
                serverIndex = index(MaterialTable.get().materials());
                serverGeneration = MaterialTable.generation();
            }
            index = serverIndex;
        }
        Entry entry = index.get(FoodCut.food(stack));
        return entry != null ? Optional.of(entry) : foreign(level, FoodCut.whole(stack));
    }

    private static final Map<Item, Entry> FOREIGN = new java.util.concurrent.ConcurrentHashMap<>();

    /** Drop the cached foreign figures: they read the perks, which a reload changes. */
    static void forgetForeign() {
        FOREIGN.clear();
    }

    /** The share of a perk's strength per unit chance of the effect that names it, matching the vanilla foods' own figures (golden carrot 0.08). */
    private static final float FOREIGN_PERK = 0.08f;

    /**
     * A food another mod added: any item with the food component, or tagged as a fruit, vegetable, raw meat or grain ({@code c:foods/*}), that is neither
     * ours nor vanilla's (both have materials) is a perishable, its figures taken from its nutrition; the tags give it a fruit's sugar and vitamins, a vegetable's
     * vitamins or a meat's protein. A heartier food (more nutrition) is denser and drier, a sweeter one (higher
     * saturation modifier) carries more fat; its cooked form is what its smoking, campfire or smelting recipe makes; an effect its component carries is read as the perks that grant that effect, at {@code FOREIGN_PERK} times its chance, so it keeps, spoils, feeds and does what its effects say. Cached
     * per item; read from the stack's component so the figures follow whatever that mod gave it. Taken from no mod's code.
     */
    private static Optional<Entry> foreign(Level level, ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        boolean tagged = isTagged(stack);
        Optional<Item> cooked = cookedByRecipe(level, stack);
        if (food == null && !tagged && cooked.isEmpty())
            return Optional.empty();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id.getNamespace().equals(io.github.soundgoodizerfan.feedback.Feedback.MOD_ID) || id.getNamespace().equals("minecraft") && cooked.isEmpty())
            return Optional.empty();
        return Optional.of(FOREIGN.computeIfAbsent(stack.getItem(), item -> {
            int nutrition = food == null ? 2 : food.nutrition();
            float saturation = food == null ? 0.3f : food.saturation();
            float moisture = Mth.clamp(0.8f - nutrition * 0.04f, 0.25f, 0.8f);
            float fat = Mth.clamp(saturation * 0.1f, 0f, 0.5f);
            Map<String, Float> compounds = new java.util.HashMap<>();
            if (stack.is(FRUIT))
                compounds.put("sugar", 0.1f);
            if (stack.is(FRUIT) || stack.is(VEGETABLE))
                compounds.put("vitamin", 0.06f);
            if (stack.is(MEAT))
                compounds.put("protein", 0.12f);
            Map<String, Float> perks = new java.util.HashMap<>();
            if (food != null)
                for (FoodProperties.PossibleEffect effect : food.effects())
                    effect.effect().getEffect().unwrapKey().ifPresent(key -> FoodPerk.get().granting(key.location())
                            .forEach(perk -> perks.merge(perk, effect.probability() * FOREIGN_PERK, Float::sum)));
            return new Entry(new Material.Food(moisture, 0f, 0f, Optional.empty(), fat, 0.2f, Map.copyOf(compounds), Map.copyOf(perks), 1f, 1f, Optional.empty(), Optional.empty(),
                    Optional.empty(), Optional.empty(), 1f), FTuning.FOOD_CHAR_TU, cooked);
        }));
    }

    private static net.minecraft.world.item.crafting.RecipeManager recipesSeen;

    /**
     * The food a smelting, smoking or campfire recipe turns {@code stack} into, when that output is itself a food (it carries the food component): the
     * recipe's result is the entry's cooked form, so a modded raw food cooks, dries, chars and spoils on the ladder like ours. Smelting, smoking and
     * campfire are one path here, not three rows; the recipe's own time and heat figures are not read, the food's water and the pot's heat set the cook.
     */
    private static Optional<Item> cookedByRecipe(Level level, ItemStack stack) {
        var manager = level.getRecipeManager();
        if (manager != recipesSeen) {
            FOREIGN.clear();
            recipesSeen = manager;
        }
        var input = new net.minecraft.world.item.crafting.SingleRecipeInput(stack);
        for (var type : List.of(net.minecraft.world.item.crafting.RecipeType.SMOKING, net.minecraft.world.item.crafting.RecipeType.CAMPFIRE_COOKING,
                net.minecraft.world.item.crafting.RecipeType.SMELTING)) {
            var found = manager.getRecipeFor(type, input, level);
            if (found.isPresent()) {
                ItemStack result = found.get().value().getResultItem(level.registryAccess());
                if (!result.isEmpty() && result.has(DataComponents.FOOD) && result.getItem() != stack.getItem())
                    return Optional.of(result.getItem());
            }
        }
        return Optional.empty();
    }

    /** The common food tags another mod puts on what it adds ({@code c:foods/*}): what a pot or a skillet takes by what the thing is, not by an id. */
    private static final net.minecraft.tags.TagKey<Item> FRUIT = tag("foods/fruit"), VEGETABLE = tag("foods/vegetable"),
            MEAT = tag("foods/raw_meat"), GRAIN = tag("foods/grain");

    private static net.minecraft.tags.TagKey<Item> tag(String path) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Whether a food-tagged item with no food component of its own still counts as an ingredient. */
    private static boolean isTagged(ItemStack stack) {
        return stack.is(FRUIT) || stack.is(VEGETABLE) || stack.is(MEAT) || stack.is(GRAIN);
    }

    /**
     * As {@link #find}, and a dish too: a stack carrying {@link DishFigures} and a {@link FoodState} is a food whose
     * water is the dish's baked blend. Machines that cook or pot food keep {@link #find}; the ones that keep, dry and
     * eat it (ice box, rack, eating, tooltip) ask this.
     */
    public static Optional<Entry> findPerishable(Level level, ItemStack stack) {
        DishFigures figures = stack.get(FDataComponents.DISH_FIGURES.get());
        return figures != null && stack.has(FDataComponents.FOOD_STATE.get()) ? Optional.of(dishEntry(figures)) : find(level, stack);
    }

    /**
     * As {@link #find}, and a dish that is cooked whole in a vessel (a type with {@code bakes}: a pie): it heats as one food
     * on its own state, and {@link #tick} bakes it through when its cook reaches 1. Any other dish is not cookable.
     */
    public static Optional<Entry> findCookable(Level level, ItemStack stack) {
        DishFigures figures = stack.get(FDataComponents.DISH_FIGURES.get());
        if (figures == null)
            return find(level, stack);
        var design = io.github.soundgoodizerfan.feedback.modular.prep.DishBake.buildOf(stack);
        var type = design == null ? null : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().dishes().get(design.type());
        return type != null && io.github.soundgoodizerfan.feedback.modular.prep.DishBake.bakes(type) && stack.has(FDataComponents.FOOD_STATE.get()) ? Optional.of(dishEntry(figures)) : Optional.empty();
    }

    /** The synthetic entry of a dish: no cooked form and nothing authored but the water it was baked at. */
    public static Entry dishEntry(DishFigures figures) {
        return new Entry(new Material.Food(figures.moisture(), 0f, 0f, Optional.empty(), 0f, 0f, Map.of(), Map.of(), 1f, 1f, Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), 1f), FTuning.FOOD_CHAR_TU, Optional.empty());
    }

    private static Map<Item, Entry> index(Map<ResourceLocation, Material> materials) {
        Map<Item, Entry> out = new HashMap<>();
        for (Map.Entry<ResourceLocation, Material> me : materials.entrySet()) {
            Material material = me.getValue();
            if (material.get(MaterialFacets.FOOD).isEmpty())
                continue;
            Material.Food food = material.get(MaterialFacets.FOOD).get();
            Tu burns = food.charTemperature().or(material.thermal()::oxidationTemperature).orElse(FTuning.FOOD_CHAR_TU);
            Optional<Item> cooked = Optional.ofNullable(material.forms().get("cooked")).flatMap(BuiltInRegistries.ITEM::getOptional);
            Optional<Item> dried = Optional.ofNullable(material.forms().get("dried")).flatMap(BuiltInRegistries.ITEM::getOptional);
            Entry entry = new Entry(food, burns, cooked, material.traits().contains(Material.Trait.KNEADABLE), material.traits(), me.getKey().getPath(), dried);
            // Only the forms named in the file: a food's items already exist, nothing is generated for it.
            // Only the edible forms: a material with a food block may also have a block or tool form (honey has a block).
            material.forms().forEach((form, id) -> {
                if (form.equals("raw") || form.equals("cooked"))
                    BuiltInRegistries.ITEM.getOptional(id).ifPresent(item -> out.put(item, entry));
            });
            Entry jerky = new Entry(food, burns, Optional.empty(), false, entry.traits(), entry.material(), Optional.empty(), true);
            material.acceptedStacks("dried").forEach(stack -> {
                if (stack.has(DataComponents.FOOD))
                    out.putIfAbsent(stack.getItem(), jerky);
            });
            // A block or cylinder generated for a foodstuff cooks, dries, chars and rots as its material does; it has no cooked item of its own,
            // so the cook is a state of the same item.
            Entry whole = new Entry(food, burns, Optional.empty(), entry.kneadable(), entry.traits(), entry.material(), entry.dried());
            for (String form : material.generated(io.github.soundgoodizerfan.feedback.registry.FormItems.types()))
                BuiltInRegistries.ITEM.getOptional(io.github.soundgoodizerfan.feedback.registry.FormItems.itemId(me.getKey(), form))
                        .ifPresent(item -> out.putIfAbsent(item, whole));
        }
        return out;
    }

    /** The stack's state, or the fresh raw state of its material. */
    public static FoodState state(ItemStack stack, Entry entry) {
        FoodState state = stack.get(FDataComponents.FOOD_STATE.get());
        if (state == null && entry.jerky())
            return new FoodState(0f, entry.food().moisture() * ProcessTuning.JERKY_MOISTURE, 0f, entry.food().toxin(), 0f, 0f, 0L, ThermalTuning.AMBIENT_TU.value(), 0f, 0f);
        return state != null ? state
                : new FoodState(0f, entry.food().moisture(), entry.food().pathogen(), entry.food().toxin(), 0f, 0f, 0L, ThermalTuning.AMBIENT_TU.value(), 0f, 0f);
    }

    private static boolean ragged(ItemStack stack) {
        FoodCut cut = FoodCut.of(stack);
        return cut != null && cut.ragged();
    }

    /** How much faster than whole this stack cooks. */
    public static float cutHeat(ItemStack stack, Entry entry) {
        return cutHeat(stack) / entry.food().mass();
    }

    /** As {@link #cutHeat(ItemStack, Entry)} without the food's own mass. */
    public static float cutHeat(ItemStack stack) {
        // A slice has its share of the whole's mass to heat through; mincing opens the surface further.
        return (FoodCut.levelOf(stack) == FoodCut.MINCED ? 1f + ProcessTuning.CUT_HEAT_MINCED : 1f) / FoodCut.share(stack);
    }

    /** How much faster than whole this stack dries: as it cooks, but a covered dish slower and a sealed one not at all. A lid holds water in, never heat out. */
    public static float cutDry(ItemStack stack, Entry entry) {
        DishFigures dish = stack.get(FDataComponents.DISH_FIGURES.get());
        return cutHeat(stack, entry) * (dish == null ? 1f : DishFigures.sealScale(dish.seal()));
    }

    /** A fresh state of this food, stamped now (quantised so stacks stamped within a minute still merge). */
    public static FoodState fresh(Entry entry, Level level) {
        FoodState s = state(ItemStack.EMPTY, entry);
        return new FoodState(s.cook(), s.moisture(), s.pathogen(), s.toxin(), 0f, 0f,
                FoodClock.now(level) / ProcessTuning.FOOD_STAMP_BUCKET * ProcessTuning.FOOD_STAMP_BUCKET, AmbientTable.at(level).value(), 0f, 0f);
    }

    /**
     * The state as it is now, spoilage advanced across the time since its stamp (the lazy clock, food
     * spec 4.2): nothing is ticked, so a food in a chest, a pocket or an unloaded chunk spoils correctly.
     * Rot runs at a rate set by the food's own temperature (the mean of then ({@link FoodState#tempTu}) and now; cold stops it): a chilled or frozen
     * item is read from its {@link ItemHeat} stamp, which warms back toward the room at the item's cooling rate; any other item sits in {@code surroundTu}
     * and by how wet the food is, and raises the pathogen, then the toxin. Never mutates; the caller
     * decides whether to write it back.
     */
    public static FoodState current(ItemStack stack, Entry entry, Level level, float surroundTu) {
        float tempNow = ItemHeat.isChilled(stack, level) ? ItemHeat.get(stack, level).value() : surroundTu;
        FoodState s = state(stack, entry);
        long now = FoodClock.now(level);
        if (s.stamp() <= 0L || now <= s.stamp())
            return s.stamp() <= 0L ? new FoodState(s.cook(), s.moisture(), s.pathogen(), s.toxin(), s.charred(), s.rot(), now, tempNow, s.smoke(), s.salt()) : s;
        float temp = Mth.clamp((s.tempTu() + tempNow) * 0.5f / ThermalTuning.AMBIENT_TU.value(), 0f, 1.5f);
        float wet = Mth.clamp(s.moisture() / Math.max(0.05f, entry.food().moisture()), 0f, 1f);
        // A cut food has more surface open to the air, so it spoils faster.
        float cutRot = 1f + ProcessTuning.CUT_ROT_PER_LEVEL * FoodCut.levelOf(stack);
        // The smoke coat wears off across the gap, so its shield is the mean of then and now; salt stays.
        long gap = now - s.stamp();
        float smoke = Math.max(0f, s.smoke() - gap * ProcessTuning.SMOKE_DECAY_PER_TICK);
        float shield = (1f - ProcessTuning.SMOKE_ROT_SHIELD * (s.smoke() + smoke) * 0.5f) * (1f - ProcessTuning.SALT_ROT_SHIELD * s.salt());
        // A sealed container (a jar's lid) keeps the air out: nothing grows in it.
        DishFigures dish = stack.get(FDataComponents.DISH_FIGURES.get());
        float sealed = dish != null && dish.seal() >= 2 ? 0f : 1f;
        float rot = Math.min(1f, s.rot() + gap / (ProcessTuning.FOOD_ROT_TICKS * entry.food().shelf()) * temp * wet * cutRot * shield * sealed * io.github.soundgoodizerfan.feedback.modular.attunement.FoodKinds.rotShare(stack));
        // Only the rot gained across the gap adds pathogen: a floor at rot * share would put back what heat killed, every tick.
        float pathogen = Math.min(1f, s.pathogen() + (rot - s.rot()) * FTuning.FOOD_ROT_PATHOGEN);
        float toxin = rot > ProcessTuning.FOOD_ROT_TOXIC_AT
                ? Math.max(s.toxin(), (rot - ProcessTuning.FOOD_ROT_TOXIC_AT) / (1f - ProcessTuning.FOOD_ROT_TOXIC_AT) * ProcessTuning.FOOD_ROT_TOXIN)
                : s.toxin();
        return new FoodState(s.cook(), s.moisture(), pathogen, toxin, s.charred(), rot, now, tempNow, smoke, s.salt());
    }

    /**
     * Bring this stack's spoilage up to now while its holder keeps it at {@code heldTu} (a box, a shelf, the room), stamping it if it never was, and write it back.
     * A holder colder than the room chills the item itself first ({@link ItemHeat#setWorked}); it warms back by its own cooling rate once it is taken out.
     */
    public static void settle(ItemStack stack, Level level, float heldTu) {
        findPerishable(level, stack).ifPresent(entry -> {
            if (heldTu < AmbientTable.at(level).value() - ItemHeat.COLD_EPS)
                ItemHeat.setWorked(stack, new io.github.soundgoodizerfan.feedback.core.unit.Tu(heldTu), level);
            FoodState now = current(stack, entry, level, heldTu);
            stack.set(FDataComponents.FOOD_STATE.get(), now);
            apply(stack, entry, now);
        });
    }

    /**
     * Frozen solid: the stack's own temperature is at or under {@link ProcessTuning#FROZEN_AT}. It thaws as the stack warms back toward the room at its
     * cooling rate ({@link ItemHeat#get}), so nothing is ticked and nothing else is stored.
     */
    public static boolean frozen(ItemStack stack, Level level) {
        return ItemHeat.isChilled(stack, level) && ItemHeat.get(stack, level).value() <= ProcessTuning.FROZEN_AT.value();
    }

    /** 0 fresh, 1 going off, 2 rotten. */
    public static int spoilage(FoodState state) {
        return state.rot() >= ProcessTuning.FOOD_ROT_TOXIC_AT ? 2 : state.rot() >= ProcessTuning.FOOD_ROT_GOING_OFF ? 1 : 0;
    }

    /** A piece lifted off the heat by {@code player}: done through and not yet charred is the sweet spot, and earns the advancement. */
    public static void served(net.minecraft.world.entity.player.Player player, Level level, ItemStack piece) {
        if (piece.isEmpty())
            return;
        find(level, piece).ifPresent(entry -> {
            FoodState state = state(piece, entry);
            if (doneness(entry, state) == Doneness.DONE && state.charred() <= 0.02f)
                io.github.soundgoodizerfan.feedback.core.EventTrigger.fire(player, "progress/food/just_right");
        });
    }

    public static Doneness doneness(Entry entry, FoodState state) {
        if (state.charred() >= 1f)
            return Doneness.CHARRED;
        if (state.moisture() < entry.food().moisture() * ProcessTuning.FOOD_DRIED_FRACTION)
            return Doneness.DRIED;
        return state.cook() < 1f ? Doneness.RAW : Doneness.DONE;
    }

    /**
     * One tick of {@code temperature} on this stack. Returns the stack to put back: the same one,
     * or its cooked form once it is done. Rewrites the eating figures every second and whenever the
     * item swaps, since the swap changes the base they scale from.
     */
    public static ItemStack tick(ItemStack stack, Entry entry, Tu temperature, Level level) {
        return tick(stack, entry, temperature, 0f, level);
    }

    /** As {@link #tick(ItemStack, Entry, Tu, Level)}, in a vessel that lays down {@code smoke} (its kind's figure) while the food cooks. */
    public static ItemStack tick(ItemStack stack, Entry entry, Tu temperature, float vesselSmoke, Level level) {
        return tick(stack, entry, temperature, vesselSmoke, level, "");
    }

    /** As above, cooked by {@code method} (what the heat source does to food: fried, boiled, baked, roasted); it is kept on the food while it cooks through. */
    public static ItemStack tick(ItemStack stack, Entry entry, Tu temperature, float vesselSmoke, Level level, String method) {
        float t = temperature.value();
        float ambient = AmbientTable.at(level).value();
        FoodState before = current(stack, entry, level, ambient);
        // Small pieces have less to heat through and more surface to dry from.
        float cutHeat = cutHeat(stack, entry);
        float cook = before.cook();
        float pathogen = before.pathogen();
        if (t > FTuning.FOOD_COOK_TU.value()) {
            float speed = Math.min(1f, (t - FTuning.FOOD_COOK_TU.value())
                    / (FTuning.FOOD_COOK_FULL_TU.value() - FTuning.FOOD_COOK_TU.value()));
            if (cook < 1f)
                cook = Math.min(1f, cook + speed * cutHeat / FTuning.FOOD_COOK_TICKS);
            pathogen *= 1f - speed * ProcessTuning.FOOD_KILL_PER_TICK;
            // A ragged cut's thick middle stays underdone, so some of what was live in it survives the heat.
            if (ragged(stack))
                pathogen = Math.max(pathogen, Math.min(entry.food().pathogen(), FTuning.CUT_RAGGED_PATHOGEN_FLOOR));
        }
        float moisture = before.moisture();
        if (t > ProcessTuning.FOOD_EVAPORATION_TU.value())
            moisture = Math.max(0f, moisture - (t - ProcessTuning.FOOD_EVAPORATION_TU.value()) * ProcessTuning.FOOD_DRYING_PER_TU_TICK * cutDry(stack, entry));
        float charred = before.charred();
        if (t > entry.charTemperature().value())
            charred = Math.min(1f, charred + (t - entry.charTemperature().value()) * FTuning.FOOD_CHAR_PER_TU_TICK);

        // Smoke coats food that is cooking and not yet burning; past char it is only soot.
        float smoke = before.smoke();
        if (vesselSmoke > 0f && t > FTuning.FOOD_COOK_TU.value() && t < entry.charTemperature().value())
            smoke = Math.min(1f, smoke + vesselSmoke * ProcessTuning.SMOKE_DEPOSIT_PER_TICK);

        FoodState after = new FoodState(cook, moisture, pathogen, before.toxin(), charred, before.rot(), FoodClock.now(level), ambient, smoke, before.salt());
        boolean done = before.cook() < 1f && cook >= 1f && entry.cooked().isPresent() && FoodCut.food(stack) != entry.cooked().get();
        // A pie cooked through: baked again from its cooked parts, which writes its state and eating figures itself.
        if (before.cook() < 1f && cook >= 1f && stack.has(FDataComponents.DISH_FIGURES.get())) {
            stack.set(FDataComponents.FOOD_STATE.get(), after);
            ModularStacks.bakeThrough(stack, after);
            return stack;
        }
        // Too hot or too long: the food is its overrun form now, with no food state left.
        if (FoodCut.of(stack) == null && overrun(entry, after))
            return new ItemStack(entry.dried().get(), stack.getCount());
        ItemStack out = done ? FoodCut.become(stack, entry.cooked().get()) : stack;
        out.set(FDataComponents.FOOD_STATE.get(), after);
        if (!method.isEmpty() && t > FTuning.FOOD_COOK_TU.value() && before.cook() < 1f)
            out.set(FDataComponents.FOOD_METHOD.get(), method);
        if (done || level.getGameTime() % 20 == 0 || doneness(entry, before) != doneness(entry, after))
            apply(out, entry, after);
        return out;
    }

    /**
     * {@code ticks} of {@code temperature} on a stack nothing holds ({@link LooseCooking}): the state moves as {@link #tick} moves it, with no
     * smoke or method, and the item is left what it is.
     */
    static void warm(ItemStack stack, Entry entry, Tu temperature, float ticks, Level level) {
        float t = temperature.value();
        float ambient = AmbientTable.at(level).value();
        FoodState before = current(stack, entry, level, ambient);
        float cutHeat = cutHeat(stack, entry);
        float cook = before.cook();
        float pathogen = before.pathogen();
        if (t > FTuning.FOOD_COOK_TU.value()) {
            float speed = Math.min(1f, (t - FTuning.FOOD_COOK_TU.value())
                    / (FTuning.FOOD_COOK_FULL_TU.value() - FTuning.FOOD_COOK_TU.value()));
            if (cook < 1f)
                cook = Math.min(1f, cook + speed * cutHeat * ticks / FTuning.FOOD_COOK_TICKS);
            pathogen *= (float) Math.pow(1f - speed * ProcessTuning.FOOD_KILL_PER_TICK, ticks);
            if (ragged(stack))
                pathogen = Math.max(pathogen, Math.min(entry.food().pathogen(), FTuning.CUT_RAGGED_PATHOGEN_FLOOR));
        }
        float moisture = before.moisture();
        if (t > ProcessTuning.FOOD_EVAPORATION_TU.value())
            moisture = Math.max(0f, moisture - (t - ProcessTuning.FOOD_EVAPORATION_TU.value()) * ProcessTuning.FOOD_DRYING_PER_TU_TICK * cutDry(stack, entry) * ticks);
        float charred = before.charred();
        if (t > entry.charTemperature().value())
            charred = Math.min(1f, charred + (t - entry.charTemperature().value()) * FTuning.FOOD_CHAR_PER_TU_TICK * ticks);
        FoodState after = new FoodState(cook, moisture, pathogen, before.toxin(), charred, before.rot(), FoodClock.now(level), ambient,
                before.smoke(), before.salt());
        stack.set(FDataComponents.FOOD_STATE.get(), after);
        if (before.cook() < 1f && cook >= 1f && stack.has(FDataComponents.DISH_FIGURES.get()))
            ModularStacks.bakeThrough(stack, after);
        else
            apply(stack, entry, after);
    }

    /** Stamp the eating figures this state gives onto the stack, over its item's default. */
    public static void apply(ItemStack stack, Entry entry, FoodState state) {
        DishFigures dish = stack.get(FDataComponents.DISH_FIGURES.get());
        if (dish != null) {
            applyDish(stack, dish, state);
            FoodNames.stamp(stack, entry, state);
            return;
        }
        FoodProperties base = FoodCut.food(stack).components().get(DataComponents.FOOD);
        if (base == null)
            return;
        // A sausage or a block of meat stays the same item when it is done, so its cooked figures are looked up.
        if (state.cook() >= 1f)
            base = io.github.soundgoodizerfan.feedback.registry.FormItems.cooked(FoodCut.food(stack)).orElse(base);
        float share = FoodCut.share(stack);
        float scale = switch (doneness(entry, state)) {
            case DRIED -> entry.jerky() ? 1f : FTuning.FOOD_DRIED_SCALE;
            case CHARRED -> FTuning.FOOD_CHARRED_SCALE;
            default -> 1f;
        } * (1f - state.rot() * ProcessTuning.FOOD_ROT_NUTRITION_LOSS) * kneaded(stack, entry) * share;
        // Hunger is a whole number: a loose slice rounds down (the epsilon keeps a sixth of six a one), a dish adds up the exact shares.
        int hunger = share < 1f ? (int) (base.nutrition() * scale + 1e-3f) : Math.round(base.nutrition() * scale);
        List<FoodProperties.PossibleEffect> hazards = hazards(state.pathogen() / tolerance(state, entry, "pathogen"),
                state.toxin() / tolerance(state, entry, "toxin"), state.charred());
        // A slice holds its share of what is live in the whole, so its risk is that share too.
        if (share < 1f)
            hazards = hazards.stream().map(e -> new FoodProperties.PossibleEffect(e.effectSupplier(), e.probability() * share)).toList();
        stack.set(DataComponents.FOOD, new FoodProperties(hunger, base.saturation() * scale, base.canAlwaysEat(),
                Math.max(ProcessTuning.SLICE_EAT_SECONDS_MIN, base.eatSeconds() * share), base.usingConvertsTo(), hazards));
        FoodNames.stamp(stack, entry, state);
    }

    /**
     * A dish's eating figures: its baked ones, less what rot has taken and what drying has cost, with the hazards of the
     * pathogen and toxin it carries now. Char is not scaled here: the parts' own char is already in the baked figures.
     */
    private static void applyDish(ItemStack stack, DishFigures dish, FoodState state) {
        io.github.soundgoodizerfan.feedback.item.Meal meal = stack.get(FDataComponents.MEAL.get());
        Map<String, Float> actives = meal == null ? Map.of() : meal.compounds();
        float pathogenTol = tolerance(state.salt(), actives, "pathogen");
        float toxinTol = tolerance(state.salt(), actives, "toxin");
        float scale = (state.moisture() < dish.moisture() * ProcessTuning.FOOD_DRIED_FRACTION ? FTuning.FOOD_DRIED_SCALE : 1f)
                * (1f - state.rot() * ProcessTuning.FOOD_ROT_NUTRITION_LOSS);
        stack.set(DataComponents.FOOD, new FoodProperties(Math.max(1, Math.round(dish.hunger() * scale)), dish.saturation() * scale,
                false, dish.eatSeconds(), Optional.empty(), hazards(state.pathogen() / pathogenTol, state.toxin() / toxinTol, state.charred())));
        if (meal != null)
            stack.set(FDataComponents.MEAL.get(), new io.github.soundgoodizerfan.feedback.item.Meal(meal.dish(), state.pathogen() / pathogenTol,
                    meal.compounds(), meal.fat(), meal.fibre(), meal.ingredients(), meal.sauce(), meal.thick()));
    }

    /** How the knead scales a dough's loaf: its class, or the unskilled floor for dough nobody kneaded; 1 for food that is not kneaded. */
    private static float kneaded(ItemStack stack, Entry entry) {
        if (!entry.kneadable())
            return 1f;
        FoodKnead knead = stack.get(FDataComponents.FOOD_KNEAD.get());
        return knead == null ? FTuning.KNEAD_UNKNEADED_SCALE : knead.scale();
    }

    /** What a food's hazard concentrations are divided by: salted food tolerates more. */
    public static float tolerance(float salt) {
        return 1f + ProcessTuning.SALT_TOLERANCE * salt;
    }

    /** As {@link #tolerance(float)}, with the meal's perks: a purge or tolerance perk (garlic, kelp) moves it for that {@code hazard}. */
    public static float tolerance(float salt, Map<String, Float> actives, String hazard) {
        return FoodPerk.get().tolerance(salt, actives, hazard);
    }

    /** As above for a single food: a dried one tolerates more too, since water is what the live organism and the toxic juices travel in. */
    public static float tolerance(FoodState state, Entry entry, String hazard) {
        float dry = Math.max(0f, Math.min(1f, 1f - state.moisture() / Math.max(entry.food().moisture(), 1e-3f)));
        return tolerance(state.salt(), entry.food().actives(), hazard) * (1f + ProcessTuning.DRY_TOLERANCE * dry);
    }

    /** Dried to the bone: a food whose file names a {@code dried} form has become that thing (rotten flesh overrun is a leathery hide strip). */
    public static boolean overrun(Entry entry, FoodState state) {
        return entry.dried().isPresent() && state.moisture() < entry.food().moisture() * ProcessTuning.FOOD_LEATHER_FRACTION;
    }

    /** One food salted: its salt at 1 and the water the salt drew out gone. The item count is the caller's. */
    public static FoodState salted(FoodState s) {
        return new FoodState(s.cook(), Math.max(0f, s.moisture() - ProcessTuning.SALT_DRAW), s.pathogen(), s.toxin(), s.charred(), s.rot(),
                s.stamp(), s.tempTu(), s.smoke(), 1f);
    }

    /** What eating this much live organism, stable toxin and char does: Hunger, Poison and Nausea, by concentration over a tolerance. */
    public static List<FoodProperties.PossibleEffect> hazards(float pathogen, float toxin, float charred) {
        List<FoodProperties.PossibleEffect> effects = new java.util.ArrayList<>();
        if (pathogen > FTuning.FOOD_HAZARD_TOLERANCE)
            effects.add(new FoodProperties.PossibleEffect(() -> new MobEffectInstance(MobEffects.HUNGER, 600), Math.min(1f, pathogen)));
        if (toxin > FTuning.FOOD_HAZARD_TOLERANCE)
            effects.add(new FoodProperties.PossibleEffect(() -> new MobEffectInstance(MobEffects.POISON, 100), Math.min(1f, toxin)));
        if (charred >= 1f)
            effects.add(new FoodProperties.PossibleEffect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5f));
        return effects;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.stockpot;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepWork;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import io.github.soundgoodizerfan.feedback.process.Cookware;


import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * A pot that cooks a batch (food spec 5). It holds one mixture, not a list of dishes: water and
 * ingredients are summed into totals (energy, toxin, pathogen, cook progress, volume), the way a
 * real pot blends them, and it never matches a recipe. The pot applies one physical operation, heat.
 *
 * <ul>
 * <li><b>Boiling pins it.</b> While there is water the pot sits at {@link FTuning#POT_BOIL_TU} however
 * hot the fire is, and the fire only boils the water away faster. Low and slow is the safe way to
 * cook; a hard fire boils it dry, and a dry pot climbs to the fire's heat and scorches.</li>
 * <li><b>Toxin is a concentration</b> ({@code toxinMass / volume}): water and clean food dilute it, boiling
 * down concentrates it. Heat does not touch it. Pathogen is killed as the batch cooks through.</li>
 * <li><b>Servings follow volume.</b> Water carries no energy, so a thin pot has many weak servings.</li>
 * </ul>
 *
 * shortcut: nothing is caught up across an unloaded chunk (the pot just waits), and the dish word
 * is one of three classes (broth, stew, sauce) plus scorched; refine when a dish list is wanted.
 */
public class StockpotBlockEntity extends BlockEntity implements io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody {

    /** What a food with no hunger of its own (sugar, a raw egg) brings into the pot. */
    private static final FoodProperties NO_NUTRITION = new FoodProperties(0, 0f, false, 1.6f, Optional.empty(), java.util.List.of());

    private float temperature = ThermalTuning.AMBIENT_TU.value();
    private float water, solid;
    // Solids that have broken down (minced, powdered), foods that break down as the batch cooks, small starchy grains that do likewise, the starchy part of what broke down, and the water the foods carry.
    private float pulp, juicy, grain, starch, foodWater;
    // Sum of food mass x volume; over solid it is the mean mass of what is in, which sets how fast the batch cooks.
    private float massSum;
    private float rawNutrition, cookedNutrition, rawSaturation, cookedSaturation;
    private float toxinMass, pathogenMass, cook, charred, fatMass, fibreMass;
    private float mixed, scum, folded, stir;
    // Salt in the mixture (from salted food) as a mass; saltItems is the crust a sea-water boil-dry left, boiled the water gone since the last dry.
    private float saltMass, smokeMass, saltItems, boiled;
    private long stirTick, skimTick;
    // Raw foods added since the batch was last done: what its cook is credited with. Not saved; a reload mid-cook loses only the credit.
    private int uncredited;
    private final java.util.Map<String, Float> compoundMass = new java.util.HashMap<>();
    // Mass added per food material path, so a serving can be named from what went in.
    private final java.util.Map<String, Float> ingredientMass = new java.util.HashMap<>();
    // The fat a spoon can still lift: an animal's as one mass, a minced plant's per oil (material path); tallowOwed is lifted animal fat not yet a whole Tallow.
    private float animalFat, tallowOwed;
    private final java.util.Map<String, Float> plantFat = new java.util.HashMap<>();
    // A potion poured in (spec 7): the dose each serving carries; null when none.
    private io.github.soundgoodizerfan.feedback.potion.Lacing lacing;
    // What the pot is made of (rides on the item as MadeOf); null counts as wrought iron.
    private @Nullable ResourceLocation material;
    private Cookware.@Nullable Fit fit;
    private int syncKey;
    private long syncTick;
    private long lastSleepTick;

    // What the client draws, quantised: filled from the update tag, and from the real state on the server.
    private float shownWater, shownCook, shownCharred, shownScum, shownMixed, shownTemp;
    private int shownItems;
    private boolean shownStir, shownFood;
    private @Nullable ResourceLocation shownMaterial;

    public StockpotBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.STOCKPOT.get(), pos, state);
    }

    public float volume() {
        return water + solid;
    }

    public int servings() {
        return volume() <= 0f ? 0 : Math.max(1, Math.round(volume() / VesselTuning.POT_SERVING_MB));
    }

    public float cook() {
        return cook;
    }

    /** The mB of solids that are broken down now: what was minced or powdered, and what the cook has softened. */
    private float broken() {
        return pulp + (juicy + grain) * cook;
    }

    /** Whether what the pot would ladle now is a sauce: thick from solids that broke down, not from whole foods crowding the pot (that is a stew). */
    public boolean sauce() {
        return charred < 0.5f && solid > 0f && broken() >= solid * VesselTuning.POT_SAUCE_BROKEN && hold() >= VesselTuning.POT_SAUCE_HOLD;
    }

    /** How well the mixture clings, 0 runny to 1 solid: broken solids and starch against the whole volume. */
    public float hold() {
        float v = volume();
        return v <= 0f ? 0f : Mth.clamp((broken() + VesselTuning.POT_STARCH_POWER * (starch + grain) * cook) / v, 0f, 1f);
    }

    public float charred() {
        return charred;
    }

    public float scum() {
        return scum;
    }

    public float mixed() {
        return mixed;
    }

    public float temperature() {
        return temperature;
    }

    public float water() {
        return water;
    }

    /** A spoon is stirring at this strength (1 is the reference spoon; a bigger bowl is more); it holds for half a second, then lapses. */
    public void stir(float strength) {
        stir = Mth.clamp(strength, 0f, 2f);
        stirTick = level == null ? 0L : level.getGameTime();
    }

    /** A skim with no hand to give to (a villager's): scum only. */
    public boolean skim(float scale) {
        return skim(scale, null, null);
    }

    /**
     * Lift scum off the surface, {@code scale} times the reference amount; once the scum is off the same tap lifts the fat that has floated up:
     * an animal's as Tallow into {@code player}'s hand or inventory, a plant's straight into a sauce bottle in the hand that is not {@code spoon}.
     * A skim a moment after the last does nothing. Returns whether anything came off.
     */
    public boolean skim(float scale, @Nullable Player player, @Nullable InteractionHand spoon) {
        long now = level == null ? 0L : level.getGameTime();
        if (now - skimTick < 5L)
            return false;
        if (scum <= 0f)
            return player != null && spoon != null && skimFat(scale, player, spoon, now);
        skimTick = now;
        scum = Math.max(0f, scum - VesselTuning.POT_SKIM_AMOUNT * scale);
        level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_STEP, SoundSource.BLOCKS, 0.6f, 1.2f);
        changed();
        return true;
    }

    /** Whether fat has floated up to be lifted: it floats as the batch cooks, and only over water. */
    public boolean fatFloating() {
        return water > 0f && floating() >= VesselTuning.POT_FAT_LEAST;
    }

    private float floating() {
        float plant = 0f;
        for (float m : plantFat.values())
            plant += m;
        return (animalFat + plant) * cook;
    }

    private boolean skimFat(float scale, Player player, InteractionHand spoon, long now) {
        if (!fatFloating())
            return false;
        skimTick = now;
        float budget = VesselTuning.POT_FAT_SKIM_AMOUNT * scale, took = 0f;
        boolean gave = false, needsBottle = false;
        float up = animalFat * cook;
        if (up >= VesselTuning.POT_FAT_LEAST) {
            took = Math.min(budget, up);
            animalFat -= took;
            fatMass = Math.max(0f, fatMass - took);
            tallowOwed += took;
            float whole = VesselTuning.POT_ITEM_MB * VesselTuning.POT_TALLOW_SHARE;
            while (tallowOwed >= whole) {
                tallowOwed -= whole;
                net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(FItems.TALLOW.get()));
                gave = true;
            }
        }
        budget -= took;
        InteractionHand other = spoon == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack bottle = player.getItemInHand(other);
        for (var oil : plantFat.entrySet()) {
            float rising = oil.getValue() * cook;
            if (budget <= 0f || rising < VesselTuning.POT_FAT_LEAST)
                continue;
            float room = bottle.getItem() instanceof io.github.soundgoodizerfan.feedback.item.SauceBottleItem ? io.github.soundgoodizerfan.feedback.item.SauceBottleItem.oilRoom(level, bottle, oil.getKey()) : 0f;
            float lift = Math.min(Math.min(budget, rising), room * VesselTuning.POT_SERVING_MB);
            if (lift <= 0f) {
                needsBottle = true;
                continue;
            }
            io.github.soundgoodizerfan.feedback.item.SauceBottleItem.pourOil(player, other, bottle, oil.getKey(), lift / VesselTuning.POT_SERVING_MB);
            oil.setValue(oil.getValue() - lift);
            fatMass = Math.max(0f, fatMass - lift);
            gave = true;
            break;
        }
        if (needsBottle && !gave && player instanceof net.minecraft.server.level.ServerPlayer sp)
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(sp, net.minecraft.network.chat.Component.translatable("feedback.stockpot.oil_needs_bottle"),
                    io.github.soundgoodizerfan.feedback.process.ProcessTuning.BITE_HUD_TICKS);
        if (gave || took > 0f) {
            level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_STEP, SoundSource.BLOCKS, 0.6f, 1.2f);
            changed();
        }
        return gave;
    }

    public boolean stirring() {
        return level != null && level.getGameTime() - stirTick <= 10L && stir > 0f;
    }

    /** What the empty pot is as a body: a mass from its material and how much fire it takes in. */
    private Cookware.Fit fit() {
        if (fit == null)
            fit = Cookware.fit(material, MachineTuning.POT_RELAX_PER_TICK);
        return fit;
    }

    @Override
    public Tu getTemperature() {
        return new Tu(temperature);
    }

    @Override
    public void setTemperature(Tu tu) {
        temperature = tu.value();
    }

    /** The shell's mass plus what it holds: the contents weigh in by volume, so a full pot warms slowly and cold water drags it down. */
    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.ThermalMass getThermalMass() {
        return Cookware.loaded(fit(), io.github.soundgoodizerfan.feedback.core.thermal.Contents.water(volume()).workPerTu());
    }

    public int items() {
        return Math.round(solid / VesselTuning.POT_ITEM_MB);
    }

    /** Add water, up to what the pot takes; returns whether any went in. */
    public boolean addWater(float mb) {
        if (water + mb > VesselTuning.POT_MAX_WATER_MB)
            return false;
        io.github.soundgoodizerfan.feedback.process.VillagerLoad.clear(this, 0); // a pot added to is the adder's; the village cook marks theirs after
        // Water is not food: it dilutes but leaves the cook progress alone.
        mix(mb, true);
        water += mb;
        changed();
        return true;
    }

    /** Add one food to the mixture. Returns whether it fit. */
    public boolean addFood(ItemStack food, Cooking.Entry entry) {
        if (items() >= VesselTuning.POT_MAX_ITEMS)
            return false;
        io.github.soundgoodizerfan.feedback.process.VillagerLoad.clear(this, 0);
        float share = FoodCut.share(food);
        float vol = VesselTuning.POT_ITEM_MB * share;
        // A slice's own hunger is rounded down for eating; the pot takes the whole food's figures and the slice's share of them.
        FoodProperties held = share == 1f && food.has(DataComponents.FOOD) ? food.get(DataComponents.FOOD) : FoodCut.food(food).components().get(DataComponents.FOOD);
        Material what = Material.find(ClientMaterials.on(level), FoodCut.whole(food)).map(Material.Located::material).orElse(null);
        // Sugar, flour or a raw egg feeds nothing by itself but a dish takes it: it joins the pot at no nutrition.
        if (held == null) {
            if (what == null || !DishBake.edible(what) && entry.cooked().isEmpty())
                return false;
            held = NO_NUTRITION;
        }
        FoodProperties done = entry.cooked().map(i -> i.components().get(DataComponents.FOOD)).orElse(held);
        if (done == null || FoodCut.food(food) == entry.cooked().orElse(null))
            done = held;
        var state = Cooking.current(food, entry, level, AmbientTable.at(level, worldPosition).value());
        if (state.cook() < 1f)
            uncredited++;
        float total = volume();
        cook = total + vol <= 0f ? 0f : (cook * total + state.cook() * vol) / (total + vol);
        rawNutrition += held.nutrition() * share;
        cookedNutrition += done.nutrition() * share;
        rawSaturation += held.saturation() * share;
        cookedSaturation += done.saturation() * share;
        toxinMass += state.toxin() * vol;
        saltMass += state.salt() * vol;
        smokeMass += state.smoke() * vol;
        // The load a raw item carries; how cooked the blend is decides how much of it is left.
        pathogenMass += Math.max(entry.food().pathogen(), state.rot() * FTuning.FOOD_ROT_PATHOGEN) * vol;
        mix(vol, false);
        fatMass += entry.food().fat() * vol;
        renderFat(what, entry.food(), FoodCut.levelOf(food), vol);
        fibreMass += entry.food().fibre() * vol;
        entry.food().actives().forEach((name, strength) -> compoundMass.merge(name, strength * vol, Float::sum));
        if (!entry.material().isEmpty())
            ingredientMass.merge(entry.material(), vol, Float::sum);
        massSum += entry.food().mass() * vol;
        foodWater += state.moisture() * vol;
        if (what != null)
            breakDown(what, FoodCut.levelOf(food), vol);
        solid += vol;
        changed();
        return true;
    }

    /** Notes the fat of a food a spoon can lift: an animal's always, a plant's only once minced and only where a press would give its oil. Only {@link VesselTuning#POT_FAT_SKIMMABLE} of it ever comes off. */
    private void renderFat(@Nullable Material m, Material.Food food, int cut, float vol) {
        float lift = food.fat() * vol * VesselTuning.POT_FAT_SKIMMABLE;
        if (m == null || lift <= 0f)
            return;
        // An egg is animal too, and has no fat to render.
        if (m.kind().orElse(null) == Material.Kind.ANIMAL && !m.traits().contains(Material.Trait.ENRICHING))
            animalFat += lift;
        else if (cut == FoodCut.MINCED && food.press().isPresent())
            plantFat.merge(food.press().get().fluid().getPath(), lift, Float::sum);
    }

    /**
     * Sort a food's volume by how it breaks down: minced or powdered at once, a pulpy food and a small starchy grain as the batch cooks, anything
     * else stays in chunks. A powder here is a granular stuff (sugar): by {@link PrepWork#powder} alone every raw meat would count.
     */
    private void breakDown(Material m, int cut, float vol) {
        boolean starchy = m.traits().contains(Material.Trait.STARCHY);
        boolean granular = m.kind().orElse(null) == Material.Kind.GRANULAR && PrepWork.powder(m);
        if (cut == FoodCut.MINCED || granular || PrepWork.runs(m)) {
            pulp += vol;
            if (starchy)
                starch += vol;
        } else if (m.traits().contains(Material.Trait.PULPY))
            juicy += vol;
        else if (starchy && cut == 0 && m.kind().orElse(null) == Material.Kind.GRAIN)
            grain += vol;
    }

    /**
     * Shake a pinch of salt (or any seasoning with a food block) straight into the pot: it adds no volume and no hunger, only its salt
     * and its perks, as much as one salted food would. Returns whether it went in.
     */
    public boolean addPinch(Cooking.Entry entry) {
        if (volume() <= 0f)
            return false;
        io.github.soundgoodizerfan.feedback.process.VillagerLoad.clear(this, 0);
        saltMass += VesselTuning.POT_ITEM_MB;
        entry.food().actives().forEach((name, strength) -> compoundMass.merge(name, strength * VesselTuning.POT_ITEM_MB, Float::sum));
        changed();
        return true;
    }

    /** Something at room temperature joins the pot: the heat is shared by mass, and over water the pot cannot be hotter than boiling. */
    private void mix(float mb, boolean isWater) {
        float mass = getThermalMass().workPerTu();
        float added = io.github.soundgoodizerfan.feedback.core.thermal.Contents.water(mb).workPerTu();
        temperature = (temperature * mass + AmbientTable.at(level, worldPosition).value() * added) / (mass + added);
        if (isWater || water > 0f)
            temperature = Math.min(temperature, FTuning.POT_BOIL_TU.value());
    }

    /** Pour a potion bottle in: its effect and taste are shared over the servings the pot holds now. False if the pot is empty, already laced, or the potion cannot be drunk. */
    public boolean lace(io.github.soundgoodizerfan.feedback.potion.PotionState potion) {
        if (level == null || servings() == 0 || lacing != null)
            return false;
        var made = io.github.soundgoodizerfan.feedback.potion.Lacing.of(potion, level, servings());
        if (made.isEmpty())
            return false;
        io.github.soundgoodizerfan.feedback.process.VillagerLoad.clear(this, 0);
        lacing = made.get();
        changed();
        return true;
    }

    /** Ladle one serving into {@code bowl} (left as it is; the caller spends it), or empty if the pot is. The bowl comes back once the meal is eaten. */
    public ItemStack ladle(ItemStack bowl) {
        return serve(bowl, true);
    }

    /** The serving {@link #ladle} would give, with the pot left as it is: a bottle looks before it takes. */
    public ItemStack peek(ItemStack bowl) {
        return serve(bowl, false);
    }

    private ItemStack serve(ItemStack bowl, boolean take) {
        int n = servings();
        if (n == 0)
            return ItemStack.EMPTY;
        float v = volume();
        float scale = 1f - charred * (1f - FTuning.FOOD_CHARRED_SCALE);
        // An unmixed pot has let its solids settle: the first ladle of several is thin and what stays behind is richer. The last takes all.
        float share = n == 1 ? 1f : (1f - VesselTuning.POT_SETTLE * (1f - mixed)) / n;
        float nutrition = (rawNutrition + (cookedNutrition - rawNutrition) * cook) * VesselTuning.POT_STEW_BONUS * scale * share;
        float saturation = (rawSaturation + (cookedSaturation - rawSaturation) * cook) * VesselTuning.POT_STEW_BONUS * scale * share;
        float hold = hold();
        boolean sauce = sauce();
        // A sauce of chile and sugar feeds nobody and is still worth having.
        if (!sauce && Math.round(nutrition) < 1 && saturation <= 0f)
            return ItemStack.EMPTY;
        // A salted pot tolerates more of both, as a salted food does.
        java.util.Map<String, Float> doses = new java.util.HashMap<>();
        compoundMass.forEach((name, mass) -> doses.put(name, mass / v));
        float toxin = toxinMass / v / Cooking.tolerance(Math.min(1f, saltMass / v), doses, "toxin");
        float pathogen = (pathogenMass * (1f - cook) / v + (scum + folded) * VesselTuning.POT_SCUM_HAZARD) / Cooking.tolerance(Math.min(1f, saltMass / v), doses, "pathogen");
        String dish = charred >= 0.5f ? "scorched" : sauce ? "sauce" : solid / v < VesselTuning.POT_BROTH_SOLIDS ? "broth" : "stew";
        ItemStack meal = new ItemStack(FItems.MEAL.get());
        java.util.Map<String, Float> shares = new java.util.HashMap<>();
        float seen = 0f;
        for (float m : ingredientMass.values())
            seen += m;
        float whole = seen;
        if (whole > 0f)
            ingredientMass.forEach((name, mass) -> shares.put(name, mass / whole));
        // A stew that clings as well as a sauce does lies on food too.
        boolean thick = dish.equals("stew") && hold >= VesselTuning.POT_SAUCE_HOLD;
        Optional<Meal.Sauce> figures = sauce || thick ? Optional.of(new Meal.Sauce(Mth.clamp((water + foodWater) / v, 0f, 1f), hold, 0f, Math.min(1f, saltMass / v), 0f, 0f, cook, solid <= 0f ? 0f : Math.min(1f, smokeMass / solid))) : Optional.empty();
        meal.set(FDataComponents.MEAL.get(), new Meal(dish, pathogen, doses, fatMass / v, fibreMass / v, shares, thick ? Optional.empty() : figures, thick ? figures : Optional.empty()));
        if (lacing != null) {
            meal.set(FDataComponents.LACING.get(), lacing);
            if (take && n == 1)
                lacing = null;
        }
        meal.set(DataComponents.FOOD, new FoodProperties(Math.max(1, Math.round(nutrition)), saturation, false, 1.6f,
                Optional.of(io.github.soundgoodizerfan.feedback.modular.item.ModularConvert.convert(bowl.copyWithCount(1))), Cooking.hazards(pathogen, toxin, charred)));
        io.github.soundgoodizerfan.feedback.process.FoodNames.sauce(meal);
        if (!take)
            return meal;
        float keep = (n - 1f) / n;
        water *= keep;
        solid *= keep;
        pulp *= keep;
        juicy *= keep;
        grain *= keep;
        starch *= keep;
        foodWater *= keep;
        massSum *= keep;
        rawNutrition *= 1f - share;
        cookedNutrition *= 1f - share;
        rawSaturation *= 1f - share;
        cookedSaturation *= 1f - share;
        toxinMass *= keep;
        saltMass *= keep;
        smokeMass *= keep;
        pathogenMass *= keep;
        fatMass *= keep;
        fibreMass *= keep;
        scum *= keep;
        folded *= keep;
        animalFat *= keep;
        plantFat.replaceAll((k, m) -> m * keep);
        compoundMass.replaceAll((k, m) -> m * keep);
        ingredientMass.replaceAll((k, m) -> m * keep);
        if (n == 1)
            empty();
        changed();
        return meal;
    }

    /** A pot of water and no food: a salted dish can be soaked in it. */
    public boolean soakable() {
        return water > 0f && solid <= 0f;
    }

    /**
     * Soak a salted dish in the water: salt moves until dish and pot sit at the same strength, the dish's share of the pot's salt mass moving with it.
     * A big pot of plain water leaches a dish nearly bare, a brine barely at all. The dish stays in the player's hand; nothing is consumed.
     * Returns whether any salt moved.
     */
    public boolean soak(ItemStack dish, net.minecraft.world.level.Level level) {
        var entry = Cooking.findPerishable(level, dish);
        if (entry.isEmpty() || !soakable())
            return false;
        FoodState s = Cooking.current(dish, entry.get(), level, io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level, worldPosition).value());
        float mb = VesselTuning.POT_ITEM_MB * dish.getCount();
        float level2 = (saltMass + s.salt() * mb) / (volume() + mb);
        float give = s.salt() - level2;
        if (give <= 0.001f)
            return false;
        saltMass += give * mb;
        FoodState now = new FoodState(s.cook(), s.moisture(), s.pathogen(), s.toxin(), s.charred(), s.rot(), s.stamp(), s.tempTu(), s.smoke(), level2);
        dish.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.FOOD_STATE.get(), now);
        Cooking.apply(dish, entry.get(), now);
        changed();
        return true;
    }

    /** The salt a sea-water boil-dry left, whole items only; none while there is water over it. */
    public int takeSalt() {
        if (water > 0f)
            return 0;
        int n = (int) saltItems;
        saltItems -= n;
        if (n > 0)
            changed();
        return n;
    }

    public void empty() {
        io.github.soundgoodizerfan.feedback.process.VillagerLoad.clear(this, 0);
        uncredited = 0;
        water = solid = pulp = juicy = grain = starch = foodWater = massSum = rawNutrition = cookedNutrition = rawSaturation = cookedSaturation = toxinMass = pathogenMass = saltMass = smokeMass = boiled = cook = charred = fatMass = fibreMass = mixed = scum = folded = animalFat = 0f;
        plantFat.clear();
        compoundMass.clear();
        ingredientMass.clear();
        lacing = null;
        changed();
    }

    /** An act changed the contents: save and tell the client now. */
    private void changed() {
        setChanged();
        sync(true);
    }

    /** The material the pot is made of, wrought iron if it was made of none; read by the induction stove. */
    public ResourceLocation vesselMaterial() {
        return material == null ? VesselTuning.POT_MATERIAL : material;
    }

    public void tickServer() {
        if (level == null)
            return;
        float fire = HeatSource.at(level, worldPosition).value();
        float target = water > 0f ? Math.min(fire, FTuning.POT_BOIL_TU.value()) : fire;
        target = Math.max(target, AmbientTable.at(level, worldPosition).value());
        if (volume() <= 0f) {
            // An empty pot sleeps: a slow check settles its heat over the ticks it skipped.
            long now = level.getGameTime();
            if ((now + worldPosition.asLong()) % 20L != 0L)
                return;
            long gap = Math.max(1L, now - lastSleepTick);
            lastSleepTick = now;
            Heat.relax(this, new Tu(target), AmbientTable.at(level, worldPosition), true, gap, fit().contact());
            sync(false);
            return;
        }
        lastSleepTick = level.getGameTime();
        Heat.tick(this, new Tu(target), AmbientTable.at(level, worldPosition), true, fit().contact());
        // Stirring keeps the bottom from scorching and mixes the pot; it lapses half a second after the last input.
        float stirNow = level.getGameTime() - stirTick <= 10L ? stir : 0f;
        mixed = Mth.clamp(mixed + stirNow * VesselTuning.POT_MIX_PER_TICK - VesselTuning.POT_MIX_DECAY_PER_TICK, 0f, 1f);
        if (water > 0f && fire > VesselTuning.POT_SCORCH_FIRE_TU.value())
            charred = Mth.clamp(charred + (fire - VesselTuning.POT_SCORCH_FIRE_TU.value()) * VesselTuning.POT_SCORCH_PER_TU_TICK * (1f - mixed), 0f, 1f);
        // Raw load cooking off rises as scum; stirring it in before it is skimmed folds it into the body for good.
        if (temperature > FTuning.FOOD_COOK_TU.value() && cook < 1f && pathogenMass > 0f) {
            float speed = Math.min(1f, (temperature - FTuning.FOOD_COOK_TU.value())
                    / (FTuning.FOOD_COOK_FULL_TU.value() - FTuning.FOOD_COOK_TU.value()));
            scum = Math.min(1f, scum + pathogenMass * (1f - cook) / volume() * speed * VesselTuning.POT_SCUM_YIELD);
        }
        float fold = Math.min(scum, stirNow * VesselTuning.POT_FOLD_PER_TICK);
        scum -= fold;
        folded += fold;
        if (water > 0f && fire > FTuning.POT_BOIL_TU.value()) {
            float gone = Math.min(water, (fire - FTuning.POT_BOIL_TU.value()) * VesselTuning.POT_EVAPORATION_MB_PER_TU_TICK);
            water -= gone;
            boiled += gone;
            // Sea water is the brine: only a pot by the sea leaves salt when it boils dry.
            if (water <= 0f) {
                if (level.getBiome(worldPosition).is(BiomeTags.IS_OCEAN) || level.getBiome(worldPosition).is(BiomeTags.IS_BEACH))
                    saltItems += boiled / VesselTuning.SALT_MB_PER_ITEM;
                boiled = 0f;
            }
        }
        if (temperature > FTuning.FOOD_COOK_TU.value() && cook < 1f) {
            float speed = Math.min(1f, (temperature - FTuning.FOOD_COOK_TU.value())
                    / (FTuning.FOOD_COOK_FULL_TU.value() - FTuning.FOOD_COOK_TU.value()));
            cook = Math.min(1f, cook + speed * (1f + VesselTuning.POT_STIR_COOK_BONUS * mixed) / (FTuning.FOOD_COOK_TICKS * (solid > 0f ? massSum / solid : 1f)));
            if (cook >= 1f && uncredited > 0) {
                io.github.soundgoodizerfan.feedback.process.CookCredit.done(this, new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.MEAL.get()), uncredited, "boiled");
                uncredited = 0;
            }
        }
        if (temperature > FTuning.FOOD_CHAR_TU.value())
            charred = Mth.clamp(charred + (temperature - FTuning.FOOD_CHAR_TU.value()) * FTuning.FOOD_CHAR_PER_TU_TICK, 0f, 1f);
        if (level.getGameTime() % 10 == 0) {
            if (stirNow > 0f)
                level.playSound(null, worldPosition, SoundEvents.PLAYER_SWIM, SoundSource.BLOCKS, 0.3f, 0.7f + 0.2f * stirNow);
            setChanged();
            sync(false);
        }
        if (level.getGameTime() % 20 == 0 && water > 0f && temperature >= FTuning.POT_BOIL_TU.value() - 5f)
            level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.25f, 0.8f);
        if (level instanceof ServerLevel server && level.getGameTime() % 10 == 0) {
            double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 1.0, z = worldPosition.getZ() + 0.5;
            if (charred > 0.02f)
                server.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 2, 0.15, 0.05, 0.15, 0.01);
            else if (temperature >= FTuning.POT_BOIL_TU.value() - 5f && water > 0f)
                server.sendParticles(ParticleTypes.CLOUD, x, y, z, 1, 0.15, 0.05, 0.15, 0.01);
        }
    }

    // --- sync: quantised, only when it changes, at most every 10 ticks unless an act forces it ---

    private void refreshShown() {
        shownWater = Math.round(Mth.clamp(water / VesselTuning.POT_MAX_WATER_MB, 0f, 1f) * 20f) / 20f;
        shownItems = items();
        shownCook = Math.round(cook * 20f) / 20f;
        shownCharred = Math.round(charred * 20f) / 20f;
        shownScum = Math.round(scum * 20f) / 20f;
        shownMixed = Math.round(mixed * 10f) / 10f;
        shownTemp = Math.round(temperature / 5f) * 5f;
        shownStir = stirring();
        shownFood = solid > 0f;
        shownMaterial = material;
    }

    private void sync(boolean force) {
        if (level == null || level.isClientSide)
            return;
        refreshShown();
        int key = Float.floatToIntBits(shownWater) * 31 + shownItems;
        key = key * 31 + Float.floatToIntBits(shownCook);
        key = key * 31 + Float.floatToIntBits(shownCharred);
        key = key * 31 + Float.floatToIntBits(shownScum);
        key = key * 31 + Float.floatToIntBits(shownMixed);
        key = key * 31 + Float.floatToIntBits(shownTemp) + (shownStir ? 1 : 0) + (shownFood ? 2 : 0);
        long now = level.getGameTime();
        if (key != syncKey && (force || now - syncTick >= 10L)) {
            syncKey = key;
            syncTick = now;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public float shownWater() {
        return shownWater;
    }

    public int shownItems() {
        return shownItems;
    }

    /** Whether there is any food in the water, however little: {@link #shownItems} rounds a thin pot down to none. */
    public boolean shownFood() {
        return shownFood;
    }

    public float shownCook() {
        return shownCook;
    }

    public float shownCharred() {
        return shownCharred;
    }

    public float shownScum() {
        return shownScum;
    }

    public float shownMixed() {
        return shownMixed;
    }

    public float shownTemp() {
        return shownTemp;
    }

    public boolean shownStir() {
        return shownStir;
    }

    public @Nullable ResourceLocation shownMaterial() {
        return shownMaterial;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        refreshShown();
        CompoundTag show = new CompoundTag();
        show.putFloat("Water", shownWater);
        show.putInt("Items", shownItems);
        show.putFloat("Cook", shownCook);
        show.putFloat("Char", shownCharred);
        show.putFloat("Scum", shownScum);
        show.putFloat("Mixed", shownMixed);
        show.putFloat("Temp", shownTemp);
        show.putBoolean("Stir", shownStir);
        show.putBoolean("Food", shownFood);
        if (shownMaterial != null)
            show.putString("Mat", shownMaterial.toString());
        tag.put("Show", show);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        GearBuild.Fill made = input.get(FModular.FILL.get());
        if (made != null)
            material = made.material();
        fit = null;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (material != null)
            components.set(FModular.FILL.get(), GearBuild.Fill.stock(material, "plate", 5));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (material != null)
            tag.putString("Material", material.toString());
        tag.putFloat("Temperature", temperature);
        tag.putFloat("Water", water);
        tag.putFloat("Solid", solid);
        tag.putFloat("Pulp", pulp);
        tag.putFloat("Juicy", juicy);
        tag.putFloat("Grain", grain);
        tag.putFloat("Starch", starch);
        tag.putFloat("FoodWater", foodWater);
        tag.putFloat("MassSum", massSum);
        tag.putFloat("RawN", rawNutrition);
        tag.putFloat("CookedN", cookedNutrition);
        tag.putFloat("RawS", rawSaturation);
        tag.putFloat("CookedS", cookedSaturation);
        tag.putFloat("Toxin", toxinMass);
        tag.putFloat("SaltMass", saltMass);
        tag.putFloat("SmokeMass", smokeMass);
        tag.putFloat("SaltItems", saltItems);
        tag.putFloat("Boiled", boiled);
        tag.putFloat("Pathogen", pathogenMass);
        tag.putFloat("Cook", cook);
        tag.putFloat("Charred", charred);
        tag.putFloat("Mixed", mixed);
        tag.putFloat("Scum", scum);
        tag.putFloat("Folded", folded);
        tag.putFloat("Fat", fatMass);
        tag.putFloat("Fibre", fibreMass);
        tag.putFloat("AnimalFat", animalFat);
        tag.putFloat("TallowOwed", tallowOwed);
        CompoundTag oils = new CompoundTag();
        plantFat.forEach(oils::putFloat);
        tag.put("PlantFat", oils);
        CompoundTag doses = new CompoundTag();
        compoundMass.forEach(doses::putFloat);
        tag.put("Compounds", doses);
        CompoundTag ing = new CompoundTag();
        ingredientMass.forEach(ing::putFloat);
        tag.put("Ingredients", ing);
        if (lacing != null)
            io.github.soundgoodizerfan.feedback.potion.Lacing.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, lacing).result().ifPresent(t -> tag.put("Lacing", t));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Show", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag show = tag.getCompound("Show");
            shownWater = show.getFloat("Water");
            shownItems = show.getInt("Items");
            shownCook = show.getFloat("Cook");
            shownCharred = show.getFloat("Char");
            shownScum = show.getFloat("Scum");
            shownMixed = show.getFloat("Mixed");
            shownTemp = show.getFloat("Temp");
            shownStir = show.getBoolean("Stir");
            shownFood = show.getBoolean("Food");
            shownMaterial = show.contains("Mat") ? ResourceLocation.parse(show.getString("Mat")) : null;
            return;
        }
        material = tag.contains("Material") ? ResourceLocation.parse(tag.getString("Material")) : null;
        fit = null;
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        water = tag.getFloat("Water");
        solid = tag.getFloat("Solid");
        pulp = tag.getFloat("Pulp");
        juicy = tag.getFloat("Juicy");
        grain = tag.getFloat("Grain");
        starch = tag.getFloat("Starch");
        foodWater = tag.getFloat("FoodWater");
        massSum = tag.getFloat("MassSum");
        rawNutrition = tag.getFloat("RawN");
        cookedNutrition = tag.getFloat("CookedN");
        rawSaturation = tag.getFloat("RawS");
        cookedSaturation = tag.getFloat("CookedS");
        toxinMass = tag.getFloat("Toxin");
        saltMass = tag.getFloat("SaltMass");
        smokeMass = tag.getFloat("SmokeMass");
        saltItems = tag.getFloat("SaltItems");
        boiled = tag.getFloat("Boiled");
        pathogenMass = tag.getFloat("Pathogen");
        cook = tag.getFloat("Cook");
        charred = tag.getFloat("Charred");
        mixed = tag.getFloat("Mixed");
        scum = tag.getFloat("Scum");
        folded = tag.getFloat("Folded");
        fatMass = tag.getFloat("Fat");
        fibreMass = tag.getFloat("Fibre");
        animalFat = tag.getFloat("AnimalFat");
        tallowOwed = tag.getFloat("TallowOwed");
        plantFat.clear();
        CompoundTag oils = tag.getCompound("PlantFat");
        for (String key : oils.getAllKeys())
            plantFat.put(key, oils.getFloat(key));
        compoundMass.clear();
        CompoundTag doses = tag.getCompound("Compounds");
        for (String key : doses.getAllKeys())
            compoundMass.put(key, doses.getFloat(key));
        ingredientMass.clear();
        CompoundTag ing = tag.getCompound("Ingredients");
        for (String key : ing.getAllKeys())
            ingredientMass.put(key, ing.getFloat(key));
        lacing = tag.contains("Lacing") ? io.github.soundgoodizerfan.feedback.potion.Lacing.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.get("Lacing")).result().orElse(null) : null;
    }
}

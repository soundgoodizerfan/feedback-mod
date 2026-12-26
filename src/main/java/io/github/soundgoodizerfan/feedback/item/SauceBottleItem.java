// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.prep.Plating;
import io.github.soundgoodizerfan.feedback.net.HudReadoutPayload;
import io.github.soundgoodizerfan.feedback.potion.Lacing;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A glass bottle with a reed spout, made for sauce. Used on a stockpot it takes the sauce the pot would ladle; used empty on a placed dish that holds
 * only sauce it draws that up; held with sauce in it and aimed at a placed dish it pours while held, a quarter coat every
 * {@link ModularTuning#SAUCE_POUR_TICKS} ticks. The server times it; no payloads. A full one does not stack; once it is emptied it is an empty bottle again.
 */
public class SauceBottleItem extends Item {

    public SauceBottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        SauceBottle bottle = stack.get(FDataComponents.SAUCE_BOTTLE.get());
        return bottle == null ? super.getName(stack) : Component.translatable("item.feedback.sauce_bottle.of", bottle.sauce().getHoverName());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(FDataComponents.SAUCE_BOTTLE.get());
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        SauceBottle bottle = stack.get(FDataComponents.SAUCE_BOTTLE.get());
        return bottle == null ? 0 : Mth.clamp(Math.round(13f * bottle.servings() / ModularTuning.SAUCE_BOTTLE_SERVINGS), 1, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return FMLEnvironment.dist.isClient() ? io.github.soundgoodizerfan.feedback.client.item.ModularClient.sauceColour(stack) : 0xFFFFFF;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    /** The placed dish the player aims at, or null. */
    private static FeastBlockEntity dish(Player player, Level level) {
        HitResult hit = player.pick(FTuning.SKILLET_LIFT_REACH, 0f, false);
        return hit instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK
                && level.getBlockEntity(block.getBlockPos()) instanceof FeastBlockEntity feast ? feast : null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.has(FDataComponents.SAUCE_BOTTLE.get()) || dish(player, level) == null)
            return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        // A tap pours the first step.
        if (!level.isClientSide && player instanceof ServerPlayer sp)
            step(sp, stack);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (level.isClientSide || !(user instanceof ServerPlayer player))
            return;
        int held = getUseDuration(stack, user) - remaining;
        if (held > 0 && held % ModularTuning.SAUCE_POUR_TICKS == 0)
            step(player, stack);
    }

    /**
     * One pour step. The use is never stopped from here, even when the bottle runs dry or the dish refuses: with the button still down the game
     * would start a new one at once, and a bottle emptied into a bowl would draw it all up again.
     */
    public static void step(ServerPlayer player, ItemStack stack) {
        step(player, stack, dish(player, player.level()));
    }

    /** One pour step onto {@code feast}, for a hand that does not aim by looking (a robot's). */
    public static void step(ServerPlayer player, ItemStack stack, FeastBlockEntity feast) {
        SauceBottle bottle = stack.get(FDataComponents.SAUCE_BOTTLE.get());
        if (bottle == null || feast == null)
            return;
        float share = Math.min(ModularTuning.SAUCE_POUR_STEP, bottle.servings());
        // The last step pours what is left.
        if (bottle.servings() - share <= ModularTuning.SAUCE_LEAST)
            share = bottle.servings();
        if (!feast.pour(player, bottle.sauce(), share) || player.hasInfiniteMaterials())
            return;
        float left = bottle.servings() - share;
        if (left <= ModularTuning.SAUCE_LEAST)
            empty(stack);
        else
            stack.set(FDataComponents.SAUCE_BOTTLE.get(), new SauceBottle(bottle.sauce(), left));
    }

    /** {@code bottle} holding {@code servings} of {@code sauce}: it no longer stacks. */
    public static void fill(ItemStack bottle, ItemStack sauce, float servings) {
        bottle.set(FDataComponents.SAUCE_BOTTLE.get(), new SauceBottle(sauce, servings));
        bottle.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    /** {@code bottle} as a fresh empty one, stacking with the others. */
    public static void empty(ItemStack bottle) {
        bottle.remove(FDataComponents.SAUCE_BOTTLE.get());
        bottle.set(DataComponents.MAX_STACK_SIZE, bottle.getItem().components().get(DataComponents.MAX_STACK_SIZE));
    }

    /** One empty bottle out of {@code held} holding {@code servings} of {@code sauce}, put in the hand or the inventory. */
    public static void give(Player player, InteractionHand hand, ItemStack held, ItemStack sauce, float servings) {
        ItemStack filled = held.copyWithCount(1);
        fill(filled, sauce, servings);
        if (held.getCount() == 1)
            player.setItemInHand(hand, filled);
        else {
            held.shrink(1);
            ItemHandlerHelper.giveItemToPlayer(player, filled);
        }
    }

    /** One serving of the pure fat {@code oil} (a material path): no water, no hold, nothing but the fat, so a bottle of it names the oil. */
    public static ItemStack oilServing(String oil) {
        ItemStack meal = new ItemStack(FItems.MEAL.get());
        meal.set(FDataComponents.MEAL.get(), new Meal("sauce", 0f, java.util.Map.of(), 1f, 0f, java.util.Map.of(oil, 1f),
                Optional.of(new Meal.Sauce(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f))));
        meal.set(DataComponents.FOOD, new FoodProperties(1, VesselTuning.POT_OIL_SATURATION, false, 1.6f, Optional.empty(), java.util.List.of()));
        return meal;
    }

    /** The material path of {@code fluid} when a bottle takes it: a runny pure fat (no water in it, all fat). Null otherwise. */
    public static String oilOf(Level level, net.neoforged.neoforge.fluids.FluidStack fluid) {
        if (fluid.isEmpty())
            return null;
        ResourceLocation key = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid.getFluid());
        var material = ClientMaterials.on(level).get(key);
        var food = material == null ? java.util.Optional.<Material.Food>empty() : material.get(MaterialFacets.FOOD);
        return food.isPresent() && food.get().fat() >= 1f && food.get().moisture() <= 0f ? key.getPath() : null;
    }

    /** How many servings of {@code oil} the bottle in {@code held} has room for: a whole bottle when empty, what is left when it holds the same oil, none for another sauce. */
    public static float oilRoom(Level level, ItemStack held, String oil) {
        SauceBottle have = held.get(FDataComponents.SAUCE_BOTTLE.get());
        if (have == null)
            return ModularTuning.SAUCE_BOTTLE_SERVINGS;
        return Plating.sameSauce(have.sauce(), oilServing(oil), level) ? Math.max(0f, ModularTuning.SAUCE_BOTTLE_SERVINGS - have.servings()) : 0f;
    }

    /** Puts {@code servings} of {@code oil} into the bottle in {@code hand}; the caller checked {@link #oilRoom}. */
    public static void pourOil(Player player, InteractionHand hand, ItemStack held, String oil, float servings) {
        SauceBottle have = held.get(FDataComponents.SAUCE_BOTTLE.get());
        if (have == null)
            give(player, hand, held, oilServing(oil), servings);
        else
            held.set(FDataComponents.SAUCE_BOTTLE.get(), new SauceBottle(have.sauce(), have.servings() + servings));
    }

    private static void say(ServerPlayer player, String key) {
        HudReadoutPayload.send(player, Component.translatable("feedback.sauce_bottle." + key), ProcessTuning.BITE_HUD_TICKS);
    }

    /** Whether a sauce will not go through the neck. */
    public static boolean tooThick(ItemStack sauce) {
        Meal meal = sauce.get(FDataComponents.MEAL.get());
        return meal != null && meal.sauce().isPresent() && meal.sauce().get().hold() > VesselTuning.POT_DIP_HOLD;
    }

    /** One new serving {@code one} over {@code servings} of {@code old}: the worse of the two for what is live in it, and a potion shared out over them all. */
    private static void stirIn(ItemStack one, ItemStack old, float servings) {
        Meal a = one.get(FDataComponents.MEAL.get()), b = old.get(FDataComponents.MEAL.get());
        if (a != null && b != null && b.pathogen() > a.pathogen())
            one.set(FDataComponents.MEAL.get(), new Meal(a.dish(), b.pathogen(), a.compounds(), a.fat(), a.fibre(), a.ingredients(), a.sauce()));
        Lacing fresh = one.get(FDataComponents.LACING.get()), had = old.get(FDataComponents.LACING.get());
        if (had != null) {
            Lacing all = had.scaled(servings);
            one.set(FDataComponents.LACING.get(), (fresh == null ? all : all.plus(fresh)).scaled(1f / (servings + 1f)));
        } else if (fresh != null)
            one.set(FDataComponents.LACING.get(), fresh.scaled(1f / (servings + 1f)));
    }

    /**
     * Takes the sauce the pot would ladle into the bottle in {@code hand}, a serving at a time until it is full or the pot is empty; the same sauce
     * tops one up. Says why not when it cannot. Server side.
     */
    public static void fillFrom(ServerPlayer player, InteractionHand hand, ItemStack held, StockpotBlockEntity pot) {
        SauceBottle have = held.get(FDataComponents.SAUCE_BOTTLE.get());
        ItemStack sauce = have == null ? ItemStack.EMPTY : have.sauce();
        float servings = have == null ? 0f : have.servings();
        ItemStack neck = new ItemStack(Items.GLASS_BOTTLE);
        boolean took = false;
        if (servings + 1f > ModularTuning.SAUCE_BOTTLE_SERVINGS + ModularTuning.SAUCE_LEAST) {
            say(player, "full");
            return;
        }
        while (servings + 1f <= ModularTuning.SAUCE_BOTTLE_SERVINGS + ModularTuning.SAUCE_LEAST) {
            if (pot.servings() == 0) {
                if (!took)
                    HudReadoutPayload.send(player, Component.translatable("feedback.stockpot.empty"), ProcessTuning.BITE_HUD_TICKS);
                break;
            }
            ItemStack look = pot.peek(neck);
            if (look.isEmpty() || !pot.sauce()) {
                if (!took)
                    say(player, "not_sauce");
                break;
            }
            if (tooThick(look)) {
                if (!took)
                    say(player, "thick");
                break;
            }
            if (!sauce.isEmpty() && !Plating.sameSauce(sauce, look, player.level())) {
                if (!took)
                    say(player, "different");
                break;
            }
            ItemStack one = pot.ladle(neck);
            // The bowl it would have come back in is not the bottle's to give; what is in the bottle already is stirred in by how much there is.
            FoodProperties food = one.get(DataComponents.FOOD), had = sauce.isEmpty() ? food : sauce.get(DataComponents.FOOD);
            if (food != null && had != null)
                one.set(DataComponents.FOOD, new FoodProperties(Math.round((had.nutrition() * servings + food.nutrition()) / (servings + 1f)),
                        (had.saturation() * servings + food.saturation()) / (servings + 1f), food.canAlwaysEat(), food.eatSeconds(), Optional.empty(),
                        food.effects().isEmpty() ? had.effects() : food.effects()));
            if (!sauce.isEmpty())
                stirIn(one, sauce, servings);
            sauce = one;
            servings += 1f;
            took = true;
        }
        if (!took)
            return;
        if (have != null)
            held.set(FDataComponents.SAUCE_BOTTLE.get(), new SauceBottle(sauce, servings));
        else
            give(player, hand, held, sauce, servings);
    }
}

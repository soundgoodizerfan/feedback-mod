// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What a meal does for you (food spec 7). A food's compounds ({@link Compound}) map to mob effects;
 * fat and fibre slow absorption, so they delay the onset and stretch the duration, while a bare
 * sugar comes on fast, ends fast and leaves a crash. A dose that has not arrived yet waits in a list
 * on the player, checked twice a second: no item and no effect is ticked while it waits. No new meter
 * is made; the effects are vanilla's.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class BuffEvents {

    private static final String KEY = "feedback_buffs";

    private BuffEvents() {
    }

    @SubscribeEvent
    public static void onEaten(LivingEntityUseItemEvent.Finish event) {
        // A villager's meal ends the same way a player's does; the perks, the ward and the HUD line stay with the player.
        LivingEntity player = event.getEntity();
        if (player.level().isClientSide)
            return;
        // A jar is the container: its dose is the contained food's, and a sealed jar's spoilage clock is stopped.
        io.github.soundgoodizerfan.feedback.item.Canned can = event.getItem().get(FDataComponents.CANNED.get());
        ItemStack eaten = can != null ? can.food() : event.getItem();
        boolean frozen = can != null && can.sealed();
        // A bite of food still frozen solid bites back.
        if (Cooking.frozen(eaten, player.level()))
            player.hurt(player.level().damageSources().freeze(), ProcessTuning.FROZEN_BITE_DAMAGE);
        Meal meal = eaten.get(FDataComponents.MEAL.get());
        io.github.soundgoodizerfan.feedback.potion.Lacing lace = eaten.get(FDataComponents.LACING.get());
        if (meal != null && lace != null) {
            // A potion laced in (spec 7): a hidden dose through the same path, slowed by fat and fibre; the whole dish counts as eaten.
            float absorb = Math.max(0f, (meal.fat() + meal.fibre()) * (1f + tune(player, meal.compounds(), "absorb")));
            schedule(player, player.level().getGameTime() + Math.round(absorb * ProcessTuning.FOOD_BUFF_DELAY_TICKS), lace.effect(), lace.amplifier(), lace.duration());
            run(player, player.level().getGameTime());
            if (player instanceof ServerPlayer eater && lace.detectable(meal, eater))
                io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(eater, net.minecraft.network.chat.Component.translatable("message.feedback.taste.off"), ProcessTuning.BITE_HUD_TICKS);
        }
        if (meal != null) {
            // Rotten food has nothing left in it to dose from (a dish carries its spoilage; a ladled serving carries none).
            FoodState rotten = eaten.get(FDataComponents.FOOD_STATE.get());
            if (rotten != null && Cooking.spoilage(rotten) == 2)
                return;
            dose(player, meal.compounds(), meal.fat() + meal.fibre(), 1f);
            hostEffects(player, eaten);
            boolean warm = io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat.get(eaten, player.level()).value() > ThermalTuning.WARM_TU.value();
            if (warm && DishBake.soup(eaten))
                fed(player, eaten, COMFORT);
            if (DishBake.variety(eaten, GearData.get(), MaterialTable.get().materials()) >= ProcessTuning.NOURISHING_FOODS)
                fed(player, eaten, NOURISHMENT);
            // A warm meal comforts: it shakes off the cold and settles you.
            if (warm) {
                player.setTicksFrozen(0);
                player.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION,
                        Math.round(ProcessTuning.WARM_MEAL_REGEN_TICKS * (1f + tune(player, meal.compounds(), "warm_regen")))));
            }
            return;
        }
        var level = player.level();
        Cooking.find(level, eaten).ifPresent(entry -> {
            FoodState state = frozen ? Cooking.state(eaten, entry) : Cooking.current(eaten, entry, level, AmbientTable.at(level).value());
            if (Cooking.doneness(entry, state) == Cooking.Doneness.CHARRED || Cooking.spoilage(state) == 2)
                return;
            // Dry food has no water to carry its compound, so it comes on later.
            float dry = 1f - Math.min(1f, state.moisture() / Math.max(0.05f, entry.food().moisture()));
            dose(player, entry.food().actives(), entry.food().fat() + entry.food().fibre() + dry * 0.5f, FoodCut.share(eaten));
        });
    }

    /** Farmer's Delight's own effects, by id: without that mod there is no such effect and nothing is given. */
    private static final ResourceLocation COMFORT = ResourceLocation.fromNamespaceAndPath("farmersdelight", "comfort"),
            NOURISHMENT = ResourceLocation.fromNamespaceAndPath("farmersdelight", "nourishment");

    /**
     * What another mod's dish did for its eater, by chance in proportion to how much of it is left. Given here and not written on the stack's food
     * figures: an effect there never equals itself after a save, so two alike dishes would not stack.
     */
    private static void hostEffects(LivingEntity who, ItemStack eaten) {
        HostDish host = eaten.get(FDataComponents.HOST_DISH.get());
        var build = host == null ? null : DishBake.buildOf(eaten);
        if (build == null)
            return;
        float left = host.left(DishBake.amounts(build));
        host.food().ifPresent(f -> f.effects().forEach(e -> {
            if (who.getRandom().nextFloat() < e.probability() * left)
                give(who, e.effect(), helping(eaten));
        }));
    }

    /** {@code effect} for as long as the meal was big. An effect already running longer, the dish's own, stays. */
    private static void fed(LivingEntity who, ItemStack eaten, ResourceLocation effect) {
        DishFigures dish = eaten.get(FDataComponents.DISH_FIGURES.get());
        var food = eaten.get(net.minecraft.core.component.DataComponents.FOOD);
        if (food == null)
            return;
        float hunger = dish == null ? food.nutrition() : dish.hunger();
        BuiltInRegistries.MOB_EFFECT.getHolder(effect).ifPresent(e ->
                give(who, new MobEffectInstance(e, Math.round(hunger * ProcessTuning.MEAL_EFFECT_TICKS_PER_HUNGER)), helping(eaten)));
    }

    /** How much of a whole dish was eaten, 0 to 1: a placed one is eaten in helpings, each with its part of the hunger. */
    private static float helping(ItemStack eaten) {
        DishFigures dish = eaten.get(FDataComponents.DISH_FIGURES.get());
        var food = eaten.get(net.minecraft.core.component.DataComponents.FOOD);
        return dish == null || food == null || dish.hunger() <= 0f ? 1f : Math.min(1f, food.nutrition() / dish.hunger());
    }

    /** {@code share} of {@code effect}: its time is added to what runs already, never past the whole, so four helpings do what one meal does. */
    private static void give(LivingEntity who, MobEffectInstance effect, float share) {
        if (share <= 0f)
            return;
        if (share >= 1f || effect.isInfiniteDuration() || effect.getEffect().value().isInstantenous()) {
            if (share >= 1f || who.getRandom().nextFloat() < share)
                who.addEffect(effect);
            return;
        }
        MobEffectInstance now = who.getEffect(effect.getEffect());
        int running = now != null && now.getAmplifier() == effect.getAmplifier() ? now.getDuration() : 0;
        who.addEffect(new MobEffectInstance(effect.getEffect(), Math.min(effect.getDuration(), running + Math.round(effect.getDuration() * share)),
                effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
    }

    /** The food perks reshape a player's doses only; anyone else eats the plain figures. */
    private static float tune(LivingEntity who, Map<String, Float> compounds, String trait) {
        return who instanceof ServerPlayer ? FoodPerk.get().tune(compounds, trait) : 0f;
    }

    private static void dose(LivingEntity player, Map<String, Float> compounds, float absorb, float scale) {
        long now = player.level().getGameTime();
        // Tune perks in the same meal reshape every dose: absorb moves the delay (and with it the crash and the stretch), duration lengthens up to double.
        absorb = Math.max(0f, absorb * (1f + tune(player, compounds, "absorb")));
        float stretch = 1f + Math.max(0f, Math.min(1f, tune(player, compounds, "duration")));
        for (Map.Entry<String, Float> e : compounds.entrySet()) {
            float strength = FoodPerk.get().left(compounds, e.getKey()) * scale;
            if (strength < ProcessTuning.FOOD_BUFF_MIN_STRENGTH)
                continue;
            int delay = Math.round(absorb * ProcessTuning.FOOD_BUFF_DELAY_TICKS);
            if (e.getKey().startsWith(FoodPerk.PREFIX)) {
                String perk = e.getKey().substring(FoodPerk.PREFIX.length());
                if (player instanceof ServerPlayer p && FoodPerk.get().dosed(perk))
                    schedulePerk(p, now + delay, perk, strength);
                continue;
            }
            Compound c = CompoundTable.get().find(e.getKey()).orElse(null);
            if (c == null || c.effect().isEmpty())
                continue;
            int duration = Math.round(strength * c.ticksPerStrength() * (1f + absorb) * stretch);
            schedule(player, now + delay, c.effect().get(), c.amplifier(), duration);
            if (c.crash().isPresent() && absorb < ProcessTuning.FOOD_BUFF_CRASH_ABSORB)
                schedule(player, now + delay + duration, c.crash().get().effect(), 0, c.crash().get().ticks());
        }
        run(player, now);
    }

    private static void schedule(LivingEntity player, long due, ResourceLocation effect, int amplifier, int duration) {
        CompoundTag entry = new CompoundTag();
        entry.putLong("due", due);
        entry.putString("effect", effect.toString());
        entry.putInt("amp", amplifier);
        entry.putInt("ticks", duration);
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(KEY, Tag.TAG_COMPOUND);
        list.add(entry);
        data.put(KEY, list);
        track(player);
    }

    /**
     * Anyone who is not a player (a villager) has no tick of ours: the ones with a dose waiting are held here, and one server tick
     * handler looks at them twice a second. Empty, it costs one check a tick, and nobody else is touched. A villager who comes back from
     * an unloaded chunk with doses saved is held again on joining.
     */
    private static final java.util.Set<LivingEntity> WAITING = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    private static void track(LivingEntity who) {
        if (!(who instanceof net.minecraft.world.entity.player.Player))
            WAITING.add(who);
    }

    @SubscribeEvent
    public static void onJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof LivingEntity who && who.getPersistentData().contains(KEY))
            track(who);
    }

    @SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (WAITING.isEmpty() || event.getServer().getTickCount() % 10 != 0)
            return;
        for (var it = WAITING.iterator(); it.hasNext();) {
            LivingEntity who = it.next();
            if (who.isRemoved() || !who.getPersistentData().contains(KEY))
                it.remove();
            else
                run(who, who.level().getGameTime());
        }
    }

    private static void schedulePerk(ServerPlayer player, long due, String perk, float strength) {
        CompoundTag entry = new CompoundTag();
        entry.putLong("due", due);
        entry.putString("perk", perk);
        entry.putFloat("strength", strength);
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(KEY, Tag.TAG_COMPOUND);
        list.add(entry);
        data.put(KEY, list);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 10 == 0) {
            run(player, player.level().getGameTime());
            FoodPerk.tick(player);
        }
    }

    /** A ward keeps the listed effects off. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof ServerPlayer player && FoodPerk.warded(player, event.getEffectInstance()))
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** Keen-edge perks hit harder (not over a strength potion) and leave the eater easier to hurt. */
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer from && !from.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST)) {
            float strike = FoodPerk.trait(from, "strike");
            event.setAmount(event.getAmount() * (1f + strike));
            if (strike > 0f)
                FoodPerk.spend(from, "strike");
        }
        if (event.getEntity() instanceof ServerPlayer hit)
            event.setAmount(event.getAmount() * (1f + FoodPerk.trait(hit, "frail")));
    }

    /** A knockback ward takes its strength off the shove. Explosions push by velocity, not through this, and still do. */
    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            event.setStrength(event.getStrength() * Math.max(0f, 1f - FoodPerk.trait(player, "knockback_ward")));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            FoodPerk.clear(player);
    }

    /** Start every dose that has come due. */
    private static void run(LivingEntity player, long now) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(KEY))
            return;
        ListTag list = data.getList(KEY, Tag.TAG_COMPOUND);
        for (int i = list.size() - 1; i >= 0; i--) {
            CompoundTag entry = list.getCompound(i);
            if (entry.getLong("due") > now)
                continue;
            list.remove(i);
            // A perk dose names its perk; the original effect dose does not.
            if (entry.contains("perk")) {
                if (player instanceof ServerPlayer p)
                    FoodPerk.get().apply(p, entry.getString("perk"), entry.getFloat("strength"));
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("effect"));
            if (id != null)
                io.github.soundgoodizerfan.feedback.potion.PotionEffects.consume(id, player, entry.getInt("amp"), entry.getInt("ticks"));
        }
        if (list.isEmpty())
            data.remove(KEY);
    }
}

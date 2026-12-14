// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.apotheosis;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.function.Predicate;

import com.mojang.serialization.MapCodec;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The {@code feedback:gun} loot category of Apotheosis (MIT, Shadows-of-Fire, read at {@code 1.21}, commit {@code 84e27e7}): the registry
 * {@code apotheosis:loot_category} holds {@code LootCategory} objects built in code (a stack predicate, a slot group, a priority), so ours is made by reflection
 * and registered into it when Apotheosis is loaded. Every gun is the one item {@code feedback:gun}, so the predicate tests that item (the digest allows an id test for a type
 * with exactly one id). Affixes and the gem that name {@code feedback:gun} are data ({@code data/feedback/affixes}, {@code data/feedback/gems}). Taken: the
 * registry, the category constructor and the hand slot group. Rejected: their bow category (it would turn a gun into a bow for affix purposes).
 * <p>
 * The bow affixes and gems act on a gun through Apothic Attributes' own attributes, read where the gun already has the matching figure:
 * {@code arrow_velocity} scales the muzzle speed, {@code arrow_damage} each hit, {@code draw_speed} the reload time (see {@code GunShots}); the
 * attributes that ride the damage event (crit, armour pierce, life steal, fire, cold, current-health damage) need no hook, since a bullet's hit
 * is {@code hurt} with the shooter as attacker. {@link #affix} rolls an Apotheosis affix set onto a built gun through their loot controller, for
 * a skeleton's gun and for {@link Cache}, a chest modifier.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ApothicGuns {

    private static final ResourceLocation REGISTRY = ResourceLocation.parse("apotheosis:loot_category");

    public static final ResourceLocation ARROW_DAMAGE = ResourceLocation.parse("apothic_attributes:arrow_damage");
    public static final ResourceLocation ARROW_VELOCITY = ResourceLocation.parse("apothic_attributes:arrow_velocity");
    public static final ResourceLocation DRAW_SPEED = ResourceLocation.parse("apothic_attributes:draw_speed");

    /** The value of an Apothic attribute on {@code who}, or 1 when the mod is not there (all three are multipliers with base 1). */
    public static float attribute(LivingEntity who, ResourceLocation id) {
        if (!ModList.get().isLoaded("apothic_attributes"))
            return 1f;
        return BuiltInRegistries.ATTRIBUTE.getHolder(id).map(holder -> who.getAttributes().hasAttribute(holder) ? (float) who.getAttributeValue(holder) : 1f).orElse(1f);
    }

    /**
     * A bullet struck {@code target}: run vanilla's post-attack call, which Apotheosis hooks (mixin on {@code EnchantmentHelper}) for the effect
     * affixes and gem bonuses (a mob effect on the target, lightning, cleave). A melee blow makes this call itself; a bullet's hit is
     * {@code hurt} and would not. Only with Apotheosis loaded, so a pack without it is unchanged. It reads the shooter's slots, not
     * {@code gun}, which is only the item source.
     */
    public static void postAttack(ServerLevel level, LivingEntity shooter, net.minecraft.world.entity.Entity target, ItemStack gun) {
        if (!ModList.get().isLoaded(ApothicCarry.MOD) || !shooter.isAlive())
            return;
        net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target,
                io.github.soundgoodizerfan.feedback.weapon.GunShots.attack(level, shooter), gun);
    }

    /**
     * Roll an Apotheosis rarity and its affixes onto {@code gun} (in place), for the nearest player's world tier. Does nothing without
     * Apotheosis. Their loot controller reads the stack's category (ours is {@code feedback:gun}) and builds the affix set, name and rarity.
     *
     * @return whether the gun came out with affixes.
     */
    public static boolean affix(ItemStack gun, ServerLevel level, BlockPos pos, RandomSource random, Player nearest) {
        if (!ModList.get().isLoaded(ApothicCarry.MOD) || gun.isEmpty())
            return false;
        try {
            Class<?> genContext = Class.forName("dev.shadowsoffire.apotheosis.tiers.GenContext");
            Object ctx;
            if (nearest != null) {
                ctx = genContext.getMethod("forPlayerAtPos", RandomSource.class, Player.class, BlockPos.class).invoke(null, random, nearest, pos);
            } else {
                Class<?> tier = Class.forName("dev.shadowsoffire.apotheosis.tiers.WorldTier");
                ctx = genContext.getMethod("standalone", RandomSource.class, tier, float.class, ServerLevel.class, BlockPos.class)
                        .invoke(null, random, tier.getField("HAVEN").get(null), 0f, level, pos);
            }
            Class<?> rarityClass = Class.forName("dev.shadowsoffire.apotheosis.loot.LootRarity");
            Object rarity = rarityClass.getMethod("random", genContext).invoke(null, ctx);
            Class<?> controller = Class.forName("dev.shadowsoffire.apotheosis.loot.LootController");
            Method create = controller.getMethod("createLootItem", ItemStack.class, rarityClass, genContext);
            create.invoke(null, gun, rarity, ctx);
            return true;
        } catch (ReflectiveOperationException | RuntimeException broken) {
            Feedback.LOGGER.warn("could not roll apotheosis affixes onto a gun", broken);
            return false;
        }
    }

    /**
     * Adds one affixed early gun from the gun pool to a chest's loot, when Apotheosis is loaded (the chest tables, the chance and the mod
     * condition are the modifier's conditions). It is a found gun, never beyond reach: the same designs a skeleton carries, and a player makes at
     * a bench; only the affixes are the find.
     */
    public static class Cache extends LootModifier {

        public static final MapCodec<Cache> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, Cache::new));

        public Cache(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            var types = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
            var materials = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials();
            GunBlueprintPool.get().drawEarly(context.getRandom()).flatMap(entry ->
                    io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.build(entry.design(), types, materials)).ifPresent(gun -> {
                Vec3 at = context.getParamOrNull(LootContextParams.ORIGIN);
                BlockPos pos = at == null ? BlockPos.ZERO : BlockPos.containing(at);
                Player nearest = context.getLevel().getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 64, false);
                if (affix(gun, context.getLevel(), pos, context.getRandom(), nearest))
                    loot.add(gun);
            });
            return loot;
        }

        @Override
        public MapCodec<? extends IGlobalLootModifier> codec() {
            return CODEC;
        }
    }

    private ApothicGuns() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (!ModList.get().isLoaded(ApothicCarry.MOD) || !event.getRegistryKey().location().equals(REGISTRY))
            return;
        try {
            Class<?> category = Class.forName("dev.shadowsoffire.apotheosis.loot.LootCategory");
            Class<?> group = Class.forName("dev.shadowsoffire.apothic_attributes.modifiers.EntitySlotGroup");
            Object hand = Class.forName("dev.shadowsoffire.apothic_attributes.api.ALObjects$EquipmentSlotGroups").getField("HAND").get(null);
            Constructor<?> make = category.getConstructor(Predicate.class, group, int.class);
            Predicate<ItemStack> isGun = stack -> stack.is(FWeapons.GUN.get());
            event.register((ResourceKey<? extends Registry<Object>>) event.getRegistryKey(), Feedback.id("gun"), () -> {
                try {
                    return make.newInstance(isGun, hand, 900);
                } catch (ReflectiveOperationException broken) {
                    throw new IllegalStateException("could not build the gun loot category", broken);
                }
            });
        } catch (ReflectiveOperationException missing) {
            Feedback.LOGGER.warn("apotheosis is loaded but its loot category class was not found: no gun affixes", missing);
        }
    }
}

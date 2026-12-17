// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.util.BlockUtil;
import com.hollingsworth.arsnouveau.api.util.SpellUtil;
import com.hollingsworth.arsnouveau.common.spell.effect.*;
import com.hollingsworth.arsnouveau.setup.registry.ModPotions;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Later;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * What each of Ars's own effects does with an {@link InvertAugment}. Only effects with an honest opposite are listed, and only they offer
 * the augment; Rotate already turns the other way under Dampen. Ars's reverse effect is run where it has one.
 */
final class ArsInvert {

    @FunctionalInterface
    interface Reverse {
        void run(Cast cast);
    }

    /** One resolve of one effect. */
    record Cast(Level level, LivingEntity shooter, HitResult hit, SpellStats stats, SpellContext context, SpellResolver resolver) {

        double power() {
            return Math.max(0.25, 1 + 0.5 * stats.getAmpMultiplier());
        }

        Entity entity() {
            return hit instanceof EntityHitResult e ? e.getEntity() : null;
        }

        LivingEntity living() {
            return entity() instanceof LivingEntity l ? l : null;
        }

        Vec3 at() {
            return hit.getLocation();
        }

        double radius() {
            return 2.5 + stats.getAoeMultiplier();
        }

        /** The blocks the cast covers, empty when it struck an entity. */
        List<BlockPos> blocks() {
            List<BlockPos> out = new ArrayList<>();
            if (hit instanceof BlockHitResult block)
                for (BlockPos pos : SpellUtil.calcAOEBlocks(shooter, block.getBlockPos(), block, stats))
                    out.add(pos.immutable());
            return out;
        }

        boolean allowed(BlockPos pos) {
            return BlockUtil.destroyRespectsClaim(shooter, level, pos);
        }

        void as(AbstractEffect other) {
            other.onResolve(hit, level, shooter, stats, context, resolver);
        }
    }

    /** Whether a harmful working may touch {@code victim}: another player only where the server and teams allow it. */
    static boolean fair(Level level, LivingEntity shooter, Entity victim) {
        if (!(victim instanceof Player target) || victim == shooter || !(shooter instanceof Player caster))
            return true;
        return level.getServer().isPvpAllowed() && caster.canHarmPlayer(target);
    }

    private static final Map<AbstractEffect, Reverse> TABLE = new IdentityHashMap<>();
    private static final ResourceLocation HEAVY = Feedback.id("inverted_slowfall");

    private ArsInvert() {
    }

    static Reverse of(AbstractEffect effect) {
        return TABLE.get(effect);
    }

    /** Lists the effects and offers them the augment; run once, after Ars has filled each glyph's own augments. */
    static void init() {
        TABLE.put(EffectHarm.INSTANCE, c -> c.as(EffectHeal.INSTANCE));
        TABLE.put(EffectHeal.INSTANCE, c -> c.as(EffectHarm.INSTANCE));
        TABLE.put(EffectPull.INSTANCE, c -> c.as(EffectKnockback.INSTANCE));
        TABLE.put(EffectKnockback.INSTANCE, c -> c.as(EffectPull.INSTANCE));
        TABLE.put(EffectLaunch.INSTANCE, c -> push(c.entity(), new Vec3(0, -1.2 * c.power(), 0)));
        TABLE.put(EffectLeap.INSTANCE, c -> {
            if (c.living() != null)
                push(c.living(), c.living().getLookAngle().scale(-1.2 * c.power()));
        });
        TABLE.put(EffectBlink.INSTANCE, ArsInvert::blinkBack);
        TABLE.put(EffectGravity.INSTANCE, ArsInvert::lift);
        TABLE.put(EffectSlowfall.INSTANCE, ArsInvert::heavy);
        TABLE.put(EffectGlide.INSTANCE, c -> {
            if (c.entity() instanceof Player player)
                player.stopFallFlying();
            push(c.entity(), new Vec3(0, -0.8 * c.power(), 0));
        });
        TABLE.put(EffectIgnite.INSTANCE, ArsInvert::extinguish);
        TABLE.put(EffectFreeze.INSTANCE, ArsInvert::thaw);
        TABLE.put(EffectExplosion.INSTANCE, c -> {
            gather(c, 0.9 * c.power());
            for (Entity victim : around(c))
                if (victim instanceof LivingEntity living && living != c.shooter() && fair(c.level(), c.shooter(), living))
                    living.hurt(c.level().damageSources().explosion(null, c.shooter()), (float) (6 * c.power()));
        });
        TABLE.put(EffectWindburst.INSTANCE, c -> gather(c, 0.7 * c.power()));
        TABLE.put(EffectCrush.INSTANCE, ArsInvert::compact);
        TABLE.put(EffectGrow.INSTANCE, c -> {
            for (BlockPos pos : c.blocks()) {
                BlockState state = c.level().getBlockState(pos);
                if (state.getBlock() instanceof CropBlock crop && crop.getAge(state) > 0 && c.allowed(pos))
                    c.level().setBlockAndUpdate(pos, crop.getStateForAge(crop.getAge(state) - 1));
            }
        });
        TABLE.put(EffectSnare.INSTANCE, c -> {
            LivingEntity living = c.living();
            if (living == null)
                return;
            living.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            living.removeEffect(ModPotions.SNARE_EFFECT);
            living.setTicksFrozen(0);
        });
        TABLE.put(EffectInvisibility.INSTANCE, c -> {
            if (c.living() != null)
                c.living().addEffect(new MobEffectInstance(MobEffects.GLOWING, (int) (200 * Math.max(0.25, c.stats().getDurationMultiplier() + 1))));
        });
        TABLE.put(EffectPickup.INSTANCE, c -> {
            for (ItemEntity drop : c.level().getEntitiesOfClass(ItemEntity.class, box(c)))
                push(drop, drop.position().subtract(c.at()).add(0, 0.5, 0).normalize().scale(0.6 * c.power()));
        });
        TABLE.put(EffectInfuse.INSTANCE, ArsInvert::draw);
        TABLE.put(EffectSmelt.INSTANCE, c -> ArsHeat.resolve(c.level(), c.shooter(), c.hit(), c.stats(), true));
        for (AbstractEffect effect : TABLE.keySet())
            offer(effect);
    }

    /** Puts Invert on {@code effect}'s list of augments, with its line in the spell book. */
    static void offer(AbstractEffect effect) {
        effect.compatibleAugments.add(InvertAugment.INSTANCE);
        effect.augmentDescriptions.put(InvertAugment.INSTANCE,
                net.minecraft.network.chat.Component.translatable("feedback.augment_desc.invert." + effect.getRegistryName().getPath()));
    }

    static void push(Entity entity, Vec3 motion) {
        if (entity == null)
            return;
        entity.setDeltaMovement(entity.getDeltaMovement().add(motion));
        entity.hurtMarked = true;
    }

    private static AABB box(Cast c) {
        return AABB.ofSize(c.at(), c.radius() * 2, c.radius() * 2, c.radius() * 2);
    }

    private static List<Entity> around(Cast c) {
        return c.level().getEntities((Entity) null, box(c), Entity::isAlive);
    }

    private static void gather(Cast c, double speed) {
        for (Entity entity : around(c)) {
            Vec3 in = c.at().subtract(entity.position());
            if (in.lengthSqr() > 0.04)
                push(entity, in.normalize().scale(speed).add(0, 0.2, 0));
        }
    }

    private static void blinkBack(Cast c) {
        LivingEntity who = c.living() != null ? c.living() : c.shooter();
        Vec3 back = who.getLookAngle().multiply(1, 0, 1).normalize();
        for (double d = 8 * c.power(); d >= 1; d -= 1) {
            Vec3 to = who.position().subtract(back.scale(d));
            if (who.randomTeleport(to.x, to.y, to.z, true))
                return;
        }
    }

    private static void lift(Cast c) {
        if (c.living() != null) {
            c.living().addEffect(new MobEffectInstance(MobEffects.LEVITATION, (int) (30 * c.power()), 1));
            return;
        }
        for (BlockPos pos : c.blocks()) {
            BlockState state = c.level().getBlockState(pos);
            // Only a block a piston could push whole: a door, bed or tall plant would come apart and drop twice.
            if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity() || state.getDestroySpeed(c.level(), pos) < 0
                    || state.getPistonPushReaction() != PushReaction.NORMAL || state.hasProperty(BlockStateProperties.EXTENDED)
                    || !c.allowed(pos))
                continue;
            FallingBlockEntity falling = FallingBlockEntity.fall(c.level(), pos, state);
            push(falling, new Vec3(0, 0.6 * c.power(), 0));
        }
    }

    /** A few seconds of doubled gravity: the fall comes faster and lands harder. */
    private static void heavy(Cast c) {
        LivingEntity living = c.living();
        if (living == null)
            return;
        AttributeInstance gravity = living.getAttribute(Attributes.GRAVITY);
        if (gravity == null)
            return;
        gravity.addOrUpdateTransientModifier(new AttributeModifier(HEAVY, c.power(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        Later.in((int) (100 * Math.max(0.25, c.stats().getDurationMultiplier() + 1)), () -> gravity.removeModifier(HEAVY));
    }

    private static void extinguish(Cast c) {
        if (c.entity() != null) {
            c.entity().clearFire();
            return;
        }
        for (BlockPos pos : c.blocks())
            for (BlockPos near : new BlockPos[]{pos, pos.above(), pos.relative(((BlockHitResult) c.hit()).getDirection())}) {
                BlockState state = c.level().getBlockState(near);
                if (state.is(BlockTags.FIRE) && c.allowed(near))
                    c.level().removeBlock(near, false);
                else if (CampfireBlock.isLitCampfire(state) && c.allowed(near))
                    c.level().setBlockAndUpdate(near, state.setValue(CampfireBlock.LIT, false));
            }
    }

    private static void thaw(Cast c) {
        if (c.living() != null) {
            c.living().setTicksFrozen(0);
            c.living().removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            return;
        }
        for (BlockPos pos : c.blocks()) {
            BlockState state = c.level().getBlockState(pos);
            if (state.is(BlockTags.ICE) && c.allowed(pos))
                c.level().setBlockAndUpdate(pos, c.level().dimensionType().ultraWarm() ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState());
            else if (state.is(Tags.Blocks.OBSIDIANS) && c.stats().getAmpMultiplier() >= 2 && c.allowed(pos))
                c.level().setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
        }
    }

    /** Crush run backwards: sand packs to gravel, gravel to stone. */
    private static void compact(Cast c) {
        for (BlockPos pos : c.blocks()) {
            BlockState state = c.level().getBlockState(pos);
            BlockState made = state.is(BlockTags.SAND) ? Blocks.GRAVEL.defaultBlockState()
                    : state.is(Tags.Blocks.GRAVELS) ? Blocks.STONE.defaultBlockState() : null;
            if (made != null && c.allowed(pos))
                c.level().setBlockAndUpdate(pos, made);
        }
    }

    /** Takes one effect off the target into a glass bottle from the caster's pack. */
    private static void draw(Cast c) {
        LivingEntity from = c.living();
        if (from == null || !(c.shooter() instanceof Player player) || !fair(c.level(), player, from) || from.getActiveEffects().isEmpty())
            return;
        int slot = player.getInventory().findSlotMatchingItem(new ItemStack(Items.GLASS_BOTTLE));
        if (slot < 0)
            return;
        MobEffectInstance taken = new MobEffectInstance(from.getActiveEffects().iterator().next());
        if (!from.removeEffect(taken.getEffect()))
            return;
        player.getInventory().getItem(slot).shrink(1);
        ItemStack bottle = new ItemStack(Items.POTION);
        bottle.set(DataComponents.POTION_CONTENTS,
                new PotionContents(java.util.Optional.empty(), java.util.Optional.empty(), List.of(taken)));
        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, bottle);
    }
}

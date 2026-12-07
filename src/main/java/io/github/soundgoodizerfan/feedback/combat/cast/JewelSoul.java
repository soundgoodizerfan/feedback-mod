// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelEffects.Ctx;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelEffects.Effect;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelTuning.Tier;
import io.github.soundgoodizerfan.feedback.modular.attunement.FractureKinds;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Anima and Eidolon sides of the jewel casts: Mend and Tithe (wear for experience), Bane and Kin (the undead and the many-legged), Bloom and
 * Reap (crops), Hunger and Famine (food), Bait and Spook (where creatures go), Liberate and Fracture (souls), and the soul and life guards.
 * Experience here is the caster's own, taken only when it is there to take.
 */
final class JewelSoul {

    private JewelSoul() {
    }

    private static final TagKey<DamageType> SOUL = TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/anima")),
            LIFE = TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/anima_mirror"));

    static final Map<String, Effect> TABLE = new HashMap<>();

    private static void put(String key, Tier tier, JewelEffects.Act aimed, JewelEffects.Act burst) {
        TABLE.put(key, new Effect(tier, aimed, burst));
    }

    static {
        put("mend", Tier.HIGH, JewelSoul::mendAimed, JewelSoul::mendWorn);
        put("mend_mirror", Tier.MEDIUM, JewelSoul::titheAimed, JewelSoul::titheWorn);
        put("bane", Tier.MEDIUM, JewelSoul::baneAimed, JewelSoul::baneRing);
        put("bane_mirror", Tier.MEDIUM, c -> forget(c, JewelSoul::kin, true), c -> forget(c, JewelSoul::kin, false));
        put("bloom", Tier.MEDIUM, JewelSoul::bloomAimed, c -> bloomAround(c, false));
        put("bloom_mirror", Tier.LOW, JewelSoul::reapAimed, c -> bloomAround(c, true));
        put("hunger", Tier.MEDIUM, JewelSoul::biteAimed, JewelSoul::biteAll);
        put("hunger_mirror", Tier.MEDIUM, JewelSoul::famineAimed, JewelSoul::famineAll);
        put("bait", Tier.LOW, JewelSoul::lure, JewelSoul::callAnimals);
        put("bait_mirror", Tier.LOW, c -> spook(c, true), c -> spook(c, false));
        put("fracture", Tier.HIGH, c -> tear(c, true, 1f), c -> tearAll(c, true));
        put("fracture_mirror", Tier.HIGH, c -> tear(c, false, 1f), c -> tearAll(c, false));
        put("ward_anima", Tier.MEDIUM, c -> JewelEffects.guardAimed(c, SOUL), c -> JewelEffects.guardAll(c, SOUL));
        put("ward_anima_mirror", Tier.MEDIUM, c -> JewelEffects.guardAimed(c, LIFE), c -> JewelEffects.guardAll(c, LIFE));
    }

    /** Takes {@code points} of the caster's own experience; false and nothing taken when there are fewer. */
    private static boolean pay(Ctx c, int points) {
        if (io.github.soundgoodizerfan.feedback.modular.research.Researching.points(c.p()) < points)
            return false;
        c.p().giveExperiencePoints(-points);
        return true;
    }

    // ---- Mend, Tithe -----------------------------------------------------------------------------------------------------

    /** Closes wear on {@code piece}: up to {@code per} points, an experience point for every two. The points closed. */
    private static int close(Ctx c, ItemStack piece, int per) {
        if (piece.isEmpty() || !piece.isDamageableItem() || piece.getDamageValue() == 0)
            return 0;
        int mend = Math.min(per, piece.getDamageValue());
        if (!pay(c, (mend + 1) / 2))
            return 0;
        piece.setDamageValue(piece.getDamageValue() - mend);
        return mend;
    }

    private static int mendPer(Ctx c) {
        return 10 * c.level();
    }

    private static boolean mendAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null)
            return false;
        int done = close(c, target.getMainHandItem(), mendPer(c));
        JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, target.getBoundingBox().getCenter(), 8);
        return done > 0;
    }

    private static boolean mendWorn(Ctx c) {
        int done = 0;
        for (EquipmentSlot slot : EquipmentSlot.values())
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND)
                done += close(c, c.p().getItemBySlot(slot), mendPer(c));
        JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, c.p().position().add(0, 1, 0), 12);
        return done > 0;
    }

    /** Wears {@code piece} by {@code wear} points (never its last) and returns the experience it is worth: a point per five. */
    private static int wearFor(ItemStack piece, int wear) {
        if (piece.isEmpty() || !piece.isDamageableItem())
            return 0;
        int by = ModularStacks.cap(piece, wear);
        piece.setDamageValue(piece.getDamageValue() + by);
        return by / 5;
    }

    private static boolean titheAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        int xp = 0;
        for (EquipmentSlot slot : EquipmentSlot.values())
            xp += wearFor(target.getItemBySlot(slot), 10 * c.level());
        if (xp > 0)
            c.p().giveExperiencePoints(xp);
        JewelEffects.puff(c, ParticleTypes.ENCHANT, target.getBoundingBox().getCenter(), 12);
        return xp > 0;
    }

    private static boolean titheWorn(Ctx c) {
        int xp = 0;
        for (EquipmentSlot slot : EquipmentSlot.values())
            xp += wearFor(c.p().getItemBySlot(slot), 10 * c.level());
        if (xp > 0)
            c.p().giveExperiencePoints(xp);
        JewelEffects.puff(c, ParticleTypes.ENCHANT, c.p().position().add(0, 1, 0), 12);
        return xp > 0;
    }

    // ---- Bane, Kin -----------------------------------------------------------------------------------------------------------

    private static boolean bane(LivingEntity e) {
        return e.getType().is(EntityTypeTags.UNDEAD) || e.getType().is(EntityTypeTags.ARTHROPOD);
    }

    private static boolean baneAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !bane(target))
            return false;
        target.hurt(c.p().damageSources().indirectMagic(c.p(), c.p()), c.damage() * 1.5f);
        JewelEffects.puff(c, ParticleTypes.ENCHANTED_HIT, target.getBoundingBox().getCenter(), 14);
        return true;
    }

    /** A ring that drives the undead and arthropods back and hurts them. */
    private static boolean baneRing(Ctx c) {
        boolean any = false;
        for (LivingEntity e : JewelEffects.around(c))
            if (bane(e)) {
                e.hurt(c.p().damageSources().indirectMagic(c.p(), c.p()), c.damage() * 0.8f);
                Vec3 d = e.position().subtract(c.p().position());
                e.setDeltaMovement(e.getDeltaMovement().add(new Vec3(d.x, 0, d.z).normalize().scale(0.9).add(0, 0.2, 0)));
                e.hurtMarked = true;
                any = true;
            }
        JewelEffects.puff(c, ParticleTypes.ENCHANTED_HIT, c.p().position().add(0, 1, 0), 30);
        return any;
    }

    private static boolean kin(LivingEntity e) {
        return bane(e);
    }

    /** Makes mobs forget the caster: one aimed, or all near that fit {@code who}; for a while none of them takes the caster as a target. */
    static boolean forget(Ctx c, Predicate<LivingEntity> who, boolean aimed) {
        List<LivingEntity> picked = new java.util.ArrayList<>();
        if (aimed) {
            LivingEntity t = JewelEffects.aimedAt(c);
            if (t != null && who.test(t))
                picked.add(t);
        } else
            JewelEffects.around(c).stream().filter(who).forEach(picked::add);
        for (LivingEntity e : picked) {
            if (e instanceof Mob mob) {
                if (mob.getTarget() == c.p())
                    mob.setTarget(null);
                mob.setLastHurtByMob(null);
            }
            JewelStates.put(e, "forget_" + c.p().getUUID(), 1, c.ticks(), -1);
        }
        JewelEffects.puff(c, ParticleTypes.SMOKE, c.p().position().add(0, 1, 0), 10);
        return !picked.isEmpty();
    }

    // ---- Bloom, Reap ---------------------------------------------------------------------------------------------------------

    private static boolean grow(Ctx c, BlockPos pos) {
        boolean any = false;
        for (int i = 0; i < c.level(); i++)
            any |= BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), c.p().level(), pos, c.p());
        return any;
    }

    private static boolean bloomAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target instanceof AgeableMob young && young.getAge() < 0) {
            young.ageUp(20 * 30 * c.level());
            JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, young.getBoundingBox().getCenter(), 10);
            return true;
        }
        BlockHitResult hit = JewelEffects.aimedBlock(c, false);
        if (hit == null || !JewelEffects.mayChange(c, hit.getBlockPos()))
            return false;
        boolean grown = grow(c, hit.getBlockPos());
        if (grown)
            JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, Vec3.atCenterOf(hit.getBlockPos()), 12);
        return grown;
    }

    /** Grows (or reaps and replants) the crops within reach of the caster. */
    private static boolean bloomAround(Ctx c, boolean reap) {
        BlockPos at = c.p().blockPosition();
        int r = 2 + c.level(), n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 1, r))) {
            if (n >= 24)
                break;
            if (reap ? reapAt(c, pos.immutable()) : c.p().level().getBlockState(pos).getBlock() instanceof CropBlock && grow(c, pos.immutable()))
                n++;
        }
        JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, c.p().position().add(0, 1, 0), 16);
        return n > 0;
    }

    private static boolean reapAt(Ctx c, BlockPos pos) {
        BlockState state = c.p().level().getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state) || !JewelEffects.mayChange(c, pos))
            return false;
        c.p().serverLevel().destroyBlock(pos, true, c.p());
        c.p().serverLevel().setBlockAndUpdate(pos, crop.getStateForAge(0));
        return true;
    }

    private static boolean reapAimed(Ctx c) {
        BlockHitResult hit = JewelEffects.aimedBlock(c, false);
        return hit != null && reapAt(c, hit.getBlockPos());
    }

    // ---- Hunger, Famine ------------------------------------------------------------------------------------------------------

    private static void feed(Ctx c, int food) {
        c.p().getFoodData().eat(food, 0.4f);
    }

    private static boolean biteAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        target.hurt(c.p().damageSources().indirectMagic(c.p(), c.p()), c.damage() / 2f);
        feed(c, 2 + c.level());
        JewelEffects.puff(c, ParticleTypes.CRIMSON_SPORE, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    private static boolean biteAll(Ctx c) {
        List<LivingEntity> near = JewelEffects.around(c);
        near.forEach(e -> e.hurt(c.p().damageSources().indirectMagic(c.p(), c.p()), 1f));
        feed(c, Math.min(8, near.size()));
        return !near.isEmpty();
    }

    /** Takes food from a player, weakens a mob. */
    private static void famish(Ctx c, LivingEntity e) {
        if (e instanceof Player other) {
            int took = Math.min(4, other.getFoodData().getFoodLevel());
            other.getFoodData().setFoodLevel(other.getFoodData().getFoodLevel() - took);
            feed(c, took);
        } else
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, c.ticks(), c.level() - 1));
    }

    private static boolean famineAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        famish(c, target);
        JewelEffects.puff(c, ParticleTypes.SMOKE, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    private static boolean famineAll(Ctx c) {
        List<LivingEntity> near = JewelEffects.around(c);
        near.forEach(e -> famish(c, e));
        return !near.isEmpty();
    }

    // ---- Bait, Spook ---------------------------------------------------------------------------------------------------------

    private static boolean lure(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        BlockHitResult hit = JewelEffects.aimedBlock(c, false);
        if (!(target instanceof Mob mob) || hit == null)
            return false;
        Vec3 at = Vec3.atCenterOf(hit.getBlockPos().above());
        mob.getNavigation().moveTo(at.x, at.y, at.z, 1.2);
        JewelEffects.puff(c, ParticleTypes.NOTE, at, 6);
        return true;
    }

    private static boolean callAnimals(Ctx c) {
        boolean any = false;
        for (LivingEntity e : Casts.near(c.p(), c.p().position(), c.radius() * 2))
            if (e instanceof Animal animal) {
                animal.getNavigation().moveTo(c.p(), 1.1);
                any = true;
            }
        JewelEffects.puff(c, ParticleTypes.NOTE, c.p().position().add(0, 2, 0), 6);
        return any;
    }

    private static void flee(Ctx c, Mob mob) {
        Vec3 d = mob.position().subtract(c.p().position());
        Vec3 away = mob.position().add(new Vec3(d.x, 0, d.z).normalize().scale(10));
        if (mob.getTarget() == c.p())
            mob.setTarget(null);
        mob.getNavigation().moveTo(away.x, away.y, away.z, 1.4);
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0));
    }

    private static boolean spook(Ctx c, boolean aimed) {
        if (aimed) {
            LivingEntity t = JewelEffects.aimedAt(c);
            if (!(t instanceof Mob mob))
                return false;
            flee(c, mob);
            return true;
        }
        boolean any = false;
        for (LivingEntity e : Casts.near(c.p(), c.p().position(), c.radius() * 1.5))
            if (e instanceof Mob mob && (e instanceof Animal || e instanceof Enemy && e.getMaxHealth() <= 12f)) {
                flee(c, mob);
                any = true;
            }
        JewelEffects.puff(c, ParticleTypes.SMOKE, c.p().position().add(0, 1, 0), 14);
        return any;
    }

    // ---- Fracture ------------------------------------------------------------------------------------------------------------

    /** Tears at a soul: damage that heals the caster (freeing), or whose kill leaves a shard (holding). */
    private static boolean tear(Ctx c, boolean frees, float share) {
        LivingEntity target = JewelEffects.aimedAt(c);
        return target != null && JewelEffects.harmable(c, target) && tearOne(c, target, frees, share);
    }

    private static boolean tearOne(Ctx c, LivingEntity target, boolean frees, float share) {
        float before = target.getHealth();
        if (!frees)
            FractureKinds.markStrike(target, true, c.level());
        target.hurt(c.p().damageSources().indirectMagic(c.p(), c.p()), c.damage() * 1.5f * share);
        if (!frees)
            FractureKinds.machineStruck(target);
        if (frees)
            c.p().heal(Math.max(0f, before - target.getHealth()) / 2f);
        JewelEffects.puff(c, ParticleTypes.SOUL, target.getBoundingBox().getCenter(), 12);
        return true;
    }

    private static boolean tearAll(Ctx c, boolean frees) {
        List<LivingEntity> near = JewelEffects.around(c);
        near.forEach(e -> tearOne(c, e, frees, 0.3f));
        return !near.isEmpty();
    }
}

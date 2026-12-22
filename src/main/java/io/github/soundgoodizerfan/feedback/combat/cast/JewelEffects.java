// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.combat.cast.JewelTuning.Tier;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What each attunement side does when cast from a stone: the ring's aimed act at one creature or block, the bangle's burst round the
 * wearer. Written against a place, a direction, a strength and an optional caster (never against what a player is), reusing the
 * world's own mechanics: fire, freezing, potion effects, water, the target of a mob. Damage is work over
 * {@link ParryTuning#WORK_PER_DAMAGE}. The table is keyed by the attunement file's name, and {@code _mirror} for its other side; a side
 * with no entry here grants no technique ({@link JewelCasts#grantsOf}).
 */
final class JewelEffects {

    private JewelEffects() {
    }

    /** What a cast knows: the caster, the acting level of the stone, the stone's size from 0 (least) to 1, and which side was written. */
    record Ctx(ServerPlayer p, int level, float size, boolean mirror, ItemStack stone) {
        /** How long a timed effect lasts: more for a higher level and a bigger stone. */
        int ticks() {
            return Math.round(20f * (JewelTuning.SECONDS + JewelTuning.SECONDS_PER_LEVEL * (level - 1)) * (1f + size / 2f));
        }

        /** The reach of a burst. */
        double radius() {
            return (JewelTuning.BURST_RADIUS + JewelTuning.BURST_PER_LEVEL * (level - 1)) * (1d + size / 3d)
                    * io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.areaReach(p);
        }

        /** Damage of a blow of this cast, through the one work-to-damage rate. */
        float damage() {
            return JewelTuning.WORK_PER_LEVEL * level * (1f + size / 2f) / ParryTuning.WORK_PER_DAMAGE;
        }
    }

    @FunctionalInterface
    interface Act {
        /** Whether the cast happened (nothing to act on: false, and nothing is paid). */
        boolean run(Ctx c);
    }

    record Effect(Tier tier, Act aimed, Act burst) {
    }

    private static final TagKey<DamageType> ELEMENT_FIRE = TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/ember")),
            ELEMENT_FROST = TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/ember_mirror")),
            ELEMENT_WATER = TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/brine"));

    private static final Map<String, Effect> BASE = Map.ofEntries(
            Map.entry("heat", new Effect(Tier.MEDIUM, JewelEffects::heatAimed, JewelEffects::heatBurst)),
            Map.entry("heat_mirror", new Effect(Tier.MEDIUM, JewelEffects::coldAimed, JewelEffects::coldBurst)),
            Map.entry("rile", new Effect(Tier.MEDIUM, c -> effectOn(c, MobEffects.MOVEMENT_SPEED, true), c -> effectAround(c, MobEffects.MOVEMENT_SPEED, true))),
            Map.entry("rile_mirror", new Effect(Tier.MEDIUM, JewelEffects::lullAimed, JewelEffects::lullBurst)),
            Map.entry("gleam", new Effect(Tier.LOW, c -> effectOn(c, MobEffects.GLOWING, false), JewelEffects::flash)),
            Map.entry("gleam_mirror", new Effect(Tier.MEDIUM, JewelEffects::shadeAimed, JewelEffects::shadeBurst)),
            Map.entry("tide", new Effect(Tier.MEDIUM, JewelEffects::tideAimed, JewelEffects::tideBurst)),
            Map.entry("sponge", new Effect(Tier.LOW, JewelEffects::drinkAimed, JewelEffects::drinkBurst)),
            Map.entry("sponge_mirror", new Effect(Tier.MEDIUM, JewelEffects::shedAimed, c -> hold(c, 2))),
            Map.entry("tide_mirror", new Effect(Tier.LOW, JewelEffects::beadAimed, c -> hold(c, 1))),
            Map.entry("yield", new Effect(Tier.HIGH, c -> breakAimed(c, JewelStates.YIELD), c -> nextBreaks(c, JewelStates.YIELD))),
            Map.entry("yield_mirror", new Effect(Tier.HIGH, c -> breakAimed(c, JewelStates.INTACT), c -> nextBreaks(c, JewelStates.INTACT))),
            Map.entry("fury", new Effect(Tier.MEDIUM, JewelEffects::goad, JewelEffects::rage)),
            Map.entry("fury_mirror", new Effect(Tier.MEDIUM, JewelEffects::softBlow, JewelEffects::calmAll)),
            Map.entry("ward_ember", new Effect(Tier.MEDIUM, c -> guardAimed(c, ELEMENT_FROST), c -> guardAll(c, ELEMENT_FROST))),
            Map.entry("ward_ember_mirror", new Effect(Tier.MEDIUM, c -> guardAimed(c, ELEMENT_FIRE), c -> guardAll(c, ELEMENT_FIRE))),
            Map.entry("ward_brine", new Effect(Tier.MEDIUM, c -> guardAimed(c, ELEMENT_WATER), c -> guardAll(c, ELEMENT_WATER))),
            Map.entry("ward_brine_mirror", new Effect(Tier.MEDIUM, c -> guardAimed(c, ELEMENT_WATER), c -> guardAll(c, ELEMENT_WATER))),
            Map.entry("cling", new Effect(Tier.LOW, JewelEffects::stickAimed, JewelEffects::stickAll)),
            Map.entry("cling_mirror", new Effect(Tier.MEDIUM, c -> glaze(c, aimPoint(c)), c -> glaze(c, c.p().position()))),
            Map.entry("blend", new Effect(Tier.MEDIUM, JewelEffects::throwEffect, JewelEffects::shareEffects)),
            Map.entry("blend_mirror", new Effect(Tier.MEDIUM, JewelEffects::stripAimed, JewelEffects::shedHarm)),
            Map.entry("adapt", new Effect(Tier.MEDIUM, JewelEffects::teachSkin, JewelEffects::hardenSelf)),
            Map.entry("adapt_mirror", new Effect(Tier.MEDIUM, JewelEffects::aloofAimed, JewelEffects::aloofSelf)));

    /** Every side built: this file's (Ember, Stasis, Brine, Oleum) and the earth and air sides (JewelEarthAir). */
    private static final Map<String, Effect> TABLE = new java.util.HashMap<>();

    static {
        TABLE.putAll(BASE);
        TABLE.putAll(JewelEarthAir.TABLE);
        TABLE.putAll(JewelStorm.TABLE);
        TABLE.putAll(JewelSoul.TABLE);
        TABLE.putAll(JewelFate.TABLE);
    }

    static boolean has(String effect, boolean mirror) {
        return TABLE.containsKey(effect + (mirror ? "_mirror" : ""));
    }

    static Effect get(String effect, boolean mirror) {
        return TABLE.get(effect + (mirror ? "_mirror" : ""));
    }

    // ---- aiming and reach ------------------------------------------------------------------------------------------------

    static LivingEntity aimedAt(Ctx c) {
        return Casts.ahead(c.p(), JewelTuning.AIM_RANGE, JewelTuning.AIM_DOT);
    }

    static BlockHitResult aimedBlock(Ctx c, boolean fluids) {
        Vec3 eye = c.p().getEyePosition();
        Vec3 to = eye.add(c.p().getLookAngle().scale(JewelTuning.AIM_RANGE));
        BlockHitResult hit = c.p().level().clip(new ClipContext(eye, to, ClipContext.Block.OUTLINE,
                fluids ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, c.p()));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    /** Living things within the burst, who the caster may harm (another player only where player fighting is on). */
    static List<LivingEntity> around(Ctx c) {
        return Casts.near(c.p(), io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.areaCentre(c.p()), c.radius()).stream()
                .filter(e -> !(e instanceof Player other) || c.p().canHarmPlayer(other)).toList();
    }

    static boolean harmable(Ctx c, LivingEntity e) {
        return !(e instanceof Player other) || c.p().canHarmPlayer(other);
    }

    static void puff(Ctx c, ParticleOptions kind, Vec3 at, int count) {
        if (c.p().level() instanceof ServerLevel level)
            level.sendParticles(kind, at.x, at.y, at.z, count, 0.4, 0.4, 0.4, 0.02);
    }

    static void hurt(Ctx c, LivingEntity target) {
        target.hurt(c.p().damageSources().indirectMagic(c.p(), c.p()), c.damage());
    }

    static boolean mayChange(Ctx c, BlockPos pos) {
        return c.p().level().mayInteract(c.p(), pos);
    }

    // ---- shared: a potion effect on one creature or on all near ----------------------------------------------------------

    /** A timed effect on the aimed creature (a harmful one needs a creature the caster may harm). */
    private static boolean effectOn(Ctx c, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, boolean level) {
        LivingEntity target = aimedAt(c);
        if (target == null || !harmable(c, target))
            return false;
        target.addEffect(new MobEffectInstance(effect, c.ticks(), level ? c.level() - 1 : 0));
        puff(c, ParticleTypes.GLOW, target.getBoundingBox().getCenter(), 8);
        return true;
    }

    private static boolean effectAround(Ctx c, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, boolean level) {
        List<LivingEntity> near = around(c);
        near.forEach(e -> e.addEffect(new MobEffectInstance(effect, c.ticks(), level ? c.level() - 1 : 0)));
        c.p().addEffect(new MobEffectInstance(effect, c.ticks(), level ? c.level() - 1 : 0));
        puff(c, ParticleTypes.GLOW, c.p().position().add(0, 1, 0), 16);
        return true;
    }

    // ---- Ember: Heat, Rile, Gleam -------------------------------------------------------------------------------------------

    /** A fire dart: a creature is set alight and hurt; a block is set alight where fire can stand. */
    private static boolean heatAimed(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target != null) {
            if (!harmable(c, target))
                return false;
            target.igniteForSeconds(c.ticks() / 20f);
            hurt(c, target);
            puff(c, ParticleTypes.FLAME, target.getBoundingBox().getCenter(), 12);
            return true;
        }
        BlockHitResult hit = aimedBlock(c, false);
        if (hit == null)
            return false;
        BlockPos at = hit.getBlockPos().relative(hit.getDirection());
        ServerLevel level = c.p().serverLevel();
        if (!level.getBlockState(at).isAir() || !BaseFireBlock.canBePlacedAt(level, at, hit.getDirection()) || !mayChange(c, at))
            return false;
        level.setBlockAndUpdate(at, BaseFireBlock.getState(level, at));
        puff(c, ParticleTypes.FLAME, Vec3.atCenterOf(at), 8);
        return true;
    }

    /** A flame ring: everything near burns. */
    private static boolean heatBurst(Ctx c) {
        List<LivingEntity> near = around(c);
        near.forEach(e -> e.igniteForSeconds(c.ticks() / 20f));
        puff(c, ParticleTypes.FLAME, c.p().position().add(0, 0.5, 0), 40);
        return true;
    }

    /** A flash: what faces the wearer is dazzled. */
    private static boolean flash(Ctx c) {
        Vec3 at = c.p().getEyePosition();
        for (LivingEntity e : around(c)) {
            Vec3 face = e.getLookAngle(), toMe = at.subtract(e.getEyePosition()).normalize();
            if (face.dot(toMe) > 0.3)
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, c.ticks() / 2, 0));
        }
        puff(c, ParticleTypes.END_ROD, c.p().position().add(0, 1.5, 0), 24);
        return true;
    }

    // ---- Stasis: Cold (Heat's mirror), Lull (Rile's), Shade (Gleam's) -------------------------------------------------------

    /** Freezing stacked on one creature; or water frozen to ice, lava cooled to obsidian, where aimed. */
    private static boolean coldAimed(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target != null) {
            if (!harmable(c, target))
                return false;
            target.setTicksFrozen(target.getTicksRequiredToFreeze() + c.ticks());
            target.clearFire();
            puff(c, ParticleTypes.SNOWFLAKE, target.getBoundingBox().getCenter(), 12);
            return true;
        }
        BlockHitResult hit = aimedBlock(c, true);
        if (hit == null)
            return false;
        ServerLevel level = c.p().serverLevel();
        BlockPos at = hit.getBlockPos();
        BlockState state = level.getBlockState(at);
        if (!mayChange(c, at) || !state.getFluidState().isSource())
            return false;
        if (state.getFluidState().is(FluidTags.WATER))
            level.setBlockAndUpdate(at, Blocks.ICE.defaultBlockState());
        else if (state.getFluidState().is(FluidTags.LAVA))
            level.setBlockAndUpdate(at, Blocks.OBSIDIAN.defaultBlockState());
        else
            return false;
        puff(c, ParticleTypes.SNOWFLAKE, Vec3.atCenterOf(at), 12);
        return true;
    }

    /** A frost ring: everything near chills, and fires round the wearer go out. */
    private static boolean coldBurst(Ctx c) {
        around(c).forEach(e -> {
            e.setTicksFrozen(e.getTicksRequiredToFreeze() + c.ticks());
            e.clearFire();
        });
        c.p().clearFire();
        ServerLevel level = c.p().serverLevel();
        int r = (int) Math.ceil(c.radius());
        BlockPos centre = c.p().blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -1, -r), centre.offset(r, 2, r)))
            if (level.getBlockState(pos).is(BlockTags.FIRE) && mayChange(c, pos))
                level.removeBlock(pos, false);
        puff(c, ParticleTypes.SNOWFLAKE, c.p().position().add(0, 1, 0), 40);
        return true;
    }

    private static void calm(LivingEntity e) {
        if (e instanceof Mob mob)
            mob.setTarget(null);
    }

    /** Slow and calm one creature. */
    private static boolean lullAimed(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null || !harmable(c, target))
            return false;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, c.ticks(), Math.max(0, c.level() - 1)));
        calm(target);
        puff(c, ParticleTypes.HAPPY_VILLAGER, target.getBoundingBox().getCenter(), 8);
        return true;
    }

    private static boolean lullBurst(Ctx c) {
        List<LivingEntity> near = around(c);
        near.forEach(e -> {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, c.ticks(), Math.max(0, c.level() - 1)));
            calm(e);
        });
        puff(c, ParticleTypes.HAPPY_VILLAGER, c.p().position().add(0, 1, 0), 20);
        return true;
    }

    /** Blind one creature briefly. */
    private static boolean shadeAimed(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null || !harmable(c, target))
            return false;
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, c.ticks() / 2, 0));
        calm(target);
        puff(c, ParticleTypes.SMOKE, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    /** Hostiles lose the wearer in low light. */
    private static boolean shadeBurst(Ctx c) {
        ServerLevel level = c.p().serverLevel();
        if (level.getMaxLocalRawBrightness(c.p().blockPosition()) > 7)
            return false;
        boolean any = false;
        for (LivingEntity e : around(c))
            if (e instanceof Mob mob && mob.getTarget() == c.p()) {
                mob.setTarget(null);
                mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, c.ticks() / 2, 0));
                any = true;
            }
        puff(c, ParticleTypes.SMOKE, c.p().position().add(0, 1, 0), 20);
        return any;
    }

    // ---- Brine: Tide, Sponge ------------------------------------------------------------------------------------------------

    private static void drench(Ctx c, LivingEntity e) {
        e.clearFire();
        if (e.isSensitiveToWater())
            hurt(c, e);
    }

    /** A water jet: it douses one creature and hurts what water hurts. */
    private static boolean tideAimed(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null || !harmable(c, target))
            return false;
        drench(c, target);
        puff(c, ParticleTypes.SPLASH, target.getBoundingBox().getCenter(), 20);
        return true;
    }

    private static boolean tideBurst(Ctx c) {
        around(c).forEach(e -> drench(c, e));
        c.p().clearFire();
        puff(c, ParticleTypes.SPLASH, c.p().position().add(0, 1, 0), 40);
        return true;
    }

    /** Takes water sources within {@code r} of {@code centre} off the world; true if any went. */
    private static boolean drink(Ctx c, BlockPos centre, int r) {
        ServerLevel level = c.p().serverLevel();
        boolean any = false;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.WATER) && state.getFluidState().isSource() && mayChange(c, pos)) {
                level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), 3);
                any = true;
            }
        }
        if (any)
            puff(c, ParticleTypes.SPLASH, Vec3.atCenterOf(centre), 16);
        return any;
    }

    /** Drinks the aimed water body, a few blocks of it. */
    private static boolean drinkAimed(Ctx c) {
        BlockHitResult hit = aimedBlock(c, true);
        return hit != null && drink(c, hit.getBlockPos(), 1 + c.level());
    }

    private static boolean drinkBurst(Ctx c) {
        return drink(c, c.p().blockPosition(), 1 + c.level());
    }

    // ---- Ember, Stasis: Yield, Intact, Fury, Temper, the guards ---------------------------------------------------------

    /** Breaks the aimed block as the caster would (protection, events and tool apply), the break carrying {@code kind}'s extra. */
    private static boolean breakAimed(Ctx c, String kind) {
        BlockHitResult hit = aimedBlock(c, false);
        if (hit == null)
            return false;
        BlockPos at = hit.getBlockPos();
        BlockState state = c.p().level().getBlockState(at);
        if (state.getDestroySpeed(c.p().level(), at) < 0 || !mayChange(c, at))
            return false;
        JewelStates.put(c.p(), kind, c.level(), 20, 1);
        boolean broke = c.p().gameMode.destroyBlock(at);
        JewelStates.put(c.p(), kind, c.level(), 0, 0);
        if (broke)
            puff(c, ParticleTypes.CRIT, Vec3.atCenterOf(at), 10);
        return broke;
    }

    /** The next few breaks carry {@code kind}'s extra. */
    private static boolean nextBreaks(Ctx c, String kind) {
        JewelStates.put(c.p(), kind, c.level(), c.ticks() * 2, 2 + c.level());
        puff(c, ParticleTypes.CRIT, c.p().position().add(0, 1, 0), 10);
        return true;
    }

    /** The aimed creature hits harder and takes more. */
    private static boolean goad(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null || !harmable(c, target))
            return false;
        JewelStates.put(target, JewelStates.GOAD, c.level(), c.ticks(), -1);
        JewelStates.put(target, JewelStates.FURY, c.level(), c.ticks(), -1);
        puff(c, ParticleTypes.ANGRY_VILLAGER, target.getBoundingBox().getCenter(), 6);
        return true;
    }

    /** Pays health for harder blows. */
    private static boolean rage(Ctx c) {
        float cost = 2f * c.level();
        if (c.p().getHealth() <= cost + 2f)
            return false;
        c.p().setHealth(c.p().getHealth() - cost);
        JewelStates.put(c.p(), JewelStates.FURY, c.level(), c.ticks(), -1);
        puff(c, ParticleTypes.ANGRY_VILLAGER, c.p().position().add(0, 1.5, 0), 8);
        return true;
    }

    /** A soft blow of half the damage that returns the same to the caster. */
    private static boolean softBlow(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null || !harmable(c, target))
            return false;
        float dealt = c.damage() / 2f;
        target.hurt(c.p().damageSources().indirectMagic(c.p(), c.p()), dealt);
        c.p().heal(dealt);
        puff(c, ParticleTypes.HEART, c.p().position().add(0, 1.5, 0), 4);
        return true;
    }

    /** What is near strikes softer; the caster heals a little. */
    private static boolean calmAll(Ctx c) {
        around(c).forEach(e -> JewelStates.put(e, JewelStates.CALM, c.level(), c.ticks(), -1));
        c.p().heal(c.level());
        puff(c, ParticleTypes.HAPPY_VILLAGER, c.p().position().add(0, 1, 0), 16);
        return true;
    }

    static boolean guardAimed(Ctx c, TagKey<DamageType> tag) {
        LivingEntity target = aimedAt(c);
        if (target == null)
            return false;
        JewelStates.guard(target, tag, c.level(), c.size(), c.ticks());
        puff(c, ParticleTypes.ENCHANT, target.getBoundingBox().getCenter(), 14);
        return true;
    }

    /** A guard on the caster and everything near that is not set against them: players, and creatures that are not hostile to the caster. */
    static boolean guardAll(Ctx c, TagKey<DamageType> tag) {
        JewelStates.guard(c.p(), tag, c.level(), c.size(), c.ticks());
        for (LivingEntity e : Casts.around(c.p(), c.p().position(), c.radius()))
            if (e instanceof Player || !(e instanceof Mob mob) || mob.getTarget() != c.p())
                JewelStates.guard(e, tag, c.level(), c.size(), c.ticks());
        puff(c, ParticleTypes.ENCHANT, c.p().position().add(0, 1, 0), 24);
        return true;
    }

    // ---- Brine, Oleum: Cling, Glaze, Blend, Sift, Adapt, Aloof, Bead, Shed ---------------------------------------------------

    private static boolean stickAimed(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null || !harmable(c, target))
            return false;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, c.ticks(), c.level()));
        puff(c, ParticleTypes.ITEM_SLIME, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    private static boolean stickAll(Ctx c) {
        around(c).forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, c.ticks(), c.level() - 1)));
        puff(c, ParticleTypes.ITEM_SLIME, c.p().position().add(0, 0.5, 0), 20);
        return true;
    }

    private static Vec3 aimPoint(Ctx c) {
        LivingEntity t = aimedAt(c);
        if (t != null)
            return t.position();
        BlockHitResult hit = aimedBlock(c, false);
        return hit == null ? null : Vec3.atBottomCenterOf(hit.getBlockPos().above());
    }

    /** Grease: everything on the patch slides on in the way it was going and burns longer if it burns. */
    private static boolean glaze(Ctx c, Vec3 centre) {
        if (centre == null)
            return false;
        double r = 2 + c.level() / 2d;
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(centre, centre).inflate(r, 1.5, r);
        for (LivingEntity e : c.p().level().getEntitiesOfClass(LivingEntity.class, box, e -> e != c.p() && harmable(c, e))) {
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x * 2.5, v.y, v.z * 2.5);
            e.hurtMarked = true;
            if (e.isOnFire())
                e.igniteForSeconds(c.ticks() / 20f);
        }
        puff(c, ParticleTypes.ITEM_SLIME, centre.add(0, 0.2, 0), 24);
        return true;
    }

    /** Throws the caster's first lasting effect onto the aimed creature. */
    private static boolean throwEffect(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null || !harmable(c, target))
            return false;
        for (MobEffectInstance e : c.p().getActiveEffects())
            if (!e.isInfiniteDuration() && e.getDuration() > 20) {
                target.addEffect(new MobEffectInstance(e));
                puff(c, ParticleTypes.WITCH, target.getBoundingBox().getCenter(), 10);
                return true;
            }
        return false;
    }

    private static boolean shareEffects(Ctx c) {
        List<MobEffectInstance> mine = c.p().getActiveEffects().stream().filter(e -> !e.isInfiniteDuration() && e.getDuration() > 20).toList();
        if (mine.isEmpty())
            return false;
        around(c).forEach(o -> mine.forEach(e -> o.addEffect(new MobEffectInstance(e))));
        puff(c, ParticleTypes.WITCH, c.p().position().add(0, 1, 0), 20);
        return true;
    }

    /** Strips one effect, a harmful one first. */
    private static boolean strip(LivingEntity e) {
        MobEffectInstance pick = null;
        for (MobEffectInstance m : e.getActiveEffects())
            if (pick == null || m.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL)
                pick = m;
        return pick != null && e.removeEffect(pick.getEffect());
    }

    private static boolean stripAimed(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null || !strip(target))
            return false;
        puff(c, ParticleTypes.POOF, target.getBoundingBox().getCenter(), 8);
        return true;
    }

    private static boolean shedHarm(Ctx c) {
        boolean any = false;
        for (MobEffectInstance m : List.copyOf(c.p().getActiveEffects()))
            if (m.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL)
                any |= c.p().removeEffect(m.getEffect());
        puff(c, ParticleTypes.POOF, c.p().position().add(0, 1, 0), 12);
        return any;
    }

    /** The aimed creature's skin hardens against the last kind of damage it took. */
    private static boolean teachSkin(Ctx c) {
        LivingEntity target = aimedAt(c);
        var type = target == null ? null : JewelStates.last(target);
        if (type == null)
            return false;
        JewelStates.guardType(target, type, c.level(), c.size(), c.ticks());
        puff(c, ParticleTypes.ENCHANT, target.getBoundingBox().getCenter(), 14);
        return true;
    }

    private static boolean hardenSelf(Ctx c) {
        var type = JewelStates.last(c.p());
        if (type == null)
            return false;
        JewelStates.guardType(c.p(), type, c.level(), c.size(), c.ticks());
        puff(c, ParticleTypes.ENCHANT, c.p().position().add(0, 1, 0), 14);
        return true;
    }

    private static boolean aloofAimed(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null)
            return false;
        JewelStates.put(target, JewelStates.ALOOF, c.level(), c.ticks() * 2, 1);
        puff(c, ParticleTypes.ENCHANT, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    private static boolean aloofSelf(Ctx c) {
        JewelStates.put(c.p(), JewelStates.ALOOF, c.level(), c.ticks() * 2, 1);
        puff(c, ParticleTypes.ENCHANT, c.p().position().add(0, 1, 0), 10);
        return true;
    }

    /** Dries the aimed creature: fire out, frost off. */
    private static boolean beadAimed(Ctx c) {
        LivingEntity target = aimedAt(c);
        if (target == null)
            return false;
        target.clearFire();
        target.setTicksFrozen(0);
        puff(c, ParticleTypes.SPLASH, target.getBoundingBox().getCenter(), 14);
        return true;
    }

    /** Fluids near the caster are held off for a while: water at level 1, lava too at 2 (applied on the tick, JewelStates). */
    private static boolean hold(Ctx c, int what) {
        JewelStates.put(c.p(), JewelStates.HOLD, what, c.ticks(), -1);
        puff(c, ParticleTypes.SPLASH, c.p().position().add(0, 1, 0), 16);
        return true;
    }

    /** Throws the water and lava back from the aimed spot, flowing and still alike. */
    private static boolean shedAimed(Ctx c) {
        BlockHitResult hit = aimedBlock(c, true);
        if (hit == null)
            return false;
        ServerLevel level = c.p().serverLevel();
        BlockPos centre = hit.getBlockPos();
        int r = 1 + c.level() / 2;
        boolean any = false;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r)))
            if (level.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.LiquidBlock && mayChange(c, pos)) {
                level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), 3);
                any = true;
            }
        if (any)
            puff(c, ParticleTypes.SPLASH, Vec3.atCenterOf(centre), 16);
        return any;
    }
}

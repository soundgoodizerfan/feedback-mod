// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelEffects.Ctx;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelEffects.Effect;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelTuning.Tier;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.modular.attunement.DowseKinds;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The earth and air sides of the jewel casts: Loam and Plastos (Edge, Blunt, Ward, Give, Rigid, Pliant, Bore, Mould, Stand, Roll, the nature
 * guard) and Zephyr and Desmos (Impulse, Pull, Momentum, Stance, Snap, Spring, Free, Hold, Scatter, Lode, Shun, Dowse, the wind guard). Same
 * rules as {@link JewelEffects}: a place, a direction, a strength and a caster; shoves scale with the caster's mass over the target's
 * ({@link BodyMass}); blocks are broken only after the break event has been offered to protection.
 */
final class JewelEarthAir {

    private JewelEarthAir() {
    }

    private static final TagKey<DamageType> ELEMENT_NATURE = TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/loam")),
            ELEMENT_WIND = TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/zephyr"));

    static final Map<String, Effect> TABLE = new HashMap<>();

    private static void put(String key, Tier tier, JewelEffects.Act aimed, JewelEffects.Act burst) {
        TABLE.put(key, new Effect(tier, aimed, burst));
    }

    static {
        // Loam, Plastos
        put("edge", Tier.MEDIUM, c -> shard(c, 1f), c -> allNear(c, 0.5f));
        put("edge_mirror", Tier.MEDIUM, JewelEarthAir::blunt, JewelEarthAir::bluntAll);
        put("ward", Tier.HIGH, JewelEarthAir::noWearAimed, JewelEarthAir::noWearSelf);
        put("ward_mirror", Tier.MEDIUM, c -> state(c, JewelStates.SOFT, true), JewelEarthAir::softAll);
        put("rigid", Tier.MEDIUM, JewelEarthAir::heldAimed, c -> held(c, false));
        put("rigid_mirror", Tier.HIGH, JewelEarthAir::heldAimed, c -> held(c, true));
        put("bore", Tier.HIGH, c -> punch(c, 1.5f), c -> crack(c, true));
        put("bore_mirror", Tier.MEDIUM, c -> punch(c, -1f), c -> crack(c, false));
        put("stand", Tier.LOW, c -> state(c, JewelStates.STAND, true), c -> state(c, JewelStates.STAND, false));
        put("stand_mirror", Tier.LOW, c -> state(c, JewelStates.ROLL, true), c -> state(c, JewelStates.ROLL, false));
        put("ward_loam", Tier.MEDIUM, c -> JewelEffects.guardAimed(c, ELEMENT_NATURE), c -> JewelEffects.guardAll(c, ELEMENT_NATURE));
        put("ward_loam_mirror", Tier.MEDIUM, c -> JewelEffects.guardAimed(c, ELEMENT_NATURE), c -> JewelEffects.guardAll(c, ELEMENT_NATURE));
        // Zephyr, Desmos
        put("impulse", Tier.MEDIUM, c -> shove(c, 1.4), JewelEarthAir::blast);
        put("impulse_mirror", Tier.MEDIUM, JewelEarthAir::pull, JewelEarthAir::drawIn);
        put("momentum", Tier.MEDIUM, JewelEarthAir::launch, c -> speed(c));
        put("momentum_mirror", Tier.MEDIUM, JewelEarthAir::root, JewelEarthAir::unmovable);
        put("snap", Tier.MEDIUM, JewelEarthAir::leap, JewelEarthAir::popOff);
        put("snap_mirror", Tier.MEDIUM, c -> fling(c, 0.9), c -> upSelf(c, 1.0));
        put("free", Tier.MEDIUM, JewelEarthAir::shakeLoose, JewelEarthAir::breakFree);
        put("free_mirror", Tier.LOW, c -> state(c, JewelStates.HOLDFAST, true), c -> state(c, JewelStates.HOLDFAST, false));
        put("scatter", Tier.MEDIUM, JewelEarthAir::flingMetalHeld, JewelEarthAir::throwOff);
        put("scatter_mirror", Tier.LOW, JewelEarthAir::yank, JewelEarthAir::drawItems);
        put("ward_zephyr", Tier.MEDIUM, c -> JewelEffects.guardAimed(c, ELEMENT_WIND), c -> JewelEffects.guardAll(c, ELEMENT_WIND));
        put("ward_zephyr_mirror", Tier.MEDIUM, c -> JewelEffects.guardAimed(c, ELEMENT_WIND), c -> JewelEffects.guardAll(c, ELEMENT_WIND));
        for (String property : new String[] {"magnetic", "dense", "conductive", "flammable"}) {
            put("dowse_" + property, Tier.LOW, c -> shunt(c, property, true), c -> shunt(c, property, false));
            put("dowse_" + property + "_mirror", Tier.LOW, c -> beam(c, property), c -> lightUp(c, property));
        }
    }

    // ---- shared -----------------------------------------------------------------------------------------------------------

    /** The aimed creature, or the caster itself when {@code aimed} is false. */
    private static boolean state(Ctx c, String kind, boolean aimed) {
        LivingEntity who = aimed ? JewelEffects.aimedAt(c) : c.p();
        if (who == null)
            return false;
        JewelStates.put(who, kind, c.level(), c.ticks(), -1);
        JewelEffects.puff(c, ParticleTypes.ENCHANT, who.getBoundingBox().getCenter(), 10);
        return true;
    }

    /** How hard the caster pushes {@code e}: the caster's mass over its own, between a fifth and twice. */
    private static double mass(Ctx c, Entity e) {
        return Math.max(0.2, Math.min(2.0, BodyMass.of(c.p()) / Math.max(1f, BodyMass.of(e))));
    }

    private static void push(Entity e, Vec3 by) {
        e.setDeltaMovement(e.getDeltaMovement().add(by));
        e.hurtMarked = true;
    }

    private static Vec3 away(Ctx c, Entity e) {
        Vec3 d = e.position().subtract(c.p().position());
        return new Vec3(d.x, 0, d.z).lengthSqr() < 1e-4 ? c.p().getLookAngle() : new Vec3(d.x, 0, d.z).normalize();
    }

    private static boolean allNear(Ctx c, float share) {
        for (LivingEntity e : JewelEffects.around(c)) {
            e.hurt(c.p().damageSources().playerAttack(c.p()), c.damage() * share);
        }
        JewelEffects.puff(c, ParticleTypes.CRIT, c.p().position().add(0, 1, 0), 30);
        return true;
    }

    // ---- Loam, Plastos ----------------------------------------------------------------------------------------------------------

    private static boolean shard(Ctx c, float share) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        target.hurt(c.p().damageSources().playerAttack(c.p()), c.damage() * share);
        JewelEffects.puff(c, ParticleTypes.CRIT, target.getBoundingBox().getCenter(), 12);
        return true;
    }

    private static boolean blunt(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        target.hurt(c.p().damageSources().playerAttack(c.p()), c.damage() / 4f);
        CombatTicker.stagger(target, c.ticks() / 4, 0.8);
        JewelEffects.puff(c, ParticleTypes.POOF, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    private static boolean bluntAll(Ctx c) {
        List<LivingEntity> near = JewelEffects.around(c);
        near.forEach(e -> CombatTicker.stagger(e, c.ticks() / 4, 0.8));
        JewelEffects.puff(c, ParticleTypes.POOF, c.p().position().add(0, 1, 0), 24);
        return !near.isEmpty();
    }

    private static final EquipmentSlot[] GEAR = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static boolean noWear(LivingEntity who, Ctx c) {
        boolean any = false;
        for (EquipmentSlot slot : GEAR)
            if (!who.getItemBySlot(slot).isEmpty()) {
                JewelStates.mark(who.getItemBySlot(slot), "nowear", c.ticks());
                any = true;
            }
        JewelEffects.puff(c, ParticleTypes.ENCHANT, who.getBoundingBox().getCenter(), 10);
        return any;
    }

    private static boolean noWearAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        return target != null && noWear(target, c);
    }

    private static boolean noWearSelf(Ctx c) {
        return noWear(c.p(), c);
    }

    /** Everything near lands soft; the caster's armour pays a point of wear for it. */
    private static boolean softAll(Ctx c) {
        JewelStates.put(c.p(), JewelStates.SOFT, c.level(), c.ticks(), -1);
        JewelEffects.around(c).forEach(e -> JewelStates.put(e, JewelStates.SOFT, c.level(), c.ticks(), -1));
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack piece = c.p().getItemBySlot(slot);
            if (!piece.isEmpty() && piece.isDamageableItem())
                piece.setDamageValue(piece.getDamageValue() + ModularStacks.cap(piece, 1));
        }
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position().add(0, 0.2, 0), 20);
        return true;
    }

    /** The aimed creature's held item works despite wear for a while. */
    private static boolean heldAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || target.getMainHandItem().isEmpty())
            return false;
        JewelStates.mark(target.getMainHandItem(), "held", c.ticks());
        JewelEffects.puff(c, ParticleTypes.ENCHANT, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    /** All the caster carries (or all it wears) works despite wear for a while. */
    private static boolean held(Ctx c, boolean worn) {
        boolean any = false;
        if (worn) {
            for (EquipmentSlot slot : GEAR)
                if (!c.p().getItemBySlot(slot).isEmpty()) {
                    JewelStates.mark(c.p().getItemBySlot(slot), "held", c.ticks());
                    any = true;
                }
        } else
            for (ItemStack s : c.p().getInventory().items)
                if (!s.isEmpty()) {
                    JewelStates.mark(s, "held", c.ticks());
                    any = true;
                }
        JewelEffects.puff(c, ParticleTypes.ENCHANT, c.p().position().add(0, 1, 0), 14);
        return any;
    }

    /** Breaks {@code pos} for the caster if protection allows it; {@code false} when something forbids it. */
    private static boolean breakAt(Ctx c, BlockPos pos) {
        ServerLevel level = c.p().serverLevel();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || !JewelEffects.mayChange(c, pos))
            return false;
        if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, c.p())).isCanceled())
            return false;
        return level.destroyBlock(pos, true, c.p());
    }

    /** The hardest block a cast breaks: tougher with the acting level. */
    private static float hardest(Ctx c) {
        return 2f + 2.5f * c.level();
    }

    /** {@code hardMin} over 0: a hard block at least that hard is punched; negative: a soft block (under one) is scooped. */
    private static boolean punch(Ctx c, float hardMin) {
        BlockHitResult hit = JewelEffects.aimedBlock(c, false);
        if (hit == null)
            return false;
        float hardness = c.p().level().getBlockState(hit.getBlockPos()).getDestroySpeed(c.p().level(), hit.getBlockPos());
        if (hardMin > 0 ? hardness < hardMin || hardness > hardest(c) : hardness < 0 || hardness >= 1f)
            return false;
        boolean broke = breakAt(c, hit.getBlockPos());
        if (broke)
            JewelEffects.puff(c, ParticleTypes.POOF, Vec3.atCenterOf(hit.getBlockPos()), 10);
        return broke;
    }

    /** The nearest few hard (or soft) blocks around the caster are cracked. */
    private static boolean crack(Ctx c, boolean hard) {
        BlockPos at = c.p().blockPosition();
        int r = 1 + c.level() / 2 + 1, most = hard ? 2 + c.level() : 6 + 3 * c.level(), n = 0;
        ServerLevel level = c.p().serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 2, r))) {
            if (n >= most)
                break;
            float hardness = level.getBlockState(pos).getDestroySpeed(level, pos);
            boolean fits = hard ? hardness >= 1.5f && hardness <= hardest(c) : hardness >= 0 && hardness < 1f;
            if (fits && !pos.equals(at) && !pos.equals(at.above()) && breakAt(c, pos.immutable()))
                n++;
        }
        JewelEffects.puff(c, ParticleTypes.POOF, c.p().position().add(0, 1, 0), 20);
        return n > 0;
    }

    // ---- Zephyr, Desmos ---------------------------------------------------------------------------------------------------------

    private static boolean shove(Ctx c, double base) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        push(target, away(c, target).scale(base * mass(c, target) * (0.5 + 0.25 * c.level())).add(0, 0.2, 0));
        JewelEffects.puff(c, ParticleTypes.CLOUD, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    /** Blasts all near away; the caster's own fall is softened for a while. */
    private static boolean blast(Ctx c) {
        for (LivingEntity e : JewelEffects.around(c))
            push(e, away(c, e).scale(1.0 * mass(c, e) * (0.5 + 0.25 * c.level())).add(0, 0.3, 0));
        JewelStates.put(c.p(), JewelStates.SOFT, c.level(), c.ticks(), -1);
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position().add(0, 0.5, 0), 30);
        return true;
    }

    /** Drags a lighter target to the caster, or the caster to a heavier one. */
    private static boolean pull(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        Vec3 toCaster = c.p().position().subtract(target.position()).normalize();
        double k = 0.9 + 0.25 * c.level();
        if (BodyMass.of(target) <= BodyMass.of(c.p()))
            push(target, toCaster.scale(k * mass(c, target)).add(0, 0.2, 0));
        else
            push(c.p(), toCaster.scale(-k / Math.max(0.5, mass(c, target))).add(0, 0.2, 0));
        JewelEffects.puff(c, ParticleTypes.CLOUD, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    private static boolean drawIn(Ctx c) {
        for (LivingEntity e : JewelEffects.around(c))
            push(e, c.p().position().subtract(e.position()).normalize().scale(0.8 * mass(c, e)).add(0, 0.1, 0));
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position().add(0, 1, 0), 24);
        return true;
    }

    private static boolean launch(Ctx c) {
        push(c.p(), c.p().getLookAngle().scale(1.1 + 0.3 * c.level()));
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position(), 12);
        return true;
    }

    private static boolean speed(Ctx c) {
        c.p().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, c.ticks(), Math.max(0, c.level() - 1)));
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position(), 12);
        return true;
    }

    /** The aimed creature's footing is rooted: slow, and no knockback. */
    private static boolean root(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, c.ticks(), 3));
        JewelStates.put(target, JewelStates.STAND, c.level(), c.ticks(), -1);
        JewelEffects.puff(c, ParticleTypes.POOF, target.position(), 10);
        return true;
    }

    private static boolean unmovable(Ctx c) {
        c.p().addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, c.ticks(), Math.max(0, c.level() - 1)));
        JewelStates.put(c.p(), JewelStates.STAND, c.level(), c.ticks(), -1);
        JewelEffects.puff(c, ParticleTypes.POOF, c.p().position(), 12);
        return true;
    }

    /** A flat leap along the look. */
    private static boolean leap(Ctx c) {
        Vec3 look = c.p().getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        push(c.p(), flat.scale(1.0 + 0.25 * c.level()).add(0, 0.25, 0));
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position(), 12);
        return true;
    }

    private static boolean popOff(Ctx c) {
        List<LivingEntity> near = JewelEffects.around(c);
        near.forEach(e -> push(e, new Vec3(0, 0.5 + 0.1 * c.level(), 0)));
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position(), 20);
        return !near.isEmpty();
    }

    private static boolean fling(Ctx c, double up) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        push(target, new Vec3(0, (up + 0.2 * c.level()) * mass(c, target), 0));
        JewelEffects.puff(c, ParticleTypes.CLOUD, target.position(), 10);
        return true;
    }

    private static boolean upSelf(Ctx c, double up) {
        push(c.p(), new Vec3(0, up + 0.25 * c.level(), 0));
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position(), 12);
        return true;
    }

    /** What the creature holds falls out of its hand at its feet. */
    private static boolean dropHeld(Ctx c, LivingEntity e, Vec3 toward) {
        ItemStack held = e.getMainHandItem();
        if (held.isEmpty())
            return false;
        ItemStack out = held.copy();
        e.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ItemEntity drop = new ItemEntity(e.level(), e.getX(), e.getEyeY() - 0.3, e.getZ(), out);
        drop.setPickUpDelay(20);
        if (toward != null)
            drop.setDeltaMovement(toward);
        e.level().addFreshEntity(drop);
        return true;
    }

    private static boolean shakeLoose(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target) || !dropHeld(c, target, null))
            return false;
        JewelEffects.puff(c, ParticleTypes.CLOUD, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    /** Frees the caster from slowing grabs and webs close about it. */
    private static boolean breakFree(Ctx c) {
        c.p().removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        BlockPos at = c.p().blockPosition();
        ServerLevel level = c.p().serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 2, 1)))
            if (level.getBlockState(pos).is(Blocks.COBWEB) && JewelEffects.mayChange(c, pos))
                level.destroyBlock(pos, false);
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position().add(0, 1, 0), 16);
        return true;
    }

    private static boolean metal(ItemStack s) {
        return !s.isEmpty() && DowseKinds.hasItem("conductive", s);
    }

    private static boolean flingMetalHeld(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target) || !metal(target.getMainHandItem()))
            return false;
        boolean dropped = dropHeld(c, target, away(c, target).scale(1.2).add(0, 0.3, 0));
        JewelEffects.puff(c, ParticleTypes.CLOUD, target.getBoundingBox().getCenter(), 10);
        return dropped;
    }

    /** Arrows, tridents and loose metal near are thrown off. */
    private static boolean throwOff(Ctx c) {
        AABB box = c.p().getBoundingBox().inflate(c.radius());
        boolean any = false;
        for (Entity e : c.p().level().getEntities(c.p(), box, e -> e instanceof Projectile || e instanceof ItemEntity item && metal(item.getItem()))) {
            push(e, away(c, e).scale(1.4).add(0, 0.2, 0));
            any = true;
        }
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position().add(0, 1, 0), 20);
        return any;
    }

    /** The loose item nearest the look within reach, or null. */
    private static ItemEntity itemAhead(Ctx c) {
        Vec3 eye = c.p().getEyePosition(), look = c.p().getLookAngle();
        ItemEntity best = null;
        double bestDot = JewelTuning.AIM_DOT - 0.05;
        for (ItemEntity item : c.p().level().getEntitiesOfClass(ItemEntity.class, c.p().getBoundingBox().inflate(JewelTuning.AIM_RANGE))) {
            Vec3 to = item.position().subtract(eye);
            double dot = to.normalize().dot(look);
            if (dot > bestDot && to.length() < JewelTuning.AIM_RANGE) {
                best = item;
                bestDot = dot;
            }
        }
        return best;
    }

    /** Yanks the aimed loose item, or a metal weapon out of the aimed hand, toward the caster. */
    private static boolean yank(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target != null && JewelEffects.harmable(c, target) && metal(target.getMainHandItem())) {
            boolean dropped = dropHeld(c, target, c.p().position().subtract(target.position()).normalize().scale(0.9).add(0, 0.2, 0));
            JewelEffects.puff(c, ParticleTypes.CLOUD, target.getBoundingBox().getCenter(), 10);
            return dropped;
        }
        ItemEntity item = itemAhead(c);
        if (item == null)
            return false;
        push(item, c.p().position().subtract(item.position()).normalize().scale(1.1).add(0, 0.2, 0));
        return true;
    }

    private static boolean drawItems(Ctx c) {
        AABB box = c.p().getBoundingBox().inflate(c.radius());
        List<ItemEntity> items = c.p().level().getEntitiesOfClass(ItemEntity.class, box);
        items.forEach(i -> push(i, c.p().position().subtract(i.position()).normalize().scale(0.9).add(0, 0.2, 0)));
        JewelEffects.puff(c, ParticleTypes.CLOUD, c.p().position().add(0, 1, 0), 16);
        return !items.isEmpty();
    }

    /** Shoves the loose items of {@code property} away where aimed (or from around the caster). */
    private static boolean shunt(Ctx c, String property, boolean aimed) {
        Vec3 centre;
        if (aimed) {
            BlockHitResult hit = JewelEffects.aimedBlock(c, false);
            ItemEntity ahead = itemAhead(c);
            centre = ahead != null ? ahead.position() : hit == null ? null : Vec3.atCenterOf(hit.getBlockPos());
            if (centre == null)
                return false;
        } else
            centre = c.p().position();
        double r = aimed ? 3 : c.radius();
        List<ItemEntity> items = c.p().level().getEntitiesOfClass(ItemEntity.class, new AABB(centre, centre).inflate(r),
                i -> DowseKinds.hasItem(property, i.getItem()));
        for (ItemEntity i : items) {
            Vec3 d = i.position().subtract(centre);
            push(i, new Vec3(d.x, 0, d.z).normalize().scale(1.1).add(0, 0.3, 0));
        }
        JewelEffects.puff(c, ParticleTypes.CLOUD, centre, 12);
        return !items.isEmpty();
    }

    /** A beam to the nearest block of {@code property} along the look: a line of sparks, and its distance said. */
    private static boolean beam(Ctx c, String property) {
        BlockPos found = DowseKinds.nearest(c.p().level(), c.p().blockPosition(), property, 8 + 4 * c.level());
        if (found == null) {
            c.p().displayClientMessage(net.minecraft.network.chat.Component.translatable("feedback.jewel.dowse.none"), true);
            return false;
        }
        Vec3 from = c.p().getEyePosition(), to = Vec3.atCenterOf(found);
        for (int i = 1; i <= 12; i++)
            JewelEffects.puff(c, ParticleTypes.END_ROD, from.lerp(to, i / 12.0), 1);
        c.p().displayClientMessage(net.minecraft.network.chat.Component.translatable("feedback.jewel.dowse.found",
                (int) Math.round(Math.sqrt(found.distToCenterSqr(from.x, from.y, from.z)))), true);
        return true;
    }

    /** Every block of {@code property} within reach shows in sparks (the nearest few dozen). */
    private static boolean lightUp(Ctx c, String property) {
        BlockPos at = c.p().blockPosition();
        int r = (int) Math.min(12, Math.ceil(c.radius() * 2)), n = 0;
        ServerLevel level = c.p().serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r)))
            if (n < 48 && DowseKinds.hasBlock(property, level.getBlockState(pos).getBlock())) {
                JewelEffects.puff(c, ParticleTypes.END_ROD, Vec3.atCenterOf(pos), 3);
                n++;
            }
        c.p().displayClientMessage(net.minecraft.network.chat.Component.translatable("feedback.jewel.dowse.count", n), true);
        return n > 0;
    }
}

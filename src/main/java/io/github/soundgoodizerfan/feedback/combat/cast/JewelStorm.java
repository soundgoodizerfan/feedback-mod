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
import io.github.soundgoodizerfan.feedback.modular.attunement.ChargeKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.ConductKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.RingKinds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Fulgur and Obex sides of the jewel casts: Charge, Drain, Conduct, Baffle, Grudge, Calm, Piezo, Spend, Ring, Hush, Gauge and the lightning
 * guard. Charge is the one a Charge tool already keeps ({@link ChargeKinds}): a cast spends what the caster carries, so with none carried
 * the stored-charge casts do nothing and cost nothing.
 */
final class JewelStorm {

    private JewelStorm() {
    }

    /** Charge a cast spends at most, per acting level; and the damage a point of it does. */
    private static final float SPEND_PER_LEVEL = 8f, DAMAGE_PER_CHARGE = 0.5f;

    static final Map<String, Effect> TABLE = new HashMap<>();

    private static final TagKey<DamageType> ELEMENT_LIGHTNING = TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/fulgur"));

    private static void put(String key, Tier tier, JewelEffects.Act aimed, JewelEffects.Act burst) {
        TABLE.put(key, new Effect(tier, aimed, burst));
    }

    static {
        put("charge", Tier.MEDIUM, JewelStorm::spark, c -> discharge(c, false));
        put("charge_mirror", Tier.MEDIUM, JewelStorm::drainAimed, JewelStorm::drainAll);
        put("conduct", Tier.HIGH, JewelStorm::bolt, JewelStorm::becomeRod);
        put("conduct_mirror", Tier.LOW, JewelStorm::earth, JewelStorm::insulate);
        put("grudge", Tier.MEDIUM, JewelStorm::blow, c -> discharge(c, true));
        put("grudge_mirror", Tier.MEDIUM, JewelStorm::settle, JewelStorm::cleanse);
        put("piezo", Tier.MEDIUM, JewelStorm::jolt, JewelStorm::arcBack);
        put("piezo_mirror", Tier.MEDIUM, JewelStorm::force, JewelStorm::stiffen);
        put("ring", Tier.LOW, JewelStorm::bellAimed, JewelStorm::clang);
        put("ring_mirror", Tier.MEDIUM, JewelStorm::hushAimed, JewelStorm::hushSelf);
        put("gauge", Tier.LOW, JewelStorm::readAimed, JewelStorm::readAll);
        put("ward_fulgur", Tier.MEDIUM, c -> JewelEffects.guardAimed(c, ELEMENT_LIGHTNING), c -> JewelEffects.guardAll(c, ELEMENT_LIGHTNING));
        put("ward_fulgur_mirror", Tier.MEDIUM, c -> JewelEffects.guardAimed(c, ELEMENT_LIGHTNING), c -> JewelEffects.guardAll(c, ELEMENT_LIGHTNING));
    }

    private static float spend(Ctx c) {
        return ChargeKinds.draw(c.p(), ItemStack.EMPTY, SPEND_PER_LEVEL * c.level());
    }

    private static boolean shock(Ctx c, LivingEntity e, float damage) {
        return e.hurt(c.p().damageSources().lightningBolt(), damage);
    }

    private static boolean wearsMetal(LivingEntity e) {
        for (ItemStack s : e.getArmorSlots())
            if (!s.isEmpty() && io.github.soundgoodizerfan.feedback.modular.attunement.DowseKinds.hasItem("conductive", s))
                return true;
        return false;
    }

    /** A spark at the aimed creature that then jumps from it to the nearest creatures in metal, a link per level. */
    private static boolean spark(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        shock(c, target, c.damage());
        LivingEntity from = target;
        java.util.Set<LivingEntity> hit = new java.util.HashSet<>(List.of(target, c.p()));
        for (int i = 0; i < c.level(); i++) {
            LivingEntity next = null;
            double best = 16;
            for (LivingEntity e : from.level().getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(4)))
                if (!hit.contains(e) && wearsMetal(e) && JewelEffects.harmable(c, e) && e.distanceToSqr(from) < best) {
                    next = e;
                    best = e.distanceToSqr(from);
                }
            if (next == null)
                break;
            shock(c, next, c.damage() * 0.6f);
            JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, next.getBoundingBox().getCenter(), 10);
            hit.add(next);
            from = next;
        }
        JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, target.getBoundingBox().getCenter(), 14);
        return true;
    }

    /** Spends carried charge on everything near (the whole of it for Grudge). */
    private static boolean discharge(Ctx c, boolean all) {
        float drawn = spend(c);
        if (drawn <= 0f)
            return false;
        List<LivingEntity> near = JewelEffects.around(c);
        float each = drawn * DAMAGE_PER_CHARGE / Math.max(1, near.size()) * (all ? 1.5f : 1f);
        near.forEach(e -> shock(c, e, Math.max(1f, each)));
        JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, c.p().position().add(0, 1, 0), 40);
        return true;
    }

    /** Takes the charge the aimed creature carries and puts it on the caster's meter. */
    private static boolean drainAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        float taken = drainFrom(c, target);
        JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, target.getBoundingBox().getCenter(), 10);
        return taken > 0f;
    }

    private static float drainFrom(Ctx c, LivingEntity target) {
        float taken = ChargeKinds.draw(target, ItemStack.EMPTY, SPEND_PER_LEVEL * c.level());
        if (taken > 0f)
            ChargeKinds.give(c.p(), taken);
        return taken;
    }

    private static boolean drainAll(Ctx c) {
        float sum = 0f;
        for (LivingEntity e : JewelEffects.around(c))
            sum += drainFrom(c, e);
        JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, c.p().position().add(0, 1, 0), 24);
        return sum > 0f;
    }

    /** A bolt where aimed in a storm under open sky; elsewhere a short arc at the aimed creature. */
    private static boolean bolt(Ctx c) {
        Vec3 at = null;
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target != null)
            at = target.position();
        else {
            BlockHitResult hit = JewelEffects.aimedBlock(c, false);
            if (hit != null)
                at = Vec3.atBottomCenterOf(hit.getBlockPos().above());
        }
        if (at == null)
            return false;
        var level = c.p().serverLevel();
        if (level.isThundering() && level.canSeeSky(BlockPos.containing(at))) {
            ConductKinds.strike(c.p(), ItemStack.EMPTY, at);
            return true;
        }
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        shock(c, target, c.damage() * 0.7f);
        JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, target.getBoundingBox().getCenter(), 14);
        return true;
    }

    /** Lightning near is drawn to the caster, who takes none of it and keeps its charge. */
    private static boolean becomeRod(Ctx c) {
        JewelStates.put(c.p(), JewelStates.ROD, c.level(), c.ticks(), -1);
        var level = c.p().serverLevel();
        if (level.isRaining() && level.canSeeSky(c.p().blockPosition()))
            ConductKinds.strike(c.p(), ItemStack.EMPTY, c.p().position());
        JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, c.p().position().add(0, 1, 0), 24);
        return true;
    }

    /** Earths a creature: its charge is lost and it takes no lightning for a while. */
    private static boolean earth(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null)
            return false;
        ChargeKinds.draw(target, ItemStack.EMPTY, Float.MAX_VALUE);
        insulateOne(c, target);
        JewelEffects.puff(c, ParticleTypes.SMOKE, target.getBoundingBox().getCenter(), 10);
        return true;
    }

    private static void insulateOne(Ctx c, LivingEntity e) {
        JewelStates.put(e, "guard_" + DamageTypeTags.IS_LIGHTNING.location(), 100, c.ticks(), -1);
        JewelStates.put(e, "guard_" + ELEMENT_LIGHTNING.location(), 100, c.ticks(), -1);
    }

    private static boolean insulate(Ctx c) {
        insulateOne(c, c.p());
        JewelEffects.puff(c, ParticleTypes.SMOKE, c.p().position().add(0, 1, 0), 14);
        return true;
    }

    /** Charge carried, spent as one blow at the aimed creature. */
    private static boolean blow(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        float drawn = spend(c);
        if (drawn <= 0f)
            return false;
        shock(c, target, Math.max(1f, drawn * DAMAGE_PER_CHARGE * 1.5f));
        JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, target.getBoundingBox().getCenter(), 16);
        return true;
    }

    /** Settles a creature: it drops its anger. */
    private static boolean settle(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null)
            return false;
        target.setLastHurtByMob(null);
        if (target instanceof Mob mob) {
            mob.setTarget(null);
            mob.setAggressive(false);
        }
        JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, target.getBoundingBox().getCenter(), 8);
        return true;
    }

    private static boolean cleanse(Ctx c) {
        boolean any = false;
        for (var effect : List.of(MobEffects.POISON, MobEffects.CONFUSION, MobEffects.WEAKNESS, MobEffects.HUNGER))
            any |= c.p().removeEffect(effect);
        JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, c.p().position().add(0, 1, 0), 12);
        return any;
    }

    /** A jolt as large as half the last blow the caster took. */
    private static boolean jolt(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        float last = JewelStates.lastAmount(c.p());
        if (target == null || !JewelEffects.harmable(c, target) || last <= 0f)
            return false;
        shock(c, target, Math.max(1f, last * 0.5f * (1f + c.size() / 2f)));
        JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, target.getBoundingBox().getCenter(), 14);
        return true;
    }

    /** Arcs back at everything that struck the caster in the last ten seconds. */
    private static boolean arcBack(Ctx c) {
        float last = JewelStates.lastAmount(c.p());
        boolean any = false;
        for (LivingEntity by : JewelStates.struckBy(c.p(), 200))
            if (by.distanceTo(c.p()) <= JewelTuning.AIM_RANGE && JewelEffects.harmable(c, by) && last > 0f) {
                shock(c, by, Math.max(1f, last * 0.4f));
                JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, by.getBoundingBox().getCenter(), 10);
                any = true;
            }
        return any;
    }

    /** Spends carried charge as force: a heavy blow that throws the aimed creature back. */
    private static boolean force(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        float drawn = spend(c);
        if (drawn <= 0f)
            return false;
        target.hurt(c.p().damageSources().indirectMagic(c.p(), c.p()), Math.max(1f, drawn * DAMAGE_PER_CHARGE * 2f));
        Vec3 d = target.position().subtract(c.p().position());
        target.setDeltaMovement(target.getDeltaMovement().add(new Vec3(d.x, 0, d.z).normalize().scale(
                Math.min(2.0, drawn / 8.0 * Math.max(0.2, Math.min(2.0, BodyMass.of(c.p()) / Math.max(1f, BodyMass.of(target))))))));
        target.hurtMarked = true;
        return true;
    }

    /** Spends carried charge to stiffen: less damage taken for a while. */
    private static boolean stiffen(Ctx c) {
        float drawn = spend(c);
        if (drawn <= 0f)
            return false;
        c.p().addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, c.ticks(), Math.min(3, (int) (drawn / 8f))));
        JewelEffects.puff(c, ParticleTypes.ELECTRIC_SPARK, c.p().position().add(0, 1, 0), 20);
        return true;
    }

    /** A bell strike at {@code at}: it carries as a vibration and calls unaroused hostile mobs in earshot. */
    private static void bell(Ctx c, Vec3 at) {
        var level = c.p().serverLevel();
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2f, 1f);
        level.gameEvent(c.p(), GameEvent.EXPLODE, at);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(at, at).inflate(8d * c.level()),
                m -> m instanceof net.minecraft.world.entity.monster.Enemy && m.getTarget() == null))
            mob.getNavigation().moveTo(at.x, at.y, at.z, 1.0);
    }

    private static boolean bellAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        BlockHitResult hit = target == null ? JewelEffects.aimedBlock(c, false) : null;
        Vec3 at = target != null ? target.position() : hit == null ? null : Vec3.atCenterOf(hit.getBlockPos());
        if (at == null)
            return false;
        bell(c, at);
        JewelEffects.puff(c, ParticleTypes.NOTE, at.add(0, 1, 0), 6);
        return true;
    }

    /** A clang that staggers what is near and gives the caster away. */
    private static boolean clang(Ctx c) {
        bell(c, c.p().position());
        JewelEffects.around(c).forEach(e -> CombatTicker.stagger(e, c.ticks() / 6, 0.8));
        JewelEffects.puff(c, ParticleTypes.NOTE, c.p().position().add(0, 2, 0), 8);
        return true;
    }

    private static boolean hushAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null)
            return false;
        RingKinds.hushFor(target, c.ticks());
        JewelEffects.puff(c, ParticleTypes.SMOKE, target.getBoundingBox().getCenter(), 8);
        return true;
    }

    private static boolean hushSelf(Ctx c) {
        RingKinds.hushFor(c.p(), c.ticks());
        JewelEffects.puff(c, ParticleTypes.SMOKE, c.p().position().add(0, 1, 0), 12);
        return true;
    }

    /** Names a creature in words: health, armour, mass and its effects. */
    private static Component read(LivingEntity e) {
        StringBuilder effects = new StringBuilder();
        for (MobEffectInstance m : e.getActiveEffects())
            effects.append(effects.isEmpty() ? "" : ", ").append(m.getEffect().value().getDisplayName().getString()).append(' ').append(m.getAmplifier() + 1);
        return Component.translatable("feedback.jewel.gauge.creature", e.getDisplayName(), Math.round(e.getHealth()), Math.round(e.getMaxHealth()),
                Math.round(e.getArmorValue()), Math.round(BodyMass.of(e)), effects.isEmpty() ? Component.translatable("feedback.jewel.gauge.none") : effects.toString());
    }

    private static boolean readAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target != null) {
            c.p().displayClientMessage(read(target), false);
            return true;
        }
        BlockHitResult hit = JewelEffects.aimedBlock(c, false);
        if (hit == null)
            return false;
        var state = c.p().level().getBlockState(hit.getBlockPos());
        c.p().displayClientMessage(Component.translatable("feedback.jewel.gauge.block", state.getBlock().getName(),
                state.getDestroySpeed(c.p().level(), hit.getBlockPos())), false);
        return true;
    }

    private static boolean readAll(Ctx c) {
        List<LivingEntity> near = JewelEffects.around(c);
        near.stream().limit(6).forEach(e -> c.p().displayClientMessage(read(e), false));
        if (near.size() > 6)
            c.p().displayClientMessage(Component.translatable("feedback.jewel.gauge.more", near.size() - 6), false);
        return !near.isEmpty();
    }
}

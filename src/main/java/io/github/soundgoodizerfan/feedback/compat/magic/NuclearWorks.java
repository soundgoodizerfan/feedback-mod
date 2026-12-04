// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.Later;
import io.github.soundgoodizerfan.feedback.core.hazard.Hazards;
import io.github.soundgoodizerfan.feedback.registry.FEffects;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What the nuclear spells do in the world, whichever magic mod casts them. */
public final class NuclearWorks {

    private NuclearWorks() {
    }

    /** Nuclear magic's damage: magic to a ward or a deflector. Its neutron half goes through armour. */
    public static final ResourceKey<DamageType> MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("feedback", "nuclear_magic"));
    public static final ResourceKey<DamageType> NEUTRON = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("feedback", "neutron"));

    private static final ParticleOptions GLOW = new DustParticleOptions(new Vector3f(0.45f, 1f, 0.3f), 1f);
    private static final ParticleOptions CHERENKOV = new DustParticleOptions(new Vector3f(0.25f, 0.55f, 1f), 1.2f);

    static boolean own(Work w, LivingEntity body) {
        return body instanceof Raised raised && raised.raisedBy(w.caster());
    }

    static void hurt(Work w, LivingEntity target, float damage) {
        if (!own(w, target))
            target.hurt(w.source(), damage);
    }

    static void sound(Work w, Vec3 at, net.minecraft.sounds.SoundEvent event, float pitch) {
        w.level().playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, 1f, pitch);
    }

    public static Vec3 end(Work w, double range) {
        HitResult hit = Aim.any(w.caster(), range * w.range());
        return hit.getLocation();
    }

    public static void alphaDart(Work w) {
        LivingEntity hit = Aim.living(w.caster(), MagicTuning.DART_RANGE * w.range());
        Aim.trail(w.level(), w.caster().getEyePosition(), end(w, MagicTuning.DART_RANGE), ParticleTypes.CRIT, 0.6);
        sound(w, w.caster().position(), SoundEvents.CROSSBOW_SHOOT, 1.8f);
        if (hit != null) {
            hurt(w, hit, w.damage());
            Dose.give(hit, MagicTuning.DART_DOSE * w.power());
        }
    }

    public static void betaSpray(Work w) {
        Vec3 eye = w.caster().getEyePosition(), look = w.caster().getLookAngle();
        for (int i = 0; i < 40; i++) {
            Vec3 d = look.add(w.level().random.nextGaussian() * 0.25, w.level().random.nextGaussian() * 0.25, w.level().random.nextGaussian() * 0.25);
            w.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, eye.x + d.x, eye.y + d.y - 0.2, eye.z + d.z, 0, d.x, d.y, d.z, 0.8);
        }
        sound(w, eye, SoundEvents.FIREWORK_ROCKET_BLAST, 2f);
        for (LivingEntity hit : near(w, eye, MagicTuning.CONE_RANGE)) {
            Vec3 to = hit.getBoundingBox().getCenter().subtract(eye);
            if (to.normalize().dot(look) < MagicTuning.CONE_COS || !w.caster().hasLineOfSight(hit))
                continue;
            hurt(w, hit, w.damage());
            Dose.give(hit, MagicTuning.SPRAY_DOSE * w.power());
        }
    }

    /** A gamma beam from the caster's eye along {@code way}, through every body in its line. */
    public static void gammaLance(Work w, Vec3 way, float damage, float dose) {
        double range = MagicTuning.BEAM_RANGE * w.range();
        Aim.trail(w.level(), w.caster().getEyePosition(), Aim.block(w.caster(), way, range, ClipContext.Fluid.NONE).getLocation(), GLOW, 0.25);
        sound(w, w.caster().position(), SoundEvents.BEACON_DEACTIVATE, 2f);
        for (LivingEntity hit : Aim.line(w.caster(), way, range, 0.2)) {
            hurt(w, hit, damage);
            Dose.give(hit, dose * w.power());
        }
    }

    /** The beam's glow alone. */
    static void beamTrail(Work w, Vec3 way) {
        Aim.trail(w.level(), w.caster().getEyePosition(), Aim.block(w.caster(), way, MagicTuning.BEAM_RANGE * w.range(), ClipContext.Fluid.NONE).getLocation(), GLOW, 0.5);
    }

    public static void neutronBolt(Work w) {
        LivingEntity hit = Aim.living(w.caster(), MagicTuning.BOLT_RANGE * w.range());
        Aim.trail(w.level(), w.caster().getEyePosition(), end(w, MagicTuning.BOLT_RANGE), ParticleTypes.END_ROD, 0.5);
        sound(w, w.caster().position(), SoundEvents.TRIDENT_THROW.value(), 1.6f);
        if (hit == null)
            return;
        if (!own(w, hit))
            hit.hurt(Hazards.source(w.level(), NEUTRON, w.caster()), w.damage() * MagicTuning.NEUTRON_THROUGH);
        hit.invulnerableTime = 0;
        hurt(w, hit, w.damage() * (1 - MagicTuning.NEUTRON_THROUGH));
        Dose.give(hit, MagicTuning.BOLT_DOSE * w.power());
        Dose.sicken(hit, Math.round(MagicTuning.NEUTRON_SICK_TICKS * w.power()));
    }

    public static void criticalityFlash(Work w) {
        Vec3 at = w.caster().getBoundingBox().getCenter();
        w.level().sendParticles(CHERENKOV, at.x, at.y, at.z, 300, 2.2, 1.2, 2.2, 0);
        w.level().sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        sound(w, at, SoundEvents.BEACON_ACTIVATE, 2f);
        for (LivingEntity hit : near(w, at, MagicTuning.FLASH_RADIUS * w.radius())) {
            hurt(w, hit, w.damage());
            hit.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40));
            Dose.give(hit, MagicTuning.FLASH_DOSE * w.power());
        }
        Dose.give(w.caster(), MagicTuning.FLASH_SELF_DOSE);
    }

    public static void falloutCloud(Work w) {
        Vec3 at = end(w, MagicTuning.AIM_RANGE);
        sound(w, at, SoundEvents.PUFFER_FISH_BLOW_OUT, 0.5f);
        zone(w, at, MagicTuning.CLOUD_RADIUS * w.radius(), Math.round(MagicTuning.CLOUD_TICKS * w.duration()), GLOW, 60, hit -> {
            hurt(w, hit, w.damage() * 0.25f);
            Dose.give(hit, MagicTuning.CLOUD_DOSE * w.power());
        });
    }

    public static void chainReaction(Work w) {
        LivingEntity hit = Aim.living(w.caster(), MagicTuning.BOLT_RANGE * w.range());
        if (hit == null)
            return;
        chain(w, w.caster().getEyePosition(), hit, w.damage(), new HashSet<>(), MagicTuning.CHAIN_JUMPS);
    }

    private static void chain(Work w, Vec3 from, LivingEntity hit, float damage, Set<Integer> done, int jumps) {
        Vec3 at = hit.getBoundingBox().getCenter();
        Aim.trail(w.level(), from, at, GLOW, 0.25);
        sound(w, at, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.4f);
        done.add(hit.getId());
        hurt(w, hit, damage);
        Dose.give(hit, MagicTuning.BOLT_DOSE * w.power() * 0.4f);
        if (jumps <= 0)
            return;
        Later.in(4, () -> near(w, at, MagicTuning.CHAIN_REACH).stream().filter(e -> !done.contains(e.getId()) && !own(w, e))
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(at)))
                .ifPresent(next -> chain(w, at, next, damage * MagicTuning.CHAIN_GROWTH, done, jumps - 1)));
    }

    /** One beat of the channelled Meltdown: a pool of heat where the caster looks, run through the thermal model. */
    public static void meltdown(Work w) {
        Vec3 at = end(w, MagicTuning.AIM_RANGE * 0.6);
        w.level().sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.1, at.z, 8, 1, 0.1, 1, 0);
        for (LivingEntity hit : near(w, at, MagicTuning.POOL_RADIUS * w.radius())) {
            hurt(w, hit, w.damage());
            Dose.give(hit, MagicTuning.POOL_DOSE * w.power());
        }
        MagicHeat.pool(w, at, MagicTuning.POOL_RADIUS * w.radius(), MagicTuning.MELT_FLAME, MagicTuning.MELT_WORK * w.power());
    }

    /** The fission blast at {@code at}: the explosion, then damage and dose falling off with distance. */
    public static void blast(Work w, Vec3 at) {
        double radius = MagicTuning.BOMB_RADIUS * w.radius();
        ExplosionDamageCalculator spares = new ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
                return !(entity instanceof LivingEntity body && own(w, body));
            }
        };
        w.level().explode(w.caster(), null, spares, at.x, at.y + 0.2, at.z, MagicTuning.BOMB_BLAST * (float) Math.sqrt(w.power()), false,
                w.griefing() ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        w.level().sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1, at.z, 1, 0, 0, 0, 0);
        for (LivingEntity hit : w.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius))) {
            float near = 1f - (float) Math.min(1, Math.sqrt(hit.distanceToSqr(at)) / radius);
            hit.invulnerableTime = 0;
            hurt(w, hit, w.damage() * near);
            Dose.give(hit, MagicTuning.BOMB_DOSE * w.power() * near);
        }
    }

    /** On the caster, or on the body given: washes dose out and holds it off, with a soak of absorption. */
    public static void decayWard(Work w, LivingEntity on) {
        Dose.purge(on, MagicTuning.WARD_PURGE * w.power());
        shelter(w, on);
    }

    /** The ward alone: spell doses held off, held dose cleared faster, a soak of absorption. */
    public static void shelter(Work w, LivingEntity on) {
        on.addEffect(new MobEffectInstance(FEffects.DECAY_WARD, Math.round(MagicTuning.WARD_TICKS * w.power())));
        on.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, MagicTuning.WARD_TICKS, Math.max(0, Math.round(w.power()) - 1)));
        w.level().sendParticles(CHERENKOV, on.getX(), on.getY(0.5), on.getZ(), 40, 0.4, 0.8, 0.4, 0);
        sound(w, on.position(), SoundEvents.BEACON_POWER_SELECT, 1.4f);
    }

    /** The target's health decays by half of what it has, to a cap, and every effect on it has half its time left. */
    public static void halfLife(Work w) {
        LivingEntity hit = Aim.living(w.caster(), MagicTuning.BOLT_RANGE * w.range());
        if (hit == null || own(w, hit))
            return;
        Aim.trail(w.level(), w.caster().getEyePosition(), hit.getBoundingBox().getCenter(), GLOW, 0.5);
        sound(w, hit.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 0.7f);
        hit.hurt(Hazards.source(w.level(), NEUTRON, w.caster()), Math.min(hit.getHealth() / 2f, w.damage() * MagicTuning.HALF_LIFE_CAP_PER_DAMAGE));
        for (MobEffectInstance effect : new ArrayList<>(hit.getActiveEffects())) {
            if (effect.isInfiniteDuration())
                continue;
            hit.removeEffect(effect.getEffect());
            hit.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration() / 2, effect.getAmplifier(), effect.isAmbient(), effect.isVisible()));
        }
    }

    /**
     * Moves up to {@link MagicTuning#TRANSFUSE_MAX} of the caster's own running dose into the body looked at, hurting it by the amount.
     * A caster who holds none does nothing; a creative one, who never holds any, gives a full measure.
     */
    public static void transfusion(Work w) {
        LivingEntity hit = Aim.living(w.caster(), MagicTuning.BOLT_RANGE * w.range());
        if (hit == null)
            return;
        float moved = Dose.take(w.caster(), MagicTuning.TRANSFUSE_MAX * w.power());
        if (moved <= 0f)
            return;
        Aim.trail(w.level(), hit.getBoundingBox().getCenter(), w.caster().getEyePosition(), GLOW, 0.3);
        sound(w, hit.position(), SoundEvents.BREWING_STAND_BREW, 0.6f);
        hurt(w, hit, moved / MagicTuning.TRANSFUSE_DOSE_PER_DAMAGE);
        Dose.give(hit, moved);
    }

    /** Lets {@code stored} dose go in a burst around the caster. */
    public static void vent(Work w, float stored) {
        Vec3 at = w.caster().getBoundingBox().getCenter();
        double radius = MagicTuning.VENT_RADIUS * w.radius();
        w.level().sendParticles(GLOW, at.x, at.y, at.z, 200, radius * 0.5, 0.8, radius * 0.5, 0);
        sound(w, at, SoundEvents.PUFFER_FISH_BLOW_UP, 0.5f);
        for (LivingEntity hit : near(w, at, radius)) {
            hurt(w, hit, stored / MagicTuning.VENT_DOSE_PER_DAMAGE);
            Dose.give(hit, stored);
        }
    }

    /** A blue dash along the look, as far as there is room, leaving a trail that doses what walks in it. */
    public static void cherenkovStep(Work w) {
        LivingEntity caster = w.caster();
        Vec3 from = caster.position();
        Vec3 way = caster.getLookAngle();
        Vec3 to = from;
        for (double d = 0.5; d <= MagicTuning.DASH_BLOCKS * Math.sqrt(w.power()); d += 0.5) {
            Vec3 next = from.add(way.scale(d));
            if (!w.level().noCollision(caster, caster.getBoundingBox().move(next.subtract(from))))
                break;
            to = next;
        }
        sound(w, from, SoundEvents.ENDERMAN_TELEPORT, 1.8f);
        Vec3 travelled = to.subtract(from);
        int marks = (int) Math.max(1, travelled.length() / 1.5);
        for (int i = 0; i <= marks; i++) {
            Vec3 mark = from.add(travelled.scale(i / (double) marks)).add(0, 0.2, 0);
            zone(w, mark, MagicTuning.TRAIL_RADIUS, MagicTuning.TRAIL_TICKS, CHERENKOV, 6, hit -> Dose.give(hit, MagicTuning.TRAIL_DOSE * w.power()));
        }
        caster.teleportTo(to.x, to.y, to.z);
        caster.fallDistance = 0;
    }

    static List<LivingEntity> near(Work w, Vec3 at, double radius) {
        return w.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                e -> e != w.caster() && e.isAlive() && !e.isSpectator() && e.getBoundingBox().distanceToSqr(at) <= radius * radius);
    }

    /** A lingering patch: every beat it shows itself and acts on every body in it, the caster's too. */
    private static void zone(Work w, Vec3 at, double radius, int ticks, @Nullable ParticleOptions particle, int motes, Consumer<LivingEntity> act) {
        ServerLevel level = w.level();
        if (ticks <= 0)
            return;
        if (particle != null)
            level.sendParticles(particle, at.x, at.y + 0.3, at.z, motes, radius * 0.5, 0.35, radius * 0.5, 0);
        Later.in(MagicTuning.ZONE_STEP, () -> {
            if (level.getServer().getLevel(level.dimension()) != level || !level.isLoaded(net.minecraft.core.BlockPos.containing(at)))
                return;
            for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                    e -> e.isAlive() && !e.isSpectator()))
                act.accept(body);
            zone(w, at, radius, ticks - MagicTuning.ZONE_STEP, particle, motes, act);
        });
    }
}

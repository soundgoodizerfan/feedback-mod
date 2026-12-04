// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import io.github.soundgoodizerfan.feedback.core.Later;
import io.github.soundgoodizerfan.feedback.core.hazard.Hazards;
import io.github.soundgoodizerfan.feedback.registry.FEffects;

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

/** What the nuclear spells do in the world, whichever magic mod casts them. */
public final class NuclearWorks {

    private NuclearWorks() {
    }

    /** Nuclear magic's damage: magic to a ward or a deflector. Its neutron half goes through armour. */
    public static final ResourceKey<DamageType> MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("feedback", "nuclear_magic"));
    public static final ResourceKey<DamageType> NEUTRON = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("feedback", "neutron"));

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

    private static void cue(Work w, Vec3 at, String name) {
        SpellLook.cue(w.level(), at, name, 1f, 1f);
    }

    private static void show(Work w, SpellLook look, Vec3 from, Vec3 to, double size) {
        look.show(w.level(), w.caster(), from, to, size);
    }

    public static Vec3 end(Work w, double range) {
        HitResult hit = Aim.any(w.caster(), range * w.range());
        return hit.getLocation();
    }

    public static void alphaDart(Work w) {
        LivingEntity hit = Aim.living(w.caster(), MagicTuning.DART_RANGE * w.range());
        show(w, SpellLook.DART, w.caster().getEyePosition(), end(w, MagicTuning.DART_RANGE), 0);
        cue(w, w.caster().position(), "alpha_dart");
        if (hit != null) {
            hurt(w, hit, w.damage());
            Dose.give(hit, MagicTuning.DART_DOSE * w.power());
        }
    }

    public static void betaSpray(Work w) {
        Vec3 eye = w.caster().getEyePosition(), look = w.caster().getLookAngle();
        show(w, SpellLook.SPRAY, eye, eye.add(look.scale(MagicTuning.CONE_RANGE)), MagicTuning.CONE_RANGE);
        cue(w, eye, "beta_spray");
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
        show(w, SpellLook.LANCE, w.caster().getEyePosition(), Aim.block(w.caster(), way, range, ClipContext.Fluid.NONE).getLocation(), 0);
        cue(w, w.caster().position(), "gamma_lance");
        for (LivingEntity hit : Aim.line(w.caster(), way, range, 0.2)) {
            hurt(w, hit, damage);
            Dose.give(hit, dose * w.power());
        }
    }

    /** The beam's glow alone. */
    static void beamTrail(Work w, Vec3 way) {
        show(w, SpellLook.BEAM, w.caster().getEyePosition(),
                Aim.block(w.caster(), way, MagicTuning.BEAM_RANGE * w.range(), ClipContext.Fluid.NONE).getLocation(), 0);
    }

    public static void neutronBolt(Work w) {
        LivingEntity hit = Aim.living(w.caster(), MagicTuning.BOLT_RANGE * w.range());
        show(w, SpellLook.NEUTRON, w.caster().getEyePosition(), end(w, MagicTuning.BOLT_RANGE), 0);
        cue(w, w.caster().position(), "neutron_bolt");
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
        w.level().sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        show(w, SpellLook.FLASH, at, at, MagicTuning.FLASH_RADIUS * w.radius());
        cue(w, at, "criticality_flash");
        for (LivingEntity hit : near(w, at, MagicTuning.FLASH_RADIUS * w.radius())) {
            hurt(w, hit, w.damage());
            hit.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40));
            Dose.give(hit, MagicTuning.FLASH_DOSE * w.power());
        }
        Dose.give(w.caster(), MagicTuning.FLASH_SELF_DOSE);
    }

    public static void falloutCloud(Work w) {
        Vec3 at = end(w, MagicTuning.AIM_RANGE);
        cue(w, at, "fallout_cloud");
        zone(w, at, MagicTuning.CLOUD_RADIUS * w.radius(), Math.round(MagicTuning.CLOUD_TICKS * w.duration()), SpellLook.CLOUD, hit -> {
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
        show(w, SpellLook.CHAIN, from, at, 0);
        cue(w, at, "chain_reaction");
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
        show(w, SpellLook.MELT, w.caster().getEyePosition(), at, MagicTuning.POOL_RADIUS * w.radius());
        cue(w, at, "meltdown");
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
        show(w, SpellLook.BLAST, at, at, radius);
        SpellLook.cue(w.level(), at, "fission_blast", 4f, 1f);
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
        show(w, SpellLook.WARD, on.position(), on.position(), 1);
        cue(w, on.position(), "decay_ward");
    }

    /** The target's health decays by half of what it has, to a cap, and every effect on it has half its time left. */
    public static void halfLife(Work w) {
        LivingEntity hit = Aim.living(w.caster(), MagicTuning.BOLT_RANGE * w.range());
        if (hit == null || own(w, hit))
            return;
        show(w, SpellLook.HALF_LIFE, w.caster().getEyePosition(), hit.getBoundingBox().getCenter(), 0);
        cue(w, hit.position(), "half_life");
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
        show(w, SpellLook.TRANSFUSE, w.caster().getEyePosition(), hit.getBoundingBox().getCenter(), 0);
        cue(w, hit.position(), "transfusion");
        hurt(w, hit, moved / MagicTuning.TRANSFUSE_DOSE_PER_DAMAGE);
        Dose.give(hit, moved);
    }

    /** Lets {@code stored} dose go in a burst around the caster. */
    public static void vent(Work w, float stored) {
        Vec3 at = w.caster().getBoundingBox().getCenter();
        double radius = MagicTuning.VENT_RADIUS * w.radius();
        show(w, SpellLook.VENT, at, at, radius);
        cue(w, at, "vent");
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
        cue(w, from, "cherenkov_step");
        Vec3 travelled = to.subtract(from);
        int marks = (int) Math.max(1, travelled.length() / 1.5);
        for (int i = 0; i <= marks; i++) {
            Vec3 mark = from.add(travelled.scale(i / (double) marks)).add(0, 0.2, 0);
            zone(w, mark, MagicTuning.TRAIL_RADIUS, MagicTuning.TRAIL_TICKS, SpellLook.TRAIL, hit -> Dose.give(hit, MagicTuning.TRAIL_DOSE * w.power()));
        }
        show(w, SpellLook.STEP, from, to, 0);
        caster.teleportTo(to.x, to.y, to.z);
        caster.fallDistance = 0;
    }

    static List<LivingEntity> near(Work w, Vec3 at, double radius) {
        return w.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                e -> e != w.caster() && e.isAlive() && !e.isSpectator() && e.getBoundingBox().distanceToSqr(at) <= radius * radius);
    }

    /** A lingering patch: every beat it shows itself and acts on every body in it, the caster's too. */
    private static void zone(Work w, Vec3 at, double radius, int ticks, SpellLook look, Consumer<LivingEntity> act) {
        ServerLevel level = w.level();
        if (ticks <= 0)
            return;
        show(w, look, at, at, radius);
        Later.in(MagicTuning.ZONE_STEP, () -> {
            if (level.getServer().getLevel(level.dimension()) != level || !level.isLoaded(net.minecraft.core.BlockPos.containing(at)))
                return;
            for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                    e -> e.isAlive() && !e.isSpectator()))
                act.accept(body);
            zone(w, at, radius, ticks - MagicTuning.ZONE_STEP, look, act);
        });
    }
}

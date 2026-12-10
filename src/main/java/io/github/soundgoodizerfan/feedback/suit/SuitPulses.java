// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * What the module abilities do in the world. A pulse is one act with a cost in Eu, a cooldown and a reach that grows with the
 * module's power (its core's material); the cloak and the jet are worked every tick by {@link SuitServer}. Every figure is in {@link SuitTuning}.
 */
final class SuitPulses {

    private SuitPulses() {
    }

    /** Whether {@code e} is something a pulse acts on: alive, not the wearer, not a pet the wearer owns. */
    private static boolean target(ServerPlayer p, LivingEntity e) {
        return e != p && e.isAlive() && !(e instanceof OwnableEntity o && o.getOwnerUUID() != null && o.getOwnerUUID().equals(p.getUUID()));
    }

    /** Ticks before {@code a} may fire again. */
    static int cooldown(SuitCast a) {
        return switch (a) {
            case RAM -> SuitTuning.SHOCK_COOLDOWN;
            case SCAN -> SuitTuning.SCAN_COOLDOWN;
            case HEAL -> SuitTuning.HEAL_COOLDOWN;
            case VENT -> SuitTuning.VENT_COOLDOWN;
            case BURST -> SuitTuning.BURST_COOLDOWN;
            case DASH, REEL -> 0;
            case BLADE -> SuitTuning.BLADE_COOLDOWN;
            case VOLLEY, RIPPLE -> SuitTuning.MOUNT_COOLDOWN;
            default -> SuitTuning.EMP_COOLDOWN;
        };
    }

    /** Eu {@code a} costs to fire. */
    static float cost(SuitCast a) {
        return switch (a) {
            case RAM -> SuitTuning.SHOCK_COST;
            case SCAN -> SuitTuning.SCAN_COST;
            case HEAL -> SuitTuning.HEAL_COST;
            case VENT -> SuitTuning.VENT_COST;
            case BURST -> SuitTuning.BURST_COST;
            case DASH, REEL -> 0f;
            case BLADE -> SuitTuning.BLADE_COST;
            case VOLLEY, RIPPLE -> 0f;
            default -> SuitTuning.EMP_COST;
        };
    }

    /** Fires {@code a} at the wearer's feet with the module's {@code power}. */
    static void fire(ServerPlayer p, SuitCast a, float power, float[] mods) {
        var level = p.serverLevel();
        switch (a) {
            case RAM -> {
                double r = SuitTuning.SHOCK_RADIUS * (0.6 + 0.4 * power);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), x -> target(p, x))) {
                    Vec3 away = e.position().subtract(p.position());
                    double d = Math.max(0.5, away.length());
                    if (d > r)
                        continue;
                    e.hurt(p.damageSources().playerAttack(p), SuitTuning.SHOCK_DAMAGE * power * (float) (1 - d / (r * 1.5)));
                    Vec3 push = away.normalize().scale(SuitTuning.SHOCK_PUSH * power);
                    e.push(push.x, 0.35, push.z);
                    e.hurtMarked = true;
                }
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, p.getX(), p.getY() + 0.2, p.getZ(), 1, 0, 0, 0, 0);
                level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
            }
            case SCAN -> SuitScan.fire(p, power, mods);
            case BURST -> {
                float density = Math.min(1f, io.github.soundgoodizerfan.feedback.vehicle.AirDensityTable.at(level, p.getY()) / SuitTuning.REF_AIR_DENSITY);
                Vec3 look = p.getLookAngle();
                p.setDeltaMovement(p.getDeltaMovement().add(look.x * SuitTuning.BURST_PUSH * power * density, SuitTuning.BURST_LIFT * density,
                        look.z * SuitTuning.BURST_PUSH * power * density));
                p.hurtMarked = true;
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, p.getX(), p.getY() + 0.5, p.getZ(), 15, 0.2, 0.2, 0.2, 0.05);
                level.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 1f);
            }
            default -> {
                // a charged Leyden jar carried (a jar baton) is a bigger capacitor than the coil's own: the pulse dumps all of it
                float jar = 0f;
                for (net.minecraft.world.item.ItemStack s : p.getInventory().items) {
                    float eu = io.github.soundgoodizerfan.feedback.item.JarBatonItem.charge(s);
                    if (eu > 0f) {
                        jar = Math.min(SuitTuning.EMP_JAR_MAX_BOOST, eu / SuitTuning.EMP_JAR_REFERENCE_EU);
                        io.github.soundgoodizerfan.feedback.item.JarBatonItem.discharge(s);
                        break;
                    }
                }
                power *= 1f + jar;
                double r = SuitTuning.EMP_RADIUS * (0.6 + 0.4 * power);
                int ticks = Math.round(SuitTuning.EMP_TICKS * power);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), x -> target(p, x))) {
                    if (p.distanceToSqr(e) > r * r)
                        continue;
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2, true, true));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1, true, true));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks / 2, 0, true, true));
                    if (e instanceof Mob m)
                        m.setTarget(null);
                }
                level.playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.5f, 2f);
            }
        }
    }

    /** Heals the wearer from the pack's potion: the dispenser draws {@code mb} through {@code Vials} and lands it on the wearer, as every other cast that carries potion does. Returns whether any was dosed. */
    static boolean heal(ServerPlayer p, int mb) {
        var drawn = io.github.soundgoodizerfan.feedback.combat.cast.Vials.draw(p, mb);
        if (drawn.isEmpty())
            return false;
        io.github.soundgoodizerfan.feedback.combat.cast.Vials.dose(p, p, drawn);
        return true;
    }

    /**
     * Held jet: lifts the wearer, thinned by the air, up to a climb rate, and where a chest pack burns ({@code steer} its share of thrust) pushes
     * along the movement keys ({@code keys}: {@link io.github.soundgoodizerfan.feedback.net.SuitPayload#FLY} bits past the first) up to a sprint.
     * Returns the share of full thrust it gave (0 in no air or with nothing burning).
     */
    static float jet(ServerPlayer p, float power, float steer, int keys, float density) {
        if (density <= 0.05f || power <= 0f)
            return 0f;
        Vec3 v = p.getDeltaMovement();
        double top = SuitTuning.JET_TOP * power;
        double ny = Math.min(Math.max(v.y, -0.2) + SuitTuning.JET_ACCEL * power * density, Math.max(top, v.y));
        double nx = v.x, nz = v.z;
        int fwd = ((keys & 1) != 0 ? 1 : 0) - ((keys & 2) != 0 ? 1 : 0), side = ((keys & 4) != 0 ? 1 : 0) - ((keys & 8) != 0 ? 1 : 0);
        if (steer > 0f && (fwd != 0 || side != 0)) {
            float yaw = p.getYRot() * net.minecraft.util.Mth.DEG_TO_RAD;
            double sin = net.minecraft.util.Mth.sin(yaw), cos = net.minecraft.util.Mth.cos(yaw);
            // vanilla's own move frame: forward is -sin, +cos of the yaw; left is +cos, +sin
            double dx = -sin * fwd + cos * side, dz = cos * fwd + sin * side, dl = Math.hypot(dx, dz);
            double accel = SuitTuning.JET_ACCEL * SuitTuning.PACK_STEER * steer * density;
            double speed = Math.hypot(v.x, v.z), cap = Math.max(SuitTuning.PACK_TOP * density, speed);
            nx += dx / dl * accel;
            nz += dz / dl * accel;
            double ns = Math.hypot(nx, nz);
            if (ns > cap) {
                nx *= cap / ns;
                nz *= cap / ns;
            }
        }
        p.setDeltaMovement(nx, ny, nz);
        p.fallDistance = 0f;
        p.hurtMarked = true;
        return density;
    }

    /** Flame and smoke from the burning bells: one behind each heel for the boots, two low on the back for the chest pack (the worn looks' spots). */
    static void bellFlames(ServerPlayer p, boolean boots, boolean pack) {
        var level = p.serverLevel();
        float yaw = p.yBodyRot * net.minecraft.util.Mth.DEG_TO_RAD;
        double sin = net.minecraft.util.Mth.sin(yaw), cos = net.minecraft.util.Mth.cos(yaw);
        // back is +sin, -cos of the body's yaw; right is -cos, -sin
        if (boots)
            for (int side = -1; side <= 1; side += 2)
                bell(level, p.getX() + sin * 0.2 - cos * 0.12 * side, p.getY() + 0.05, p.getZ() - cos * 0.2 - sin * 0.12 * side);
        if (pack)
            for (int side = -1; side <= 1; side += 2)
                bell(level, p.getX() + sin * 0.3 - cos * 0.12 * side, p.getY() + 0.75, p.getZ() - cos * 0.3 - sin * 0.12 * side);
    }

    private static void bell(net.minecraft.server.level.ServerLevel level, double x, double y, double z) {
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, x, y, z, 1, 0.02, 0, 0.02, 0.01);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, x, y - 0.1, z, 1, 0.03, 0.02, 0.03, 0.01);
    }
}

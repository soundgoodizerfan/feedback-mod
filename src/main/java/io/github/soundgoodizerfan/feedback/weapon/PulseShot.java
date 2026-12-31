// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;


import io.github.soundgoodizerfan.feedback.net.EnergyBeamPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.Tags;

import io.github.soundgoodizerfan.feedback.core.hazard.Hazards;
import io.github.soundgoodizerfan.feedback.core.hazard.Protection;
import io.github.soundgoodizerfan.feedback.modular.bake.ElectricGunSpec;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

/**
 * A pulse gun's shot on the server: instant, no projectile. A beam is traced from the muzzle to the gun's cutoff range in one go, through
 * glass (not tinted glass), hurting up to the gun's pierce count of mobs on the line (every one for a capacitor bank). It meets armour as
 * a bullet does, but metal armour takes the shock bonus in place of resisting; a wet target or a metal-armoured one takes extra and is
 * staggered by the energy. An arc fork carries the shock on to the nearest conductive body, then any. A coin of the shooter's in the air
 * redirects the beam, and a redirect costs it nothing.
 */
public final class PulseShot {

    /**
     * What one trigger pull sends.
     *
     * @param work   work that leave the barrel (one pulse; a splitter shares it among its beams).
     * @param cutoff   blocks the pulse holds its damage out to.
     * @param pierce   mobs beyond the first (a large number for every mob in line).
     * @param colour   the beam's colour, an RGB the blueprint chose.
     * @param beams    beams of a splitter (0 for one plain beam).
     * @param widen    what a pump charge multiplies the splitter cone by (1 for none; a plain beam's spread arrives already widened).
     * @param fork     whether an arc fork carries the shock on.
     * @param cylinder whether a coin redirect adds to the pulse.
     * @param band     the cell's band: what the wielder's insulation is tested against.
     * @param spreadDeg the cone one beam leaves in.
     * @param style    an {@link EnergyStyle}: how the beam is drawn.
     * @param bounces  bounces a coherence lens's pulse survives (0 for none).
     * @param coherent whether a coherence lens is fitted: a pulse that crosses a projectile in flight sets it off.
     * @param malefic  whether a malefic lens is fitted: the pulse stops at the first body or block and blows there.
     */
    public record Plan(float work, float cutoff, int pierce, int colour, int beams, boolean fork, boolean cylinder, io.github.soundgoodizerfan.feedback.core.unit.VoltageBand band, float spreadDeg, float widen, byte style,
                       int bounces, boolean coherent, boolean malefic) {
    }

    private PulseShot() {
    }

    /** Sends the pulse(s) of {@code plan} from {@code shooter}'s eye along {@code yaw}/{@code pitch}. */
    public static void fire(ServerLevel level, LivingEntity shooter, ItemStack gun, Plan plan, float yaw, float pitch) {
        int beams = Math.max(1, plan.beams());
        float each = beams > 1 ? plan.work() * ModularTuning.EGUN_SPLIT_TOTAL / beams : plan.work();
        float cone = beams > 1 ? ModularTuning.EGUN_SPLIT_DEG_PER_BEAM * beams * plan.widen() : plan.spreadDeg();
        Vec3 origin = GunShots.origin(shooter);
        Set<Integer> seen = new HashSet<>();
        io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.by(shooter, gun, () -> {
        for (int k = 0; k < beams; k++) {
            float r = cone * Mth.sqrt(level.random.nextFloat());
            float theta = level.random.nextFloat() * Mth.TWO_PI;
            float aimPitch = Mth.clamp(pitch + r * Mth.sin(theta), -90f, 90f);
            float aimYaw = yaw + r * Mth.cos(theta);
            // Beams of one splitter shot hurt a body once between them at the nearest beam's strength; a plain beam has its own set.
            trace(level, shooter, gun, plan, origin.add(Vec3.directionFromRotation(aimPitch, aimYaw).scale(0.4)),
                    Vec3.directionFromRotation(aimPitch, aimYaw), each, beams > 1 ? new HashSet<>() : seen);
        }
        if (plan.fork() && shooter.isInWaterOrRain())
            wetArc(level, shooter, gun, plan);
        });
    }

    // --- the beam ----------------------------------------------------------------------------

    private record Hit(Entity entity, Vec3 at, double dist) {
    }

    private static void trace(ServerLevel level, LivingEntity shooter, ItemStack gun, Plan plan, Vec3 from, Vec3 dir, float work,
                              Set<Integer> seen) {
        trace(level, shooter, gun, plan, from, dir, work, seen, 0, plan.malefic() ? 1 : plan.pierce() == Integer.MAX_VALUE ? Integer.MAX_VALUE : plan.pierce() + 1, plan.bounces());
    }

    /** The beam from {@code from}, having already gone {@code travelled} blocks with {@code left} bodies it may still go through. */
    private static void trace(ServerLevel level, LivingEntity shooter, ItemStack gun, Plan plan, Vec3 from, Vec3 dir, float work,
                              Set<Integer> seen, double travelled, int left, int bounces) {
        Vec3 pos = from;
        for (int guard = 0; guard < 24 && travelled < plan.cutoff() && left > 0; guard++) {
            Vec3 end = pos.add(dir.scale(plan.cutoff() - travelled));
            // A coin the shooter flipped: the beam turns on it, whole.
            CoinShot.Result coin = CoinShot.resolve(level, shooter, pos, end, 0.001f, GunTuning.GUN_DEFAULT_PROJECTILE_HARDNESS);
            if (coin != null) {
                line(level, plan, pos, coin.point());
                travelled += pos.distanceTo(coin.point());
                pos = coin.point();
                if (coin.direction() != null) {
                    dir = coin.direction();
                    if (plan.cylinder())
                        work *= ModularTuning.EGUN_COIN_CYLINDER;
                }
                // The beam holds in the coin, ringing, then goes on from it.
                CoinShot.ring(level, pos);
                final Vec3 resume = pos, resumeDir = dir;
                final float resumeWork = work;
                final double went = travelled;
                final int bodies = left, bouncesLeft = bounces;
                io.github.soundgoodizerfan.feedback.core.Later.in(GunFuTuning.COIN_HOLD_TICKS, () -> {
                    if (!shooter.isRemoved())
                        io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.by(shooter, gun, () ->
                                trace(level, shooter, gun, plan, resume, resumeDir, resumeWork, seen, went, bodies, bouncesLeft));
                });
                return;
            }
            BlockHitResult block = level.clip(new ClipContext(pos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
            List<Hit> hits = new ArrayList<>();
            for (Entity e : level.getEntities(shooter, new AABB(pos, stop).inflate(1.0),
                    e -> e.isPickable() && !e.isSpectator() && e.isAlive() && !seen.contains(e.getId()))) {
                Optional<Vec3> at = e.getBoundingBox().inflate(e.getPickRadius() + 0.05).clip(pos, stop);
                if (at.isPresent())
                    hits.add(new Hit(e, at.get(), at.get().distanceTo(pos)));
            }
            hits.sort(Comparator.comparingDouble(Hit::dist));
            boolean ended = false;
            // A coherence beam sets off a projectile it crosses, where it is.
            if (plan.coherent())
                detonate(level, shooter, pos, stop);
            for (Hit h : hits) {
                seen.add(h.entity().getId());
                if (plan.malefic()) {
                    // The whole pulse into a spot: the first body it meets flash-boils and blows.
                    line(level, plan, pos, h.at());
                    blast(level, shooter, plan.band(), h.at(), work);
                    return;
                }
                strike(level, shooter, gun, plan, h.entity(), h.at(), work);
                if (--left <= 0) {
                    stop = h.at();
                    ended = true;
                    break;
                }
            }
            line(level, plan, pos, stop);
            travelled += pos.distanceTo(stop);
            if (ended)
                return;
            if (block.getType() == HitResult.Type.MISS)
                return;
            BlockState state = level.getBlockState(block.getBlockPos());
            if (plan.malefic() || !passes(state)) {
                GunImpacts.energyBlock(level, block.getBlockPos(), block.getDirection(), stop, 0.5f, plan.colour(), plan.style());
                io.github.soundgoodizerfan.feedback.weapon.spell.SpellGuns.land(io.github.soundgoodizerfan.feedback.weapon.spell.SpellGuns.carried(),
                        new io.github.soundgoodizerfan.feedback.weapon.spell.SpellImpact(level, stop, null, block.getBlockPos(), block.getDirection(), dir));
                if (plan.malefic()) {
                    blast(level, shooter, plan.band(), stop, work);
                    return;
                }
                // A coherence lens keeps the pulse coherent enough to bounce: what it keeps is the struck surface's reflectivity.
                float kept = bounces > 0 ? work * BlockReflectivity.of(level, block.getBlockPos(), state) : 0f;
                if (!ElectricGunSpec.keeps(kept, plan.work()))
                    return;
                Vec3 normal = Vec3.atLowerCornerOf(block.getDirection().getNormal());
                dir = dir.subtract(normal.scale(2 * dir.dot(normal))).normalize();
                work = kept;
                bounces--;
                pos = stop.add(normal.scale(0.02));
                continue;
            }
            pos = stop.add(dir.scale(0.02));
        }
    }

    /** A projectile in flight on the segment goes off where it is: a coherence lens's beam crossing an arrow, a fireball or a skull. */
    private static void detonate(ServerLevel level, LivingEntity shooter, Vec3 a, Vec3 b) {
        for (net.minecraft.world.entity.projectile.Projectile p : level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class,
                new AABB(a, b).inflate(1.0), p -> p.isAlive() && p.getOwner() != shooter)) {
            Optional<Vec3> at = p.getBoundingBox().inflate(0.3).clip(a, b);
            if (at.isEmpty())
                continue;
            p.discard();
            level.explode(shooter, at.get().x, at.get().y, at.get().z, ModularTuning.EGUN_COHERENCE_BLAST, false, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
        }
    }

    /**
     * The malefic lens's blast at {@code at}: radius and hit from the pulse's energy, a wet or metal-armoured body taking the shock bonus as from
     * any pulse, blocks broken by the world's rules. The wielder inside the radius takes it too, capped as the pump charge's blast is.
     */
    static void blast(ServerLevel level, LivingEntity shooter, io.github.soundgoodizerfan.feedback.core.unit.VoltageBand band, Vec3 at, float work) {
        float r = Mth.clamp(ModularTuning.EGUN_MALEFIC_RADIUS_PER_SQRT_WORK * Mth.sqrt(work), ModularTuning.EGUN_MALEFIC_RADIUS_MIN, ModularTuning.EGUN_MALEFIC_RADIUS_MAX);
        float damage = work * ModularTuning.EGUN_DAMAGE_PER_WORK * ModularTuning.EGUN_MALEFIC_DAMAGE_MULT;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r),
                e -> e.isAlive() && !e.isSpectator() && e.getBoundingBox().getCenter().distanceTo(at) <= r)) {
            float share = 1f - 0.75f * (float) (e.getBoundingBox().getCenter().distanceTo(at) / r);
            if (e == shooter)
                e.hurt(level.damageSources().explosion(shooter, shooter), Math.min(damage * share, shooter.getMaxHealth() * ModularTuning.EGUN_MALEFIC_SELF_CAP));
            else
                hurt(level, shooter, e, damage * share, work, band);
        }
        // The blast breaks blocks by the game's rules and hurts nobody a second time.
        level.explode(shooter, null, new net.minecraft.world.level.ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(net.minecraft.world.level.Explosion explosion, Entity entity) {
                return false;
            }
        }, at.x, at.y, at.z, r * ModularTuning.EGUN_MALEFIC_POWER_PER_RADIUS, false, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
    }

    /** Glass and glass panes let a pulse through; tinted glass does not. */
    private static boolean passes(BlockState state) {
        return (state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES)) && !state.is(Tags.Blocks.GLASS_BLOCKS_TINTED);
    }

    // --- a hit -------------------------------------------------------------------------------

    private static void strike(ServerLevel level, LivingEntity shooter, ItemStack gun, Plan plan, Entity target, Vec3 at, float work) {
        float damage = work * ModularTuning.EGUN_DAMAGE_PER_WORK;
        hurt(level, shooter, target, damage, work, plan.band());
        // The spell a spell core put on the pulse goes off where the first beam strikes; a split pulse shares one (Carried is spent once).
        io.github.soundgoodizerfan.feedback.weapon.spell.SpellGuns.land(io.github.soundgoodizerfan.feedback.weapon.spell.SpellGuns.carried(),
                new io.github.soundgoodizerfan.feedback.weapon.spell.SpellImpact(level, at, target, null, null, shooter.getLookAngle()));
        GunImpacts.energyBody(level, at, target.getBoundingBox().getCenter().subtract(at).add(0, 0.01, 0), 0.7f, plan.colour(), plan.style());
        if (shooter instanceof Player player) {
            ModularTraits.gunRoundLanded(level, player, gun, at, target, damage / GunTuning.GUN_DAMAGE_PER_WORK);
            GunFu.bulletHit(level, shooter, target, ElectricGunSpec.impulse(work));
        }
        if (plan.fork() && target instanceof LivingEntity struck)
            arc(level, shooter, plan.colour(), plan.band(), struck, work);
    }

    /** One body's hit: a wet or metal-armoured target takes the shock bonus (and the armour no longer resists), then the stagger. */
    static void hurt(ServerLevel level, LivingEntity shooter, Entity target, float damage, float work, io.github.soundgoodizerfan.feedback.core.unit.VoltageBand band) {
        boolean metal = target instanceof LivingEntity l && conductive(l);
        boolean wet = target.isInWaterOrRain();
        float dealt = damage * (wet || metal ? 1f + ModularTuning.EGUN_SHOCK_BONUS : 1f);
        target.invulnerableTime = 0;
        float through = metal || !(target instanceof LivingEntity l) ? 1f : GunShots.pierce(GunTuning.GUN_DEFAULT_PROJECTILE_HARDNESS, GunShots.armourHardness(l));
        float dealtThrough = dealt * through, dealtRest = dealt - dealtThrough;
        GunShots.asBullet(() -> {
            if (dealtThrough > 0f)
                target.hurt(Hazards.source(level, GunShots.BULLET_PIERCE, shooter), dealtThrough);
            if (dealtRest > 0f) {
                target.invulnerableTime = 0;
                target.hurt(GunShots.attack(level, shooter), dealtRest);
            }
        });
        if (target instanceof LivingEntity living && living.isAlive())
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4 + Math.round(work * ModularTuning.EGUN_STAGGER_TICKS_PER_WORK), 3,
                    false, false, false));
    }

    /** The arc fork: the shock goes on from the body struck to the nearest conductive one within reach, else the nearest of any. */
    static void arc(ServerLevel level, LivingEntity shooter, int colour, io.github.soundgoodizerfan.feedback.core.unit.VoltageBand band, LivingEntity from, float work) {
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(ModularTuning.EGUN_FORK_RANGE),
                e -> e != from && e != shooter && e.isAlive() && !e.isSpectator() && !Allies.of(shooter, e));
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
        LivingEntity to = near.stream().filter(e -> conductive(e) || e.isInWaterOrRain()).findFirst().orElse(near.isEmpty() ? null : near.get(0));
        if (to == null)
            return;
        Vec3 a = from.getBoundingBox().getCenter(), b = to.getBoundingBox().getCenter();
        EnergyBeamPayload.send(level, EnergyStyle.ARC, colour, a, b, 0.8f);
        float damage = work * ModularTuning.EGUN_DAMAGE_PER_WORK * ModularTuning.EGUN_FORK_SHARE;
        hurt(level, shooter, to, damage, work * ModularTuning.EGUN_FORK_SHARE, band);
        GunImpacts.energyBody(level, b, new Vec3(0, 1, 0), 0.5f, colour, EnergyStyle.ARC);
    }

    /** An arc fork fired in water or rain: everything wet within reach takes the shock, the wielder too unless insulated. */
    private static void wetArc(ServerLevel level, LivingEntity shooter, ItemStack gun, Plan plan) {
        float work = plan.work() * ModularTuning.EGUN_WET_FORK_SHARE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, shooter.getBoundingBox().inflate(ModularTuning.EGUN_WET_FORK_RANGE),
                e -> e.isAlive() && !e.isSpectator() && e.isInWaterOrRain())) {
            if (e == shooter && insulated(shooter, plan.band()))
                continue;
            GunImpacts.energyBody(level, e.getBoundingBox().getCenter(), new Vec3(0, 1, 0), 0.5f, plan.colour(), EnergyStyle.ARC);
            if (e != shooter)
                EnergyBeamPayload.send(level, EnergyStyle.ARC, plan.colour(), shooter.getBoundingBox().getCenter(), e.getBoundingBox().getCenter(), 0.8f);
            hurt(level, shooter, e, work * ModularTuning.EGUN_DAMAGE_PER_WORK, work, plan.band());
        }
    }

    /** Whether {@code who} is insulated from a cell of {@code band}: the existing rule, gloves rated to the band held or worn. */
    public static boolean insulated(LivingEntity who, io.github.soundgoodizerfan.feedback.core.unit.VoltageBand band) {
        return who instanceof Player player && Protection.shockProof(player, band);
    }

    /** Whether a body is armoured in metal: a worn piece whose material (or, for a modular piece, any part's) conducts. */
    public static boolean conductive(LivingEntity body) {
        var materials = MaterialTable.get().materials();
        for (ItemStack piece : body.getArmorSlots()) {
            if (piece.isEmpty())
                continue;
            GearBuild design = ModularStacks.build(piece);
            if (design != null) {
                for (GearBuild.Fill p : design.fills()) {
                    Material m = materials.get(io.github.soundgoodizerfan.feedback.modular.schema.GearBake.main(p, io.github.soundgoodizerfan.feedback.modular.schema.GearData.known()));
                    if (m != null && m.get(MaterialFacets.AMPACITY).isPresent() && m.kind().orElse(null) == Material.Kind.METAL)
                        return true;
                }
                continue;
            }
            Optional<Material.Located> found = Material.find(materials, piece);
            if (found.isPresent() && found.get().material().get(MaterialFacets.AMPACITY).isPresent() && found.get().material().kind().orElse(null) == Material.Kind.METAL)
                return true;
        }
        return false;
    }

    // --- the look ----------------------------------------------------------------------------

    /** The beam, drawn by the clients in the gun's style; a splitter's beams are thin. */
    private static void line(ServerLevel level, Plan plan, Vec3 a, Vec3 b) {
        if (a.distanceToSqr(b) < 1e-6)
            return;
        EnergyBeamPayload.send(level, plan.style(), plan.colour(), a, b, plan.beams() > 1 ? 0.5f : 1f);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What a caster looks at, for the spells that act there. */
public final class Aim {

    private Aim() {
    }

    public static BlockHitResult block(LivingEntity caster, double range, ClipContext.Fluid fluids) {
        return block(caster, caster.getLookAngle(), range, fluids);
    }

    public static BlockHitResult block(LivingEntity caster, Vec3 way, double range, ClipContext.Fluid fluids) {
        Vec3 from = caster.getEyePosition();
        return caster.level().clip(new ClipContext(from, from.add(way.scale(range)), ClipContext.Block.OUTLINE, fluids, caster));
    }

    /** The first body or block along the look, a miss at {@code range} otherwise. */
    public static HitResult any(LivingEntity caster, double range) {
        BlockHitResult block = block(caster, range, ClipContext.Fluid.NONE);
        Vec3 from = caster.getEyePosition();
        Vec3 end = block.getType() == HitResult.Type.MISS ? from.add(caster.getLookAngle().scale(range)) : block.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(caster.level(), caster, from, end, new AABB(from, end).inflate(1),
                e -> e instanceof LivingEntity && e.isPickable() && !e.isSpectator() && e != caster);
        return entity != null ? entity : block;
    }

    @Nullable
    public static LivingEntity living(LivingEntity caster, double range) {
        return any(caster, range) instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity l ? l : null;
    }

    /** Every body from the caster's eye along {@code way} as far as the first block, nearest first. */
    public static List<LivingEntity> line(LivingEntity caster, Vec3 way, double range, double width) {
        Vec3 from = caster.getEyePosition();
        BlockHitResult block = block(caster, way, range, ClipContext.Fluid.NONE);
        Vec3 end = block.getType() == HitResult.Type.MISS ? from.add(way.scale(range)) : block.getLocation();
        List<LivingEntity> hit = new ArrayList<>(caster.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(width + 1),
                e -> e != caster && e.isAlive() && !e.isSpectator() && e.getBoundingBox().inflate(width).clip(from, end).isPresent()));
        hit.sort(Comparator.comparingDouble((Entity e) -> e.distanceToSqr(from)));
        return hit;
    }

    public static void trail(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle, double step) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        Vec3 each = way.normalize();
        for (double d = 0.5; d < length; d += step) {
            Vec3 p = from.add(each.scale(d));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }
}

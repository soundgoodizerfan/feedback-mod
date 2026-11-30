// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.kick;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

/**
 * What a kick shows: a ring of dust thrown out where something is struck, and dust left behind a body in flight, both
 * as large and as fast as the work behind them. Vanilla particles sent from the server; nothing here changes a figure.
 *
 * <p>A dust ring at contact and a trail behind a launched body follow One Kick (LostPatrol, MIT, its mach ring and
 * trail particles); no code or art is copied. Rejected: its own particle types and sprites, the shock cone through the
 * air, the debris entities.
 */
final class KickFx {

    private KickFx() {
    }

    /**
     * A ring thrown out from {@code at} across the line {@code along} of the blow, of {@code work}; with the chips of
     * {@code struck} in it when a block was struck.
     */
    static void ring(ServerLevel level, Vec3 at, Vec3 along, float work, @Nullable BlockState struck) {
        int count = Mth.clamp(Math.round(work / KickTuning.RING_WORK_PER_PARTICLE), KickTuning.RING_MIN, KickTuning.RING_MAX);
        double speed = Math.min(KickTuning.RING_SPEED_MAX, KickTuning.RING_SPEED + work * KickTuning.RING_SPEED_PER_WORK);
        Vec3 n = along.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : along.normalize();
        Vec3 u = Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : n.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 v = n.cross(u);
        // Pulled back off the surface so the ring is not born inside it.
        Vec3 from = at.subtract(n.scale(0.15));
        ParticleOptions chips = struck == null || struck.isAir() ? null : new BlockParticleOption(ParticleTypes.BLOCK, struck);
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            Vec3 d = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            // A count of zero reads the three offsets as the direction the one particle flies.
            level.sendParticles(ParticleTypes.POOF, from.x, from.y, from.z, 0, d.x, d.y, d.z, speed);
            if (chips != null && i % 2 == 0)
                level.sendParticles(chips, from.x + d.x * 0.25, from.y + d.y * 0.25, from.z + d.z * 0.25, 2, 0.05, 0.05, 0.05, 0.05);
        }
    }

    /** One tick of the dust behind a body flying with {@code work} left in it. */
    static void trail(ServerLevel level, LivingEntity body, float work) {
        int count = Math.min(KickTuning.TRAIL_MAX, (int) (work / KickTuning.TRAIL_WORK_PER_PARTICLE));
        if (count <= 0)
            return;
        double half = body.getBbWidth() * 0.35;
        level.sendParticles(ParticleTypes.POOF, body.getX(), body.getY() + body.getBbHeight() * 0.35, body.getZ(),
                count, half, body.getBbHeight() * 0.2, half, 0.01);
        // Skidding along the ground, it raises what it slides over.
        BlockState under = body.getBlockStateOn();
        if (body.onGround() && !under.isAir())
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), body.getX(), body.getY() + 0.1, body.getZ(),
                    count * 2, half, 0.05, half, 0.05);
    }
}

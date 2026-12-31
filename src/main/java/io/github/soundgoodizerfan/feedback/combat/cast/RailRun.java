// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashSet;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.machine.electromagnet.ElectromagnetBlockEntity;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.CoilDrive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Rail Run: the coil in the boots turned against a magnetic block, which throws the fighter off it. The same block throws nobody twice until they have landed. */
final class RailRun {

    /** The blocks that have thrown a fighter since they last stood, and when the latest did. */
    private static final class Run {
        final Set<BlockPos> used = new HashSet<>();
        long at;
    }

    private static final Transient<Run> RUNS = Transient.create();
    /** Ticks a thrown fighter may still seem to stand. */
    private static final int LEAVING = 4;

    private RailRun() {
    }

    static boolean act(ServerPlayer p) {
        CoilDrive c = Coils.drive(p, SkillKey.RAIL_RUN, true);
        if (c == null)
            return false;
        if (Unmoved.on(p))
            return Casts.refuse(p, "coil_block");
        BlockHitResult hit = metal(p, CoilTuning.RAIL_NEAR * c.reach());
        if (hit == null)
            return Casts.refuse(p, "coil_block");
        Run run = RUNS.get(p.getUUID());
        if (run == null)
            RUNS.put(p.getUUID(), run = new Run());
        if (!run.used.add(hit.getBlockPos().immutable()))
            return Casts.refuse(p, "coil_same");
        run.at = p.level().getGameTime();
        c.run(p, CoilTuning.RAIL_EU);
        Vec3 off = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        double k = Math.min(1.3, Math.sqrt(c.pull()));
        Vec3 v = off.y > 0.5 ? flat(p.getLookAngle()).scale(CoilTuning.RAIL_PUSH * 0.6).add(0, CoilTuning.RAIL_FLOOR_UP, 0)
                : off.y < -0.5 ? flat(p.getLookAngle()).scale(CoilTuning.RAIL_PUSH * 0.6).add(0, -CoilTuning.RAIL_UP, 0)
                : off.scale(CoilTuning.RAIL_PUSH).add(0, CoilTuning.RAIL_UP, 0);
        p.setDeltaMovement(v.scale(k));
        p.hurtMarked = true;
        p.resetFallDistance();
        CastFx.pulse(p.serverLevel(), hit.getLocation(), off, CastFx.ICE, 1.4f, 7);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.2, 0), CastFx.ICE, 0.16f, 14);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SURGE.get(), 1f, 1.6f);
        Feedback.LOGGER.info("[rail] {} off {} at {} blocks a tick", p.getScoreboardName(), hit.getBlockPos().toShortString(), v.scale(k));
        return true;
    }

    /** {@code p} stands: every block may throw them again. */
    static void landed(ServerPlayer p) {
        Run run = RUNS.get(p.getUUID());
        if (run != null && p.level().getGameTime() - run.at > LEAVING)
            RUNS.remove(p.getUUID());
    }

    private static Vec3 flat(Vec3 look) {
        Vec3 f = look.multiply(1, 0, 1);
        return f.lengthSqr() < 1e-6 ? Vec3.ZERO : f.normalize();
    }

    /** The face of a magnetic block the boots can push off: the one looked at, else one underfoot, else one beside. */
    @Nullable
    private static BlockHitResult metal(ServerPlayer p, double near) {
        Vec3 body = p.position().add(0, 0.5, 0);
        BlockHitResult found = face(p, p.getEyePosition(), p.getLookAngle(), near);
        if (found == null)
            found = face(p, body, new Vec3(0, -1, 0), near);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (found != null)
                break;
            found = face(p, body, Vec3.atLowerCornerOf(d.getNormal()), 1.2);
        }
        return found;
    }

    @Nullable
    private static BlockHitResult face(ServerPlayer p, Vec3 from, Vec3 way, double near) {
        BlockHitResult hit = p.level().clip(new ClipContext(from, from.add(way.scale(near)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        return hit.getType() != HitResult.Type.MISS && ElectromagnetBlockEntity.isMagnetic(p.level().getBlockState(hit.getBlockPos()).getBlock().asItem()) ? hit : null;
    }
}

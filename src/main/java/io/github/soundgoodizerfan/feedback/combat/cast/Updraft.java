// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.MagmaBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Updraft, held: the cloak opened over heat, which carries it up; the further below the heat, the less it lifts. */
final class Updraft {

    static final Casts.Hold HOLD = new Casts.Hold(0f, Updraft::tick, Updraft::end);

    private static final Transient<ServerLevel> HELD = Transient.create();

    private Updraft() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p) || p.isInWater())
            return Casts.refuse(p, "move_barred");
        if (heat(p) < 0)
            return Casts.refuse(p, "updraft_heat");
        HELD.put(p.getUUID(), p.serverLevel());
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_VEIL.get(), 0.8f, 0.8f);
        Feedback.LOGGER.info("[updraft] {} opens {} over the heat", p.getScoreboardName(), heat(p));
        return true;
    }

    /** How many blocks under {@code p} the nearest heat is, or -1 with none in reach. Solid ground cuts it off. */
    private static int heat(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        int best = -1;
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++)
                for (int d = 0; d <= MoveTuning.UPDRAFT_DEPTH && (best < 0 || d < best); d++) {
                    BlockPos at = BlockPos.containing(p.getX() + x, p.getY() + 0.1 - d, p.getZ() + z);
                    BlockState s = lv.getBlockState(at);
                    if (hot(s)) {
                        best = d;
                        break;
                    }
                    if (s.isSolidRender(lv, at))
                        break;
                }
        AABB below = new AABB(p.getX() - 1.5, p.getY() - MoveTuning.UPDRAFT_DEPTH, p.getZ() - 1.5, p.getX() + 1.5, p.getY(), p.getZ() + 1.5);
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, below, e -> e != p && e.isAlive() && e.isOnFire())) {
            int d = Math.max(0, Mth.floor(p.getY() - e.getY()));
            if (best < 0 || d < best)
                best = d;
        }
        return best;
    }

    private static boolean hot(BlockState s) {
        return s.getFluidState().is(FluidTags.LAVA) || s.is(BlockTags.FIRE) || s.getBlock() instanceof MagmaBlock
                || s.is(BlockTags.CAMPFIRES) && s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT);
    }

    private static boolean tick(ServerPlayer p) {
        ServerLevel level = HELD.get(p.getUUID());
        if (level == null)
            return false;
        int d = level != p.serverLevel() || Moves.barred(p) || p.isInWater() || !Features.has(p, "cloak") ? -1 : heat(p);
        if (d < 0) {
            end(p);
            return false;
        }
        Vec3 known = p.getKnownMovement(), flat = known.multiply(1, 0, 1);
        double speed = flat.length();
        Vec3 way = speed > 0.05 ? Moves.steer(flat.normalize(), p, MoveTuning.UPDRAFT_TURN) : Moves.look(p);
        speed = Math.max(speed, MoveTuning.UPDRAFT_DRIFT);
        double lift = Mth.lerp((double) d / MoveTuning.UPDRAFT_DEPTH, MoveTuning.UPDRAFT_RISE, -MoveTuning.UPDRAFT_SINK);
        double up = known.y + Mth.clamp(lift - known.y, -MoveTuning.UPDRAFT_ACCEL, MoveTuning.UPDRAFT_ACCEL);
        Moves.go(p, new Vec3(way.x * speed, up, way.z * speed));
        if (p.tickCount % 3 == 0)
            level.sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() - 0.4, p.getZ(), 3, 0.4, 0.2, 0.4, 0.02);
        return true;
    }

    private static void end(ServerPlayer p) {
        if (HELD.get(p.getUUID()) == null)
            return;
        HELD.remove(p.getUUID());
        Feedback.LOGGER.info("[updraft] {} folds the cloak", p.getScoreboardName());
    }
}

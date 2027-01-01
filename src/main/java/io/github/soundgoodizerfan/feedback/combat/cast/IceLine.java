// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Later;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/** Ice Line, held: at a run or a slide, water under and ahead of cold boots freezes into ice that melts again by itself. */
final class IceLine {

    static final Casts.Hold HOLD = new Casts.Hold(0f, IceLine::tick, IceLine::end);

    private static final class Line {
        ServerLevel level;
        int froze;
    }

    private static final Transient<Line> HELD = Transient.create();

    private IceLine() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p) || p.isInWater())
            return Casts.refuse(p, "move_barred");
        if (!p.mayBuild())
            return Casts.refuse(p, "ice_line_claim");
        Line l = new Line();
        l.level = p.serverLevel();
        HELD.put(p.getUUID(), l);
        CastFx.sound(l.level, p.position(), SoundEvents.PLAYER_HURT_FREEZE, 0.4f, 1.6f);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Line l = HELD.get(p.getUUID());
        if (l == null)
            return false;
        if (Moves.barred(p) || p.serverLevel() != l.level || !Features.has(p, "cold_boots")) {
            end(p);
            return false;
        }
        if (Moves.speed(p) < MoveTuning.WALK && CombatState.of(p).phase() != CombatPhase.SLIDE)
            return true;
        Vec3 way = Moves.way(p);
        for (int ahead = 0; ahead <= MoveTuning.ICE_AHEAD; ahead++)
            for (int side = -MoveTuning.ICE_ROUND; side <= MoveTuning.ICE_ROUND; side++) {
                Vec3 spot = p.position().add(way.scale(ahead)).add(-way.z * side, 0, way.x * side);
                // under the feet, or a block lower from a bank or a hop
                for (double down : new double[] {0.2, 1.2})
                    if (freeze(p, l, BlockPos.containing(spot.x, p.getY() - down, spot.z)))
                        break;
            }
        return true;
    }

    /** Freezes the still water at {@code at}, if it may. */
    private static boolean freeze(ServerPlayer p, Line l, BlockPos at) {
        ServerLevel lv = l.level;
        BlockState s = lv.getBlockState(at), ice = Blocks.FROSTED_ICE.defaultBlockState();
        if (!(s.getBlock() instanceof LiquidBlock) || !s.getFluidState().isSource() || !s.getFluidState().is(FluidTags.WATER)
                || !lv.getFluidState(at.above()).isEmpty() || !ice.canSurvive(lv, at) || !lv.isUnobstructed(ice, at, CollisionContext.empty())
                || !lv.mayInteract(p, at))
            return false;
        BlockSnapshot before = BlockSnapshot.create(lv.dimension(), lv, at);
        if (!lv.setBlockAndUpdate(at, ice))
            return false;
        if (EventHooks.onBlockPlace(p, before, Direction.UP)) { // a claim refused it
            before.restore();
            return false;
        }
        lv.scheduleTick(at, Blocks.FROSTED_ICE, Mth.nextInt(p.getRandom(), MoveTuning.ICE_MELT_LEAST, MoveTuning.ICE_MELT_MOST));
        // frosted ice never melts by itself in the dark
        Later.in(MoveTuning.ICE_MELT_MOST * 5, () -> {
            if (lv.isLoaded(at) && lv.getBlockState(at).is(Blocks.FROSTED_ICE))
                lv.setBlockAndUpdate(at, Blocks.WATER.defaultBlockState());
        });
        if (l.froze++ % 4 == 0) {
            lv.sendParticles(ParticleTypes.SNOWFLAKE, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.01);
            lv.playSound(null, at, SoundEvents.GLASS_PLACE, net.minecraft.sounds.SoundSource.PLAYERS, 0.4f, 1.5f);
        }
        return true;
    }

    private static void end(ServerPlayer p) {
        Line l = HELD.get(p.getUUID());
        if (l == null)
            return;
        HELD.remove(p.getUUID());
        Feedback.LOGGER.info("[ice_line] {} froze {}", p.getScoreboardName(), l.froze);
    }
}

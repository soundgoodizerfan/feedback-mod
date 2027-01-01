// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.MoveGear;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/** Grind, held: down onto a narrow top and along the line of blocks it belongs to, on a shield's metal rim. A jump leaves it with the speed. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Grind {

    static final Casts.Hold HOLD = new Casts.Hold(0f, Grind::tick, p -> end(p, "key"));

    private static final class Ride {
        ServerLevel level;
        /** The block being ridden onto, and the way to it. */
        BlockPos at;
        Direction way;
        double top, speed;
        final Set<UUID> met = new HashSet<>();
    }

    private static final Transient<Ride> HELD = Transient.create();

    private Grind() {
    }

    static boolean riding(ServerPlayer p) {
        return HELD.size() > 0 && HELD.get(p.getUUID()) != null;
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p) || p.isInWater())
            return Casts.refuse(p, "move_barred");
        if (p.onGround() && Moves.speed(p) < MoveTuning.RUN)
            return Casts.refuse(p, "grind_rail");
        Vec3 way = Moves.way(p);
        BlockPos at = under(p, way);
        if (at == null)
            return Casts.refuse(p, "grind_rail");
        Ride r = new Ride();
        r.level = p.serverLevel();
        r.at = at;
        r.top = top(r.level, at);
        r.way = Direction.getNearest(way.x, 0, way.z);
        // a line that runs only across the way taken is ridden the way it runs
        if (next(r.level, at, r.way, way) == null && next(r.level, at, r.way.getOpposite(), way) == null) {
            Direction side = r.way.getClockWise();
            if (next(r.level, at, side, way) == null)
                side = side.getOpposite();
            if (next(r.level, at, side, way) != null)
                r.way = side;
        }
        r.speed = Math.max(MoveTuning.GRIND_PUSH, Moves.speed(p));
        HELD.put(p.getUUID(), r);
        p.setData(FCombat.SURF, MoveGear.rimmed(p.getOffhandItem()) ? 2 : 1);
        CastFx.sound(r.level, p.position(), FSounds.CAST_WHOOSH.get(), 0.7f, 1.5f);
        Feedback.LOGGER.info("[grind] {} on at {}, speed {}", p.getScoreboardName(), at.toShortString(), r.speed);
        return true;
    }

    /** The narrow top to land on: below in the air, below or a step up ahead at a run. */
    @Nullable
    private static BlockPos under(ServerPlayer p, Vec3 way) {
        boolean ground = p.onGround();
        double low = p.getY() - (ground ? 0.5 : MoveTuning.GRIND_DROP), high = p.getY() + (ground ? MoveTuning.GRIND_FOOT : 0.6);
        BlockPos best = null;
        double bestOff = Double.MAX_VALUE;
        for (double ahead = 0; ahead <= 1.5; ahead += 0.5)
            for (double side = -0.4; side <= 0.4; side += 0.4) {
                Vec3 spot = p.position().add(way.scale(ahead)).add(-way.z * side, 0, way.x * side);
                for (int y = Mth.floor(high); y >= Mth.floor(low) - 1; y--) {
                    BlockPos pos = BlockPos.containing(spot.x, y, spot.z);
                    double top = top(p.level(), pos);
                    if (Double.isNaN(top) || top > high || top < low)
                        continue;
                    double off = ahead + Math.abs(side) + Math.abs(p.getY() - top);
                    if (off < bestOff) {
                        bestOff = off;
                        best = pos;
                    }
                    break;
                }
            }
        return best;
    }

    /** The height of {@code pos}'s top if it is a narrow one with room over it, else NaN. */
    private static double top(net.minecraft.world.level.Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        double y;
        if (s.is(BlockTags.RAILS))
            y = 0.125;
        else {
            VoxelShape shape = s.getCollisionShape(level, pos);
            if (shape.isEmpty())
                return Double.NaN;
            y = shape.max(Direction.Axis.Y);
            if (!(s.is(BlockTags.FENCES) || s.is(BlockTags.WALLS) || s.getBlock() instanceof IronBarsBlock || s.getBlock() instanceof ChainBlock)) {
                AABB crown = null;
                for (AABB box : shape.toAabbs())
                    if (box.maxY >= y - 1e-3)
                        crown = crown == null ? box : crown.minmax(box);
                if (crown == null || Math.min(crown.getXsize(), crown.getZsize()) > MoveTuning.GRIND_NARROW)
                    return Double.NaN;
            }
        }
        BlockPos over = BlockPos.containing(pos.getX(), pos.getY() + y + 0.1, pos.getZ());
        if (!over.equals(pos) && !level.getBlockState(over).getCollisionShape(level, over).isEmpty())
            return Double.NaN;
        return pos.getY() + y;
    }

    private record Step(BlockPos at, Direction way) {
    }

    /** The block the line goes on to from {@code at}: straight or a turn, by where the rider looks, level or one up or down. */
    @Nullable
    private static Step next(ServerLevel level, BlockPos at, Direction way, Vec3 look) {
        Direction first = way, second = way.getClockWise(), third = way.getCounterClockWise();
        if (look.x * second.getStepX() + look.z * second.getStepZ() < 0) {
            Direction swap = second;
            second = third;
            third = swap;
        }
        if (look.x * second.getStepX() + look.z * second.getStepZ() > 0.7) { // looking well round the corner: the turn first
            first = second;
            second = way;
        }
        double from = top(level, at);
        for (Direction d : new Direction[] {first, second, third})
            for (int dy : new int[] {0, -1, 1}) {
                BlockPos n = at.relative(d).above(dy);
                double top = top(level, n);
                if (!Double.isNaN(top) && Math.abs(top - from) <= 1.01)
                    return new Step(n, d);
            }
        return null;
    }

    private static boolean tick(ServerPlayer p) {
        Ride r = HELD.get(p.getUUID());
        if (r == null)
            return false;
        int flag = p.getData(FCombat.SURF);
        if (Moves.barred(p) || p.isInWater() || p.serverLevel() != r.level || flag == 0 || !MoveGear.rimmed(p.getItemInHand(Surfing.hand(flag)))) {
            end(p, "broken off");
            return false;
        }
        r.speed -= MoveTuning.GRIND_DRAG;
        if (r.speed < MoveTuning.GRIND_LEAST) {
            end(p, "slow");
            return false;
        }
        Vec3 pos = p.position();
        double along = along(r, pos);
        for (int i = 0; i < 3 && along < r.speed; i++) {
            Step n = next(r.level, r.at, r.way, Moves.look(p));
            if (n == null)
                break;
            double top = top(r.level, n.at());
            r.speed = Surfing.slope(r.speed, r.top - top);
            r.at = n.at();
            r.way = n.way();
            r.top = top;
            along = along(r, pos);
        }
        if (along < -0.4 || Double.isNaN(top(r.level, r.at)) || pos.y < r.top - 1.5 || Math.abs(off(r, pos).length()) > 2.5) {
            end(p, "rail ends");
            return false;
        }
        Vec3 way = Vec3.atLowerCornerOf(r.way.getNormal()), off = off(r, pos);
        Vec3 in = off.subtract(way.scale(off.dot(way))).scale(MoveTuning.GRIND_HOLD);
        double rise = r.top - pos.y;
        // pressed down onto it, so their own client stands on it and can jump
        double up = Math.abs(rise) < 0.1 ? -0.1 : Mth.clamp(rise * 0.5, -0.5, 0.5);
        Moves.go(p, new Vec3(way.x * r.speed + in.x, up, way.z * r.speed + in.z));
        if (ram(p, r, way))
            return false;
        if (p.tickCount % 2 == 0)
            r.level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y + 0.05, pos.z, 3, 0.15, 0.02, 0.15, 0.1);
        if (p.tickCount % 8 == 0)
            CastFx.sound(r.level, pos, net.minecraft.sounds.SoundEvents.GRINDSTONE_USE, 0.25f, 1.4f);
        return true;
    }

    /** From {@code pos} to the middle of the top being ridden onto, flat. */
    private static Vec3 off(Ride r, Vec3 pos) {
        return new Vec3(r.at.getX() + 0.5 - pos.x, 0, r.at.getZ() + 0.5 - pos.z);
    }

    private static double along(Ride r, Vec3 pos) {
        return off(r, pos).dot(Vec3.atLowerCornerOf(r.way.getNormal()));
    }

    /** Bodies met are struck as a surfed shield strikes them. @return whether one stopped the ride. */
    private static boolean ram(ServerPlayer p, Ride r, Vec3 way) {
        if (r.speed < DefenceTuning.SURF_RAM_LEAST)
            return false;
        for (LivingEntity e : Casts.near(p, p.position().add(way.scale(DefenceTuning.SURF_RAM_REACH / 2)).add(0, 0.6, 0),
                (DefenceTuning.SURF_RAM_REACH + r.speed) / 2 + 0.3)) {
            if (!r.met.add(e.getUUID()))
                continue;
            double speed = r.speed;
            float mine = BodyMass.of(p) + BodyMass.worn(p), theirs = BodyMass.of(e) + BodyMass.worn(e);
            boolean stops = Unmoved.on(e) || theirs > mine * DefenceTuning.SURF_RAM_STOP;
            ShieldSurf.strike(p, e, way, speed, mine, theirs, false);
            r.speed = stops ? 0 : speed * mine / (mine + theirs * DefenceTuning.SURF_RAM_DRAG);
            Feedback.LOGGER.info("[grind] {} rams {}, speed {} to {}", p.getScoreboardName(), e.getName().getString(), speed, r.speed);
            if (stops) {
                Moves.go(p, Vec3.ZERO);
                end(p, "stopped");
                return true;
            }
        }
        return false;
    }

    private static void end(ServerPlayer p, String why) {
        if (HELD.get(p.getUUID()) == null)
            return;
        HELD.remove(p.getUUID());
        p.setData(FCombat.SURF, 0);
        Feedback.LOGGER.info("[grind] {} off: {}", p.getScoreboardName(), why);
    }

    /** The jump off, with the speed ridden at. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (HELD.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Ride r = HELD.get(p.getUUID());
        if (r == null)
            return;
        Vec3 way = Vec3.atLowerCornerOf(r.way.getNormal());
        end(p, "jumped");
        Moves.go(p, new Vec3(way.x * r.speed, Math.max(0.42, p.getDeltaMovement().y), way.z * r.speed));
    }
}

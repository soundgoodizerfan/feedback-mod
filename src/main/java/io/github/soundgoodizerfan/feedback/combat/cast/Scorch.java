// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.HandlessBreak;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Scorch, held in the air: the suit's thrusters hold the fighter up and burn what is under them, bodies and ground. The suit's own heat is
 * the limit: it climbs until the servos cut out, and then the fighter falls.
 */
final class Scorch {

    private Scorch() {
    }

    static final Casts.Hold HOLD = new Casts.Hold(AfflictTuning.SCORCH_DRAIN, Scorch::tick, Scorch::letGo);

    /** Ticks each fighter has hovered. */
    private static final Map<UUID, Integer> TICKS = new HashMap<>();

    private static void letGo(ServerPlayer p) {
        TICKS.remove(p.getUUID());
    }

    static boolean act(ServerPlayer p) {
        if (p.onGround() || p.isInWater())
            return Casts.refuse(p, "scorch_ground");
        if (!Exhaust.carries(p, SkillKey.SCORCH))
            return false;
        TICKS.put(p.getUUID(), 0);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.5f);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        int ticks = TICKS.getOrDefault(p.getUUID(), 0);
        float lift = Exhaust.broken(p) || p.onGround() && ticks > 2 ? 0f : SuitServer.lift(p);
        if (lift <= 0f) {
            TICKS.remove(p.getUUID());
            Feedback.LOGGER.debug("[scorch] {} down after {} t", p.getScoreboardName(), ticks);
            return false;
        }
        TICKS.put(p.getUUID(), ticks + 1);
        // Hanging in its own exhaust, the suit cooks.
        SuitServer.warm(p, AfflictTuning.SCORCH_HEAT.value());
        // Thrust that does not carry the weight only slows the fall.
        double spare = lift * AfflictTuning.SCORCH_BODY.value() / (BodyMass.of(p) + BodyMass.worn(p)) - 1;
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * AfflictTuning.SCORCH_LEAN, Math.min(0, spare * AfflictTuning.SCORCH_SINK), look.z * AfflictTuning.SCORCH_LEAN);
        p.hurtMarked = true;
        p.resetFallDistance();

        ServerLevel lv = p.serverLevel();
        Vec3 from = p.position(), floor = floor(p, from);
        double deep = from.y - floor.y;
        for (int i = 0; i < 3; i++)
            lv.sendParticles(ParticleTypes.FLAME, from.x, from.y - deep * lv.random.nextDouble(), from.z, 1, 0.2, 0.1, 0.2, 0.01);
        if (ticks % AfflictTuning.SCORCH_EVERY == 0) {
            double r = Casts.reach(p, AfflictTuning.SCORCH_RADIUS);
            for (LivingEntity e : Casts.near(p, from.subtract(0, deep / 2, 0), deep / 2 + r))
                if (e.getY() < from.y && e.getBoundingBox().maxY >= floor.y && e.position().subtract(from).horizontalDistance() <= r + e.getBbWidth() / 2
                        && p.hasLineOfSight(e) && Grabbing.sear(p, e, Exhaust.HEAT))
                    Disorder.afflicted(p, e);
        }
        if (ticks % AfflictTuning.SCORCH_GROUND_EVERY == 0 && p.mayBuild())
            for (int i = 0; i < AfflictTuning.SCORCH_BLOCKS; i++)
                ground(p, lv, from);
        if (ticks % 10 == 0)
            CastFx.sound(lv, from, FSounds.CAST_WHOOSH.get(), 0.5f, 0.5f);
        return true;
    }

    /** Where the exhaust straight under {@code from} ends: the ground, or as far down as it burns. */
    private static Vec3 floor(ServerPlayer p, Vec3 from) {
        return clip(p, from).getLocation();
    }

    private static BlockHitResult clip(ServerPlayer p, Vec3 from) {
        return p.level().clip(new ClipContext(from, from.subtract(0, AfflictTuning.SCORCH_REACH, 0), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
    }

    /** One spot of the ground below: snow and ice melt, what burns is lit. */
    private static void ground(ServerPlayer p, ServerLevel lv, Vec3 from) {
        double r = AfflictTuning.SCORCH_RADIUS, turn = lv.random.nextDouble() * Mth.TWO_PI, off = r * Math.sqrt(lv.random.nextDouble());
        Vec3 spot = from.add(Math.cos(turn) * off, 0, Math.sin(turn) * off);
        // Not from inside a wall beside the fighter, nor from behind it.
        if (lv.clip(new ClipContext(from, spot, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS)
            return;
        BlockHitResult hit = clip(p, spot);
        BlockPos at = hit.getBlockPos();
        if (hit.getType() == HitResult.Type.MISS || !lv.mayInteract(p, at))
            return;
        BlockState s = lv.getBlockState(at);
        if (s.is(BlockTags.SNOW) || s.is(BlockTags.ICE)) {
            if (!HandlessBreak.allowed(lv, p, List.of(at)))
                return;
            // Only plain ice leaves water, as it does by a torch; packed ice and snow are gone.
            boolean water = s.getBlock() instanceof IceBlock && !lv.dimensionType().ultraWarm();
            lv.setBlockAndUpdate(at, water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
            CastFx.sound(lv, Vec3.atCenterOf(at), SoundEvents.FIRE_EXTINGUISH, 0.3f, 1.2f);
            return;
        }
        BlockPos over = at.relative(hit.getDirection());
        if (s.isFlammable(lv, at, hit.getDirection()) && lv.getBlockState(over).isAir() && BaseFireBlock.canBePlacedAt(lv, over, Direction.UP)) {
            BlockSnapshot before = BlockSnapshot.create(lv.dimension(), lv, over);
            // A claim can refuse the fire as it would refuse a flint and steel.
            if (lv.setBlockAndUpdate(over, BaseFireBlock.getState(lv, over)) && EventHooks.onBlockPlace(p, before, hit.getDirection()))
                before.restore();
        }
    }
}

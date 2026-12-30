// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.machine.piston.PistonTuning;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/**
 * Uproot: the block at your feet torn out and hurled. One heave of work goes into it, so a light block flies far and a heavy one barely clears your
 * toes; its hardness is the blow. Soft ground bursts on a body and blinds it; anything else staggers and comes to rest as a block.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Uproot {

    /** STAND-INS: the work of one heave, the fastest it can send a block (blocks a tick), the heaviest it lifts (Mu), ticks it rises first and ticks it is followed. */
    private static final double HEAVE = 2400, FASTEST = 1.5;
    private static final float HEAVIEST = 48f;
    private static final int RISE = 5, FLIGHT = 60;
    /** A block softer than this bursts. The hurt: a flat part and a part per point of hardness; ticks a burst blinds. */
    private static final float SOFT = 1f, DAMAGE = 3f, PER_HARDNESS = 1.5f;
    private static final int BLIND = 60;

    /** Every rock not yet landed, and who threw it. */
    private static final Map<FallingBlockEntity, ServerPlayer> ROCKS = new HashMap<>();

    private Uproot() {
    }

    static boolean act(ServerPlayer p) {
        Vec3 way = p.getLookAngle().multiply(1, 0, 1);
        way = way.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0, p.getYRot()) : way.normalize();
        ServerLevel level = p.serverLevel();
        BlockPos ahead = BlockPos.containing(p.position().add(way.scale(1.2)).add(0, -0.5, 0));
        BlockPos pos = liftable(p, level, ahead) ? ahead : BlockPos.containing(p.position().add(0, -0.5, 0));
        if (!p.onGround() || !liftable(p, level, pos))
            return Casts.refuse(p, "uproot");
        BlockState state = level.getBlockState(pos);
        if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, p)).isCanceled())
            return Casts.refuse(p, "uproot");
        float hardness = state.getDestroySpeed(level, pos), mass = PistonTuning.massOf(state, level, pos);
        FallingBlockEntity rock = FallingBlockEntity.fall(level, pos, state);
        rock.disableDrop();
        rock.dropItem = false;
        ROCKS.put(rock, p);
        rock.setDeltaMovement(0, 0.5, 0);
        rock.hurtMarked = true;
        double speed = Math.min(FASTEST, Math.sqrt(2 * HEAVE / mass) / FTuning.TICKS_PER_SECOND) * Casts.power(p);
        later(p, RISE, () -> {
            if (rock.isRemoved())
                return;
            Vec3 look = p.getLookAngle();
            rock.setDeltaMovement(look.x * speed, look.y * speed + 0.1, look.z * speed);
            rock.hurtMarked = true;
            CastFx.sound(level, rock.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.7f);
            fly(p, level, rock, hardness, FLIGHT);
        });
        Vec3 at = Vec3.atCenterOf(pos);
        CastFx.debris(level, at.add(0, 0.6, 0), 30, 0.5);
        CastFx.sound(level, at, FSounds.CAST_SLAM.get(), 1f, 0.8f);
        return true;
    }

    /** Whether {@code p} could dig {@code pos} up here and lift it: a whole plain block, a tool for it on the hotbar if it needs one, nothing on top, and the ground theirs to change. */
    private static boolean liftable(ServerPlayer p, ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || s.hasBlockEntity() || !s.getFluidState().isEmpty() || s.getDestroySpeed(level, pos) < 0 || s.getPistonPushReaction() != PushReaction.NORMAL
                || !s.isCollisionShapeFullBlock(level, pos) || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                || PistonTuning.massOf(s, level, pos) > HEAVIEST || !p.mayBuild() || !level.mayInteract(p, pos))
            return false;
        return !s.requiresCorrectToolForDrops() || digger(p, s).isCorrectToolForDrops(s);
    }

    /** The first tool on the hotbar that digs {@code s}, else what is in hand. */
    private static ItemStack digger(ServerPlayer p, BlockState s) {
        for (int i = 0; i < Inventory.getSelectionSize(); i++)
            if (p.getInventory().getItem(i).isCorrectToolForDrops(s))
                return p.getInventory().getItem(i);
        return p.getMainHandItem();
    }

    /** One tick of the flight: it strikes the first body it meets. */
    private static void fly(ServerPlayer p, ServerLevel level, FallingBlockEntity rock, float hardness, int left) {
        if (rock.isRemoved() || left <= 0)
            return;
        Vec3 v = rock.getDeltaMovement(), c = rock.getBoundingBox().getCenter();
        LivingEntity hit = null;
        for (LivingEntity e : near(p, c, 2.5))
            if (e.getBoundingBox().intersects(rock.getBoundingBox().inflate(0.2).expandTowards(v)) && (hit == null || e.distanceToSqr(c) < hit.distanceToSqr(c)))
                hit = e;
        if (hit == null) {
            later(p, 1, () -> fly(p, level, rock, hardness, left - 1));
            return;
        }
        boolean soft = hardness < SOFT;
        hit.invulnerableTime = 0;
        hit.hurt(p.damageSources().playerAttack(p), DAMAGE + hardness * PER_HARDNESS);
        if (soft) {
            hit.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Disorder.lasts(p, BLIND), 0, false, false));
            FightStates.put(hit, FightState.DISORDERED, Disorder.lasts(p, BLIND), p);
            Disorder.note(p, hit, Disorder.Kind.BLINDED);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, rock.getBlockState()), c.x, c.y, c.z, 60, 0.4, 0.4, 0.4, 0.2);
            ROCKS.remove(rock);
            crumble(p, rock);
        } else {
            if (stagger(p, hit, new Work((float) HEAVE)))
                FightStates.put(hit, FightState.STAGGERED, 0, p);
            Casts.push(hit, v.x * 0.5, 0.2, v.z * 0.5);
            rock.setDeltaMovement(v.x * -0.1, 0.1, v.z * -0.1); // spent: it drops at the body's feet
            rock.hurtMarked = true;
        }
        CastFx.pulse(level, c, v, CastFx.STEEL, 1.2f, 6);
        CastFx.sound(level, c, FSounds.CAST_SLAM.get(), 1f, soft ? 1.3f : 0.7f);
    }

    /** Breaks {@code rock} up into what digging it would have given. */
    private static void crumble(ServerPlayer p, FallingBlockEntity rock) {
        BlockState s = rock.getBlockState();
        rock.discard();
        Block.dropResources(s, rock.level(), rock.blockPosition(), null, p, digger(p, s));
    }

    /** {@code rock} has landed: it is placed as {@code p}'s own hand would place it, so a claim or spawn protection can refuse it. */
    private static void settle(ServerPlayer p, FallingBlockEntity rock) {
        ServerLevel level = (ServerLevel) rock.level();
        BlockPos pos = rock.blockPosition();
        BlockState s = rock.getBlockState();
        if (level.mayInteract(p, pos) && level.getBlockState(pos).canBeReplaced() && s.canSurvive(level, pos)) {
            BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
            if (level.setBlockAndUpdate(pos, s)) {
                if (!EventHooks.onBlockPlace(p, before, Direction.UP))
                    return;
                before.restore();
            }
        }
        crumble(p, rock);
    }

    /** Vanilla discards a landed rock without placing it ({@code disableDrop}); this places it, whoever threw it still being there or not. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ROCKS.isEmpty())
            return;
        for (var it = ROCKS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (!e.getKey().isRemoved())
                continue;
            it.remove();
            if (e.getKey().getRemovalReason() == Entity.RemovalReason.DISCARDED)
                settle(e.getValue(), e.getKey());
        }
    }

    /** A saved rock would land with nobody to place it. */
    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        ROCKS.forEach((rock, p) -> {
            if (!rock.isRemoved())
                crumble(p, rock);
        });
        ROCKS.clear();
    }
}

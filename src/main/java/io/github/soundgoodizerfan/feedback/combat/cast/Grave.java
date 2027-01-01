// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Grave: the soft ground under a foe gives way and it sinks to the waist, further on loose ground, which chokes it. Only the body is moved and held,
 * and it is put back on top at the end; no block changes.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Grave {

    private static final class Pit {
        final ServerPlayer by;
        final LivingEntity body;
        final Vec3 top;
        final boolean loose;
        final double waist, deepest;
        final int ticks;
        int age;

        Pit(ServerPlayer by, LivingEntity body, boolean loose, int ticks) {
            this.by = by;
            this.body = body;
            this.top = body.position();
            this.loose = loose;
            this.waist = Math.min(ShowTuning.GRAVE_DEPTH, body.getBbHeight() * 0.5);
            this.deepest = waist + (loose ? Math.min(ShowTuning.GRAVE_DEEPER, body.getBbHeight() * 0.35) : 0);
            this.ticks = ticks;
        }
    }

    private static final List<Pit> PITS = new ArrayList<>();

    private Grave() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = Casts.ahead(p, ShowTuning.GRAVE_REACH, 0.8);
        if (t == null || !t.onGround() || t.isPassenger() || !p.hasLineOfSight(t) || Unmoved.on(t))
            return Casts.refuse(p, "grave_nobody");
        BlockState ground = p.level().getBlockState(BlockPos.containing(t.getX(), t.getY() - 0.2, t.getZ()));
        if (!ground.is(BlockTags.MINEABLE_WITH_SHOVEL))
            return Casts.refuse(p, "grave_ground");
        boolean loose = ground.is(BlockTags.SAND) || ground.is(Tags.Blocks.GRAVELS) || ground.is(BlockTags.SNOW) || ground.is(BlockTags.SOUL_SPEED_BLOCKS)
                || ground.is(Tags.Blocks.SANDS) || ground.is(net.minecraft.world.level.block.Blocks.MUD);
        int ticks = Disorder.lasts(p, t instanceof Player ? ShowTuning.GRAVE_PLAYER : ShowTuning.GRAVE_TICKS);
        t.stopRiding();
        Hobble.put(t, ticks, 1);
        StateMoves.land(p, SkillKey.GRAVE, t);
        FightStates.put(t, FightState.PINNED, ticks, p);
        PITS.add(new Pit(p, t, loose, ticks));
        ServerLevel lv = p.serverLevel();
        CastFx.debris(lv, t.position(), 24, 0.6);
        CastFx.sound(lv, t.position(), FSounds.CAST_ROOT.get(), 1f, 0.6f);
        Feedback.LOGGER.info("[grave] {} sinks for {} ticks", t.getName().getString(), ticks);
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PITS.isEmpty())
            return;
        for (Iterator<Pit> it = PITS.iterator(); it.hasNext(); ) {
            Pit pit = it.next();
            LivingEntity e = pit.body;
            if (e.isRemoved() || !e.isAlive()) {
                it.remove();
                continue;
            }
            // one taken elsewhere (a teleport) is no longer in the ground
            if (++pit.age > pit.ticks || e.position().subtract(pit.top).horizontalDistanceSqr() > 4 || Math.abs(e.getY() - pit.top.y) > 3) {
                if (e.position().distanceToSqr(pit.top) < 9)
                    up(pit);
                it.remove();
                continue;
            }
            double sunk = pit.age <= 5 ? pit.waist * pit.age / 5
                    : Math.min(pit.deepest, pit.waist + (pit.deepest - pit.waist) * (pit.age - 5) / Math.max(1.0, pit.ticks - 5));
            Vec3 at = pit.top.add(0, -sunk, 0);
            if (e.position().distanceToSqr(at) > 0.0025)
                e.teleportTo(at.x, at.y, at.z);
            e.setDeltaMovement(Vec3.ZERO);
            e.hurtMarked = true;
            e.fallDistance = 0f;
            if (pit.loose && pit.age % 20 == 0)
                e.hurt(e.damageSources().inWall(), ShowTuning.GRAVE_CHOKE);
        }
    }

    private static void up(Pit pit) {
        pit.body.teleportTo(pit.top.x, pit.top.y, pit.top.z);
        pit.body.setDeltaMovement(Vec3.ZERO);
        pit.body.hurtMarked = true;
    }

    /** Nobody is saved in the ground. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PITS.removeIf(pit -> {
            if (pit.body != event.getEntity())
                return false;
            up(pit);
            return true;
        });
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        PITS.forEach(Grave::up);
        PITS.clear();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.ShowGear;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Tripline: a cord between the fighter and a block. The first few foes to run into it go down; one who sneaks or walks passes. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Tripline {

    private static final class Wire {
        final ServerPlayer by;
        final ServerLevel level;
        final Vec3 a, b;
        final long until;
        final Set<UUID> tripped = new HashSet<>();

        Wire(ServerPlayer by, Vec3 a, Vec3 b) {
            this.by = by;
            this.level = by.serverLevel();
            this.a = a;
            this.b = b;
            this.until = level.getGameTime() + ShowTuning.TRIP_TICKS;
        }
    }

    private static final Map<UUID, Wire> WIRES = new HashMap<>();

    private Tripline() {
    }

    static boolean act(ServerPlayer p) {
        InteractionHand hand = ShowGear.cord(p.getMainHandItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack cord = p.getItemInHand(hand);
        if (!ShowGear.cord(cord))
            return Casts.refuse(p, "tripline_cord");
        HitResult at = p.pick(ShowTuning.TRIP_REACH, 1f, false);
        if (at.getType() != HitResult.Type.BLOCK)
            return Casts.refuse(p, "tripline_block");
        Wire w = new Wire(p, p.position().add(0, 0.3, 0), at.getLocation());
        if (!p.hasInfiniteMaterials())
            cord.shrink(1);
        WIRES.put(p.getUUID(), w);
        p.swing(hand, true);
        draw(w);
        CastFx.sound(w.level, w.b, SoundEvents.TRIPWIRE_ATTACH, 1f, 1f);
        return true;
    }

    private static void draw(Wire w) {
        CastFx.line(w.level, new DustParticleOptions(new Vector3f(0.8f, 0.8f, 0.8f), 0.4f), w.a, w.b, 0.4);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (WIRES.isEmpty())
            return;
        WIRES.values().removeIf(w -> {
            long now = w.level.getGameTime();
            ServerPlayer p = w.by;
            if (now >= w.until || p.isRemoved() || !p.isAlive() || p.level() != w.level)
                return true;
            if (now % 10 == 0)
                draw(w);
            for (LivingEntity e : Casts.near(p, w.a.add(w.b).scale(0.5), w.a.distanceTo(w.b) / 2 + 1)) {
                if (w.tripped.contains(e.getUUID()) || e.isCrouching() || e.getBoundingBox().clip(w.a, w.b).isEmpty() || !running(e))
                    continue;
                w.tripped.add(e.getUUID());
                trip(p, w, e);
                if (w.tripped.size() >= ShowTuning.TRIP_MOST)
                    return true;
            }
            return false;
        });
    }

    private static boolean running(LivingEntity e) {
        if (e instanceof Player player)
            return player.isSprinting() || player.getKnownMovement().horizontalDistance() >= ShowTuning.TRIP_RUN;
        return Math.hypot(e.getX() - e.xo, e.getZ() - e.zo) >= ShowTuning.TRIP_RUN_MOB;
    }

    private static void trip(ServerPlayer p, Wire w, LivingEntity e) {
        Vec3 v = e instanceof Player ? e.getKnownMovement() : new Vec3(e.getX() - e.xo, 0, e.getZ() - e.zo);
        Vec3 way = v.multiply(1, 0, 1).normalize();
        Casts.stagger(p, e, new Work(ShowTuning.TRIP_WORK));
        Casts.fling(e, way.x * ShowTuning.TRIP_PUSH, 0.2, way.z * ShowTuning.TRIP_PUSH);
        StateMoves.land(p, SkillKey.TRIPLINE, e);
        CastFx.sound(w.level, e.position(), FSounds.CAST_ROOT.get(), 1f, 1.4f);
        Feedback.LOGGER.info("[tripline] {} goes down", e.getName().getString());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        WIRES.clear();
    }
}

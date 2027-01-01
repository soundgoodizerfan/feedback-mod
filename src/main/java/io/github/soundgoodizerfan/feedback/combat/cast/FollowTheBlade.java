// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.MoveGear;
import io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

/**
 * Follow the Blade: to where the fighter's own spatial weapon is, in a body or in the world, as an ender pearl would take them, and it is in
 * their hand again. Both sides keep who has such a weapon out, since the skill's gear is then not in the hand.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class FollowTheBlade {

    private static final Map<UUID, List<ThrownWeapon>> SERVER = new ConcurrentHashMap<>(), CLIENT = new ConcurrentHashMap<>();

    private FollowTheBlade() {
    }

    /** The latest spatial weapon {@code who} has out in their own world, or null. */
    @Nullable
    public static ThrownWeapon out(LivingEntity who) {
        var all = (who.level().isClientSide ? CLIENT : SERVER).get(who.getUUID());
        if (all == null)
            return null;
        synchronized (all) {
            for (int i = all.size() - 1; i >= 0; i--) {
                ThrownWeapon w = all.get(i);
                if (!w.isRemoved() && w.level() == who.level() && MoveGear.ender(w.stack()))
                    return w;
            }
        }
        return null;
    }

    static boolean act(ServerPlayer p) {
        ThrownWeapon w = out(p);
        if (w == null || w.distanceTo(p) > MoveTuning.FOLLOW_REACH)
            return Casts.refuse(p, "follow_the_blade_out");
        ServerLevel lv = p.serverLevel();
        Vec3 to = room(p, w.position());
        if (to == null)
            return Casts.refuse(p, "follow_the_blade_room");
        var event = NeoForge.EVENT_BUS.post(new EntityTeleportEvent(p, to.x, to.y, to.z));
        if (event.isCanceled())
            return false;
        Vec3 from = p.position(), speed = p.getKnownMovement();
        p.teleportTo(event.getTargetX(), event.getTargetY(), event.getTargetZ());
        Moves.go(p, speed);
        if (w.pickup == AbstractArrow.Pickup.ALLOWED) {
            ItemStack back = w.takeOut();
            if (p.getMainHandItem().isEmpty())
                p.setItemInHand(InteractionHand.MAIN_HAND, back);
            else if (!p.getInventory().add(back))
                p.drop(back, false);
        } else
            w.discard(); // the copy a creative thrower never let go of
        CastFx.sound(lv, from, net.minecraft.sounds.SoundEvents.PLAYER_TELEPORT, 0.8f, 1f);
        CastFx.sound(lv, p.position(), FSounds.CAST_VEIL.get(), 0.8f, 1.3f);
        CastFx.trail(lv, p, new Vec3(0, 0.9, 0), CastFx.SHADOW, 0.14f, 6);
        CastFx.streak(lv, from.add(0, 1, 0), p.position().add(0, 1, 0), CastFx.SHADOW, 0.08f, 6);
        Feedback.LOGGER.info("[follow_the_blade] {} goes {} blocks", p.getScoreboardName(), Math.round(from.distanceTo(p.position())));
        return true;
    }

    /** A free place for the whole body at or right by {@code at}, or null. */
    @Nullable
    private static Vec3 room(ServerPlayer p, Vec3 at) {
        for (double up : new double[] {0, -1, 0.5, -1.8, 1})
            for (double out : new double[] {0, 0.7, 1.2})
                for (int i = 0; i < 8; i++) {
                    Vec3 way = p.position().subtract(at).multiply(1, 0, 1);
                    way = (way.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : way.normalize()).yRot((float) (i * Math.PI / 4));
                    Vec3 to = at.add(way.scale(out)).add(0, up, 0);
                    if (p.level().noCollision(p, p.getBoundingBox().move(to.subtract(p.position()))))
                        return to;
                }
        return null;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ThrownWeapon w && w.getOwner() != null) {
            var all = (event.getLevel().isClientSide ? CLIENT : SERVER).computeIfAbsent(w.getOwner().getUUID(), id -> new ArrayList<>());
            synchronized (all) {
                all.add(w);
            }
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof ThrownWeapon w))
            return;
        var map = event.getLevel().isClientSide ? CLIENT : SERVER;
        map.values().removeIf(all -> {
            synchronized (all) {
                all.remove(w);
                return all.isEmpty();
            }
        });
    }
}

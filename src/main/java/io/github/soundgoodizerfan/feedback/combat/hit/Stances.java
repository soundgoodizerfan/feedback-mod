// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.net.StanceSyncPayload;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Every fighter's {@link Stance}. The client picks it and tells the server ({@code StancePayload}); the server passes
 * it to whoever sees the fighter ({@link StanceSyncPayload}), so both sides and every watcher read the same one.
 * Holds no client class, so common code may ask.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Stances {

    /** What this client has heard, its own player included. */
    private static final Map<UUID, Stance> CLIENT = new ConcurrentHashMap<>();
    private static final Map<UUID, Stance> SERVER = new HashMap<>();

    private Stances() {
    }

    public static Stance of(Player player) {
        return (player.level().isClientSide ? CLIENT : SERVER).getOrDefault(player.getUUID(), Stance.DEFAULT);
    }

    /** Whether {@code player} fights bare-handed: attacks and fist skills treat both hands as empty. */
    public static boolean bare(Player player) {
        return of(player).grip() == Stance.Grip.BARE;
    }

    /** What {@code player} holds in the main hand as far as combat is concerned. */
    public static ItemStack mainHand(Player player) {
        return bare(player) ? ItemStack.EMPTY : player.getMainHandItem();
    }

    public static void set(ServerPlayer player, Stance stance) {
        SERVER.put(player.getUUID(), stance);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, StanceSyncPayload.of(player.getUUID(), stance));
    }

    /** The client's record of a fighter, its own or another's. */
    public static void heard(UUID player, Stance stance) {
        CLIENT.put(player, stance);
    }

    /** Leaving a world drops every record: the next server starts everyone on the default. */
    public static void forgetClient() {
        CLIENT.clear();
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer watcher)
            PacketDistributor.sendToPlayer(watcher, StanceSyncPayload.of(seen.getUUID(), of(seen)));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SERVER.remove(event.getEntity().getUUID());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Short-lived state kept per entity: a cooldown, a last move, a bank. A plain static {@code Map<UUID, T>} never empties (a mob hit once stays in it for
 * the life of the server); this one is forgotten when the entity dies, when the player logs out, when the server stops, and (given a {@code ttlTicks})
 * when it has not been written for that long. Server side only. Nothing here is saved: state that must survive a restart is an attachment.
 *
 * <p>{@code ttlTicks} of 0 means no expiry: right for state keyed by a player that is wanted for the whole session (a stance, a stamina level).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Transient<T> {

    private record Entry<T>(T value, long expires) {
    }

    private static final List<Transient<?>> ALL = new ArrayList<>();
    private static long clock;

    private final Map<UUID, Entry<T>> entries = new HashMap<>();
    private final long ttlTicks;

    private Transient(long ttlTicks) {
        this.ttlTicks = ttlTicks;
        synchronized (ALL) {
            ALL.add(this);
        }
    }

    /** State with no expiry: forgotten at death, logout and server stop only. */
    public static <T> Transient<T> create() {
        return new Transient<>(0L);
    }

    /** State forgotten {@code ttlTicks} after it was last written, as well as at death, logout and server stop. */
    public static <T> Transient<T> create(long ttlTicks) {
        return new Transient<>(ttlTicks);
    }

    private long expiry() {
        return ttlTicks <= 0L ? Long.MAX_VALUE : clock + ttlTicks;
    }

    @Nullable
    public T get(UUID who) {
        Entry<T> e = entries.get(who);
        if (e == null)
            return null;
        if (e.expires() <= clock) {
            entries.remove(who);
            return null;
        }
        return e.value();
    }

    public T getOrDefault(UUID who, T fallback) {
        T found = get(who);
        return found == null ? fallback : found;
    }

    public void put(UUID who, T value) {
        entries.put(who, new Entry<>(value, expiry()));
    }

    /** The value for {@code who}, made by {@code make} and kept if there is none yet (reading it does not renew its expiry; writing it with {@link #put} does). */
    public T computeIfAbsent(UUID who, Function<UUID, T> make) {
        T found = get(who);
        if (found != null)
            return found;
        T made = make.apply(who);
        put(who, made);
        return made;
    }

    public void remove(UUID who) {
        entries.remove(who);
    }

    public int size() {
        return entries.size();
    }

    private void sweep() {
        for (Iterator<Entry<T>> it = entries.values().iterator(); it.hasNext();)
            if (it.next().expires() <= clock)
                it.remove();
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        clock++;
        if (clock % 200L == 0L)
            synchronized (ALL) {
                ALL.forEach(Transient::sweep);
            }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        forget(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event.getEntity());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        synchronized (ALL) {
            ALL.forEach(t -> t.entries.clear());
        }
        clock = 0L;
    }

    private static void forget(LivingEntity who) {
        if (who.level().isClientSide)
            return;
        synchronized (ALL) {
            ALL.forEach(t -> t.entries.remove(who.getUUID()));
        }
    }
}

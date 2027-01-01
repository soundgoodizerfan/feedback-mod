// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.UUID;

/** Bind: a parry held instead of turned. Both fighters stand locked weapon to weapon; the foe's blows do nothing, and your next cast breaks it. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Bind {

    /** STAND-INS: ticks after a parry a bind can be made, ticks it holds, and how far apart the two may be. */
    private static final int AFTER = 40, TICKS = 60;
    private static final double REACH = 4;

    /** {@code made} is the tick a lock that outlives its own cast was made (else -1): the cast's end, that tick, leaves it. */
    private record Lock(LivingEntity foe, long until, Hobble.Held theirs, Hobble.Held own, long made) {
    }

    /** Whose blow each fighter last parried; each fighter's lock; and who holds each foe. */
    private static final Transient<LivingEntity> PARRIED = Transient.create(AFTER);
    private static final int LONGEST = Math.round(TICKS * CastTuning.WIND_FULL_POWER);
    private static final Transient<Lock> LOCKS = Transient.create(LONGEST);
    private static final Transient<UUID> HOLDER = Transient.create(LONGEST);

    private Bind() {
    }

    /** {@code p} parried {@code source}: only a blow struck by hand can be bound. */
    static void parried(ServerPlayer p, DamageSource source) {
        if (source.getDirectEntity() instanceof LivingEntity foe && foe == source.getEntity())
            PARRIED.put(p.getUUID(), foe);
    }

    /** Whose blow {@code p} parried by hand a moment ago, or null. */
    static LivingEntity parried(ServerPlayer p) {
        return PARRIED.get(p.getUUID());
    }

    /** That parry is spent. */
    static void forget(ServerPlayer p) {
        PARRIED.remove(p.getUUID());
    }

    static boolean act(ServerPlayer p) {
        LivingEntity foe = PARRIED.get(p.getUUID());
        if (foe == null || !foe.isAlive() || foe.level() != p.level() || foe.distanceTo(p) > REACH)
            return Casts.refuse(p, "bind");
        PARRIED.remove(p.getUUID());
        int span = Casts.span(p, TICKS), ticks = Hobble.ticks(foe, Disorder.lasts(p, span));
        StateMoves.land(p, "bind", foe);
        lock(p, foe, span, ticks, -1);
        Vec3 mid = p.getEyePosition().add(foe.getEyePosition()).scale(0.5);
        CastFx.shards(p.serverLevel(), mid, CastFx.STEEL, 1.2f, 8);
        CastFx.sound(p.serverLevel(), mid, FSounds.CAST_GUARD.get(), 1f, 0.7f);
        return true;
    }

    /** Holds {@code foe}'s weapon for {@code ticks}, legs and all: its blows do nothing and both stand. */
    static void lock(ServerPlayer p, LivingEntity foe, int span, int ticks, long made) {
        foe.stopUsingItem();
        LOCKS.put(p.getUUID(), new Lock(foe, p.level().getGameTime() + ticks, Hobble.pin(p, foe, span, 1), Hobble.put(p, ticks, 1), made));
        HOLDER.put(foe.getUUID(), p.getUUID());
    }

    /** Lets go of whatever {@code p} has bound. */
    static void end(ServerPlayer p) {
        Lock l = LOCKS.get(p.getUUID());
        if (l == null || l.made() == p.level().getGameTime())
            return;
        LOCKS.remove(p.getUUID());
        HOLDER.remove(l.foe().getUUID());
        Hobble.free(l.theirs()); // only the bind's own holds: the cast that ended it may just have pinned the foe itself
        Hobble.free(l.own());
    }

    /** A bind with nobody left in it lets its fighter go. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (LOCKS.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Lock l = LOCKS.get(p.getUUID());
        if (l != null && (!l.foe().isAlive() || l.foe().level() != p.level() || l.foe().distanceTo(p) > REACH))
            end(p);
    }

    /** Run by {@code DamageResolver}, in its phase: a bound weapon strikes nobody. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (HOLDER.size() == 0 || !(event.getSource().getDirectEntity() instanceof LivingEntity foe) || foe != event.getSource().getEntity())
            return;
        UUID by = HOLDER.get(foe.getUUID());
        Lock l = by == null ? null : LOCKS.get(by);
        if (l != null && l.foe() == foe && foe.level().getGameTime() < l.until() && foe.level().getPlayerByUUID(by) instanceof ServerPlayer p
                && p.distanceTo(foe) <= REACH)
            event.setCanceled(true);
    }
}

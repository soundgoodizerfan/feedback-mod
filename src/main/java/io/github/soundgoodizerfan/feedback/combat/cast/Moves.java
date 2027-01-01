// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the casts that move a fighter share: reading the speed they bring, sending them on, and forgiving the fall a cast's own throw makes. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Moves {

    /** A throw under way: where it left from and ticks since. */
    private static final class Thrown {
        double from;
        int ticks;

        Thrown(double from) {
            this.from = from;
        }
    }

    private static final Transient<Thrown> THROWN = Transient.create();

    private Moves() {
    }

    /** Sends {@code p} on at {@code v}: their own client does the moving. */
    static void go(ServerPlayer p, Vec3 v) {
        p.setDeltaMovement(v);
        p.hurtMarked = true;
        p.resetFallDistance();
    }

    /** The flat speed {@code p} is going at, as their client last said. */
    static double speed(ServerPlayer p) {
        return p.getKnownMovement().horizontalDistance();
    }

    /** The flat way {@code p} is going, or where they look if standing. */
    static Vec3 way(ServerPlayer p) {
        Vec3 moved = p.getKnownMovement().multiply(1, 0, 1);
        return moved.lengthSqr() > 1e-4 ? moved.normalize() : look(p);
    }

    /** The flat way {@code p} looks. */
    static Vec3 look(ServerPlayer p) {
        return Vec3.directionFromRotation(0, p.getYRot());
    }

    /** {@code way} turned toward the flat look of {@code p} by at most {@code most} radians. */
    static Vec3 steer(Vec3 way, ServerPlayer p, double most) {
        Vec3 look = look(p);
        double turn = Math.atan2(way.z * look.x - way.x * look.z, way.x * look.x + way.z * look.z);
        return way.yRot((float) Mth.clamp(turn, -most, most));
    }

    /** Whether {@code p} is in no state to be carried about. */
    static boolean barred(ServerPlayer p) {
        return !p.isAlive() || p.isSpectator() || p.isPassenger() || p.getAbilities().flying || p.isFallFlying()
                || CombatState.of(p).phase() == CombatPhase.STAGGER;
    }

    /** A cast has thrown {@code p} up: until they stand again, only what they fall below here hurts. */
    static void forgive(ServerPlayer p) {
        p.resetFallDistance();
        THROWN.put(p.getUUID(), new Thrown(p.getY()));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (THROWN.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Thrown t = THROWN.get(p.getUUID());
        if (t == null)
            return;
        if (p.getY() >= t.from)
            p.fallDistance = 0f;
        if (++t.ticks > 4 && (p.onGround() || p.isInWater()) || t.ticks > 200)
            THROWN.remove(p.getUUID());
    }
}

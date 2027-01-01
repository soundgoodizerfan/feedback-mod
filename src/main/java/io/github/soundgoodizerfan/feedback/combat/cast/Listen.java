// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Listen: standing still, the listener is shown everything that moves about them, through walls, and marks what they could. Moving ends it, and
 * while it runs their own heart can be heard by whatever hears.
 */
final class Listen {

    private static final class Ear {
        final Vec3 at;
        final Glow glow = new Glow();
        int age;

        Ear(Vec3 at) {
            this.at = at;
        }
    }

    private static final Map<UUID, Ear> EARS = new HashMap<>();

    static final Casts.Hold HOLD = new Casts.Hold(ShowTuning.LISTEN_DRAIN, Listen::tick, Listen::letGo);

    private Listen() {
    }

    static boolean act(ServerPlayer p) {
        if (!p.onGround() || p.getKnownMovement().horizontalDistance() > ShowTuning.LISTEN_MOVED)
            return Casts.refuse(p, "listen");
        EARS.put(p.getUUID(), new Ear(p.position()));
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_VEIL.get(), 0.4f, 0.6f);
        Feedback.LOGGER.info("[listen] {} listens", p.getScoreboardName());
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Ear ear = EARS.get(p.getUUID());
        if (ear == null)
            return false;
        if (p.position().distanceTo(ear.at) > ShowTuning.LISTEN_STILL) {
            letGo(p);
            return false;
        }
        if (ear.age % ShowTuning.LISTEN_EVERY == 0) {
            double reach = ShowTuning.LISTEN_REACH;
            List<LivingEntity> moving = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach),
                    e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(p) <= reach * reach && moved(e));
            ear.glow.show(List.of(p), moving);
            for (LivingEntity e : Casts.near(p, p.position(), reach))
                if (moving.contains(e))
                    StateMoves.land(p, SkillKey.LISTEN, e);
        }
        if (ear.age % ShowTuning.LISTEN_BEAT == 0) {
            CastFx.heartbeat(p, 0.8f);
            p.level().gameEvent(GameEvent.ENTITY_ACTION, p.position(), GameEvent.Context.of(p));
        }
        ear.age++;
        return true;
    }

    private static boolean moved(LivingEntity e) {
        double d = e instanceof Player ? e.getKnownMovement().length() : e.position().distanceTo(new Vec3(e.xo, e.yo, e.zo));
        return d > ShowTuning.LISTEN_MOVED;
    }

    private static void letGo(ServerPlayer p) {
        Ear ear = EARS.remove(p.getUUID());
        if (ear != null)
            ear.glow.show(List.of(p), List.<Entity>of());
    }
}

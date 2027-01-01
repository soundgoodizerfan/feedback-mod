// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Rotor, held: a wide head whirled overhead in the air. The fighter hangs, sinking slowly and drifting, and each turn strikes at their height. */
final class Rotor {

    static final Casts.Hold HOLD = new Casts.Hold(0f, Rotor::tick, p -> end(p, "key"));

    private static final class Spin {
        ServerLevel level;
        Vec3 way;
        double speed;
        int ticks, hits;
    }

    private static final Transient<Spin> HELD = Transient.create();

    private Rotor() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p))
            return Casts.refuse(p, "move_barred");
        if (p.onGround() || p.isInWater())
            return Casts.refuse(p, "rotor_ground");
        Spin s = new Spin();
        s.level = p.serverLevel();
        s.way = Moves.way(p);
        s.speed = Moves.speed(p);
        HELD.put(p.getUUID(), s);
        Feedback.LOGGER.info("[rotor] {} whirls up", p.getScoreboardName());
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Spin s = HELD.get(p.getUUID());
        if (s == null)
            return false;
        if (Moves.barred(p) || p.serverLevel() != s.level || p.onGround() || p.isInWater() || !Features.has(p, "broad_blade")) {
            end(p, "broken off");
            return false;
        }
        s.way = Moves.steer(s.way, p, MoveTuning.ROTOR_TURN_RATE);
        s.speed = s.speed > MoveTuning.ROTOR_DRIFT ? Math.max(MoveTuning.ROTOR_DRIFT, s.speed * MoveTuning.ROTOR_KEEP)
                : Math.min(MoveTuning.ROTOR_DRIFT, s.speed + 0.02);
        Moves.go(p, new Vec3(s.way.x * s.speed, Math.max(-MoveTuning.ROTOR_SINK, p.getKnownMovement().y - 0.08), s.way.z * s.speed));
        if (s.ticks++ % MoveTuning.ROTOR_TURN == 0) {
            CastFx.clip(p, "two_handed_spin", CastFx.TWO, MoveTuning.ROTOR_TURN, MoveTuning.ROTOR_TURN / 2f);
            Vec3 middle = p.position().add(0, p.getBbHeight() / 2, 0);
            CastFx.spin(p, CastFx.STEEL, (float) MoveTuning.ROTOR_REACH, MoveTuning.ROTOR_TURN);
            CastFx.sound(s.level, middle, FSounds.CAST_WHIRL.get(), 0.8f, 1.1f);
            for (LivingEntity e : Casts.near(p, middle, MoveTuning.ROTOR_REACH))
                if (Math.abs(e.getBoundingBox().getCenter().y - middle.y) <= Math.max(MoveTuning.ROTOR_BAND, e.getBbHeight() / 2)
                        && p.hasLineOfSight(e) && Casts.commit(p, e, Casts.blow(p) * MoveTuning.ROTOR_SHARE))
                    s.hits++;
        }
        return true;
    }

    private static void end(ServerPlayer p, String why) {
        Spin s = HELD.get(p.getUUID());
        if (s == null)
            return;
        HELD.remove(p.getUUID());
        Feedback.LOGGER.info("[rotor] {} stops: {}, {} hits", p.getScoreboardName(), why, s.hits);
    }
}

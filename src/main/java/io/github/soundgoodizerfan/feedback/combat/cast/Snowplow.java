// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.grab.GrabTuning;
import io.github.soundgoodizerfan.feedback.combat.kick.Launches;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Snowplow: on a {@link ShieldSurf}, the shield's nose comes up and whoever the ride meets is carried in front of it instead of thrown aside. They
 * fly off ahead when the ride or the plow ends. {@link FCombat#PLOW} is synced for the tilt of the shield.
 */
final class Snowplow {

    private record Rider(LivingEntity body, int since) {
    }

    private static final class Plow {
        final List<Rider> riders = new ArrayList<>();
        int ticks, left;
        double speed;
    }

    private static final Transient<Plow> PLOWS = Transient.create();

    private Snowplow() {
    }

    static boolean act(ServerPlayer p) {
        if (p.getData(FCombat.SURF) == 0)
            return Casts.refuse(p, SkillKey.SNOWPLOW);
        Plow w = new Plow();
        w.left = Casts.span(p, BareTuning.PLOW_TICKS);
        PLOWS.put(p.getUUID(), w);
        p.setData(FCombat.PLOW, true);
        ShieldSurf.forget(p);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.PARRY_RAISE.get(), 1f, 0.7f);
        return true;
    }

    /** {@code e} has been met on the ride. @return whether the plow took it */
    static boolean takes(ServerPlayer p, LivingEntity e) {
        Plow w = PLOWS.size() == 0 ? null : PLOWS.get(p.getUUID());
        if (w == null || w.riders.size() >= BareTuning.PLOW_BODIES || e.isPassenger() || e.isVehicle())
            return false;
        w.riders.add(new Rider(e, w.ticks));
        StateMoves.land(p, SkillKey.SNOWPLOW, e);
        CastFx.sound(p.serverLevel(), e.position(), FSounds.CAST_PUNCH.get(), 0.8f, 0.9f);
        return true;
    }

    /** One tick of the ride going {@code way} at {@code speed}: everyone aboard is kept in front. */
    static void tick(ServerPlayer p, Vec3 way, double speed) {
        Plow w = PLOWS.size() == 0 ? null : PLOWS.get(p.getUUID());
        if (w == null)
            return;
        w.speed = speed;
        if (++w.ticks >= w.left) {
            end(p, way);
            return;
        }
        Vec3 aside = new Vec3(-way.z, 0, way.x);
        for (int i = w.riders.size() - 1; i >= 0; i--) {
            Rider r = w.riders.get(i);
            LivingEntity e = r.body();
            double off = (i & 1) == 0 ? i == 0 ? 0 : BareTuning.PLOW_APART : -BareTuning.PLOW_APART;
            double ahead = BareTuning.PLOW_AHEAD + e.getBbWidth() / 2 + (i == 3 ? BareTuning.PLOW_APART : 0);
            Vec3 gap = p.position().add(way.scale(ahead)).add(aside.scale(i == 3 ? 0 : off)).subtract(e.position());
            boolean slipped = e instanceof Player && w.ticks - r.since() >= GrabTuning.PLAYER_TICKS;
            if (!e.isAlive() || e.level() != p.level() || Unmoved.on(e) || slipped || gap.length() > BareTuning.PLOW_LOST + speed) {
                w.riders.remove(i);
                continue;
            }
            Casts.fling(e, way.x * speed + gap.x * BareTuning.PLOW_PULL, Math.min(0.42, e.getDeltaMovement().y + Math.max(0, gap.y) * 0.3), way.z * speed + gap.z * BareTuning.PLOW_PULL);
            e.resetFallDistance();
            CombatTicker.hold(e, 2, ParryTuning.STAGGER_SLOW);
        }
        if (w.ticks % 5 == 0)
            CastFx.debris(p.serverLevel(), p.position().add(way), 3, 0.3);
    }

    /** The nose comes down and everyone aboard flies off ahead; with the rider dead or gone they are only let go. */
    static void end(ServerPlayer p, Vec3 way) {
        if (p.getData(FCombat.PLOW))
            p.setData(FCombat.PLOW, false);
        Plow w = PLOWS.size() == 0 ? null : PLOWS.get(p.getUUID());
        if (w == null)
            return;
        PLOWS.remove(p.getUUID());
        if (!p.isAlive() || p.hasDisconnected() || w.riders.isEmpty())
            return;
        double v = Math.max(BareTuning.PLOW_OFF_LEAST, w.speed * BareTuning.PLOW_OFF);
        for (Rider r : w.riders) {
            LivingEntity e = r.body();
            if (!e.isAlive() || e.level() != p.level())
                continue;
            Casts.fling(e, way.x * v, BareTuning.PLOW_UP, way.z * v);
            e.setOnGround(false);
            Launches.launchThrown(p, e, true);
        }
        CastFx.pulse(p.serverLevel(), p.position().add(way).add(0, 0.8, 0), way, CastFx.STEEL, 1.8f, 8);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.7f);
        Feedback.LOGGER.info("[plow] {} lets {} go at {}", p.getScoreboardName(), w.riders.size(), v);
    }
}

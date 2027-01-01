// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/**
 * Meteor: a dive under thrust on a body you marked, from well above it: the further you fall the harder it lands. A miss leaves you the fall the
 * ground gives, halved. The mark stays unless an Exploit was waiting on the blow.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Meteor {

    private static final class Dive {
        final LivingEntity body;
        final double from;
        final long since;
        final float power;
        /** The thrust has stopped driving: only the fall is left. */
        boolean missed;

        Dive(ServerPlayer p, LivingEntity body) {
            this.body = body;
            from = p.getY();
            since = p.level().getGameTime();
            power = Casts.power(p);
        }
    }

    private static final Transient<Dive> DIVES = Transient.create(200);

    private Meteor() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = Weakness.look(p);
        if (t == null || !Weakness.marked(p, t.getUUID()) || t instanceof net.minecraft.world.entity.player.Player other && !p.canHarmPlayer(other))
            return Casts.refuse(p, "no_marks");
        if (p.onGround() || p.getY() - t.getY() < FightTuning.METEOR_HEIGHT)
            return Casts.refuse(p, "meteor");
        if (!SuitServer.live(p) || !SuitServer.burns(p))
            return Casts.refuse(p, "thrust");
        Dive d = new Dive(p, t);
        DIVES.put(p.getUUID(), d);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.6f);
        run(p, d);
        return true;
    }

    private static void run(ServerPlayer p, Dive d) {
        if (DIVES.get(p.getUUID()) != d)
            return;
        LivingEntity t = d.body;
        if (p.isRemoved() || t.level() != p.level() || p.isPassenger()) {
            DIVES.remove(p.getUUID());
            return;
        }
        if (p.onGround() || p.isInWater()) {
            if (t.isAlive() && close(p, t))
                strike(p, d);
            DIVES.remove(p.getUUID());
            return;
        }
        if (!d.missed && t.isAlive() && close(p, t)) {
            strike(p, d);
            DIVES.remove(p.getUUID());
            return;
        }
        // past it, out of time or out of thrust: it is a fall from here
        if (!d.missed && (!t.isAlive() || p.getY() < t.getY() - 1 || p.level().getGameTime() - d.since > FightTuning.METEOR_TICKS
                || SuitServer.lift(p) <= 0f))
            d.missed = true;
        if (!d.missed) {
            p.setDeltaMovement(t.getBoundingBox().getCenter().subtract(p.position()).normalize().scale(FightTuning.METEOR_SPEED));
            p.hurtMarked = true;
            CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.6, 0), CastFx.EMBER, 0.2f, 5);
        }
        Casts.later(p, 1, () -> run(p, d));
    }

    private static boolean close(ServerPlayer p, LivingEntity t) {
        return p.getBoundingBox().inflate(1).intersects(t.getBoundingBox());
    }

    private static void strike(ServerPlayer p, Dive d) {
        LivingEntity t = d.body;
        double fallen = Math.max(0, d.from - p.getY());
        float damage = Casts.blow(p) + (float) fallen * FightTuning.METEOR_PER_BLOCK * d.power;
        p.fallDistance = 0f;
        p.setDeltaMovement(0, 0.3, 0);
        p.hurtMarked = true;
        if (Casts.commit(p, t, damage)) {
            if (Casts.stagger(p, t, new Work(damage * ParryTuning.WORK_PER_DAMAGE)))
                StateMoves.land(p, SkillKey.METEOR, t);
        }
        CastFx.smash(p.serverLevel(), t.position().add(0, 0.1, 0), 750, fallen > 8);
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_SLAM.get(), 1f, 0.8f);
        Feedback.LOGGER.info("[meteor] {} lands on {} from {} blocks", p.getScoreboardName(), t.getScoreboardName(),
                String.format("%.1f", fallen));
    }

    /** The ground arrives before the next tick of the dive: on the body it is a hit, off it the fall is halved. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFall(LivingFallEvent event) {
        if (DIVES.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Dive d = DIVES.get(p.getUUID());
        if (d == null)
            return;
        DIVES.remove(p.getUUID());
        if (d.body.isAlive() && d.body.level() == p.level() && close(p, d.body)) {
            event.setCanceled(true);
            Casts.later(p, 1, () -> strike(p, d));
        } else
            event.setDamageMultiplier(event.getDamageMultiplier() * FightTuning.METEOR_MISS);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.hazard.Hazards;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.suit.PumpDrive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Heat Sink: while it is on, whatever would burn the fighter heats the suit's coolant. A second press lets it all go as a scalding cone, which
 * spares nobody; so does a full sink, the end of its time, or a suit that gives out.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class HeatSink {

    private static final class Sink {
        final long until;
        final float full;
        /** The hurt held, the Tu of it still in the suit, and how far over the air the suit last was. */
        float held, tu, over;
        /** The last burn taken whole and when: burns come every tick, and a body is hurt by one in ten. */
        float last;
        long lastAt = -20;

        Sink(long until, float full) {
            this.until = until;
            this.full = full;
        }
    }

    private static final Transient<Sink> SINKS = Transient.create();
    /** Ticks a burn covers, as a body's own moment of grace does. */
    private static final int GRACE = 10;

    private HeatSink() {
    }

    static boolean on(ServerPlayer p) {
        return SINKS.get(p.getUUID()) != null;
    }

    static boolean act(ServerPlayer p) {
        if (on(p)) {
            blast(p);
            return true;
        }
        PumpDrive d = Pumps.drive(p, SkillKey.HEAT_SINK);
        if (d == null)
            return false;
        d.run(p, PumpTuning.SINK_EU);
        SINKS.put(p.getUUID(), new Sink(p.level().getGameTime() + PumpTuning.SINK_TICKS, PumpTuning.SINK_FULL * d.power() * Casts.power(p)));
        CastFx.pulse(p.serverLevel(), p.position().add(0, 1, 0), Vec3.ZERO, CastFx.ICE, 1.4f, 10);
        CastFx.sound(p.serverLevel(), p.position(), SoundEvents.BEACON_ACTIVATE, 0.7f, 1.6f);
        return true;
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypeTags.IS_FIRE) || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Sink s = SINKS.get(p.getUUID());
        if (s == null)
            return;
        event.setCanceled(true);
        long now = p.level().getGameTime();
        boolean fresh = now - s.lastAt >= GRACE;
        float more = fresh ? event.getAmount() : Math.max(0f, event.getAmount() - s.last);
        if (more <= 0f)
            return;
        if (fresh)
            s.lastAt = now;
        s.last = event.getAmount();
        s.held += more;
        float tu = more * PumpTuning.SINK_TU;
        s.tu += tu;
        PumpDrive.store(p, new Tu(tu));
        s.over += tu;
        CastFx.gather(p.serverLevel(), p.position().add(0, 1, 0), CastFx.EMBER, 1f, 8);
        CastFx.sound(p.serverLevel(), p.position(), SoundEvents.FIRE_EXTINGUISH, 0.35f, 1.3f + 0.5f * Math.min(1f, s.held / s.full));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (SINKS.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Sink s = SINKS.get(p.getUUID());
        if (s == null)
            return;
        PumpDrive d = PumpDrive.of(p);
        if (d == null || s.held >= s.full || p.level().getGameTime() >= s.until) {
            blast(p);
            return;
        }
        // what the suit has lost to the air since is no longer there to let go
        float over = PumpDrive.over(p).value();
        if (over < s.over)
            s.tu *= over / s.over;
        s.over = over;
        d.run(p, PumpTuning.SINK_TICK_EU);
        if (p.tickCount % 5 == 0)
            p.serverLevel().sendParticles(s.held >= PumpTuning.SINK_LEAST ? ParticleTypes.SMOKE : ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1.2, p.getZ(), 2, 0.3, 0.3, 0.3, 0.01);
    }

    /** All it holds goes out ahead. */
    private static void blast(ServerPlayer p) {
        Sink s = SINKS.get(p.getUUID());
        SINKS.remove(p.getUUID());
        ServerLevel lv = p.serverLevel();
        if (s.held < PumpTuning.SINK_LEAST) {
            CastFx.sound(lv, p.position(), SoundEvents.BEACON_DEACTIVATE, 0.5f, 1.6f);
            return;
        }
        PumpDrive.release(p, new Tu(s.tu));
        Vec3 eye = p.getEyePosition().add(0, -0.3, 0), look = p.getLookAngle();
        float hurt = Math.min(s.held, s.full) * PumpTuning.SINK_OUT;
        int hit = 0;
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(PumpTuning.SINK_REACH),
                e -> e != p && e.isAlive() && !e.isSpectator())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > PumpTuning.SINK_REACH + e.getBbWidth() / 2 || to.normalize().dot(look) < PumpTuning.SINK_WIDE || !p.hasLineOfSight(e))
                continue;
            e.invulnerableTime = 0;
            if (e.hurt(Hazards.source(lv, Hazards.SCALD, p), hurt)) {
                StateMoves.land(p, SkillKey.HEAT_SINK, e);
                hit++;
            }
        }
        for (int i = 0; i < 60; i++) {
            Vec3 d = look.add((lv.random.nextDouble() - 0.5) * 1.1, (lv.random.nextDouble() - 0.5) * 0.8, (lv.random.nextDouble() - 0.5) * 1.1).normalize();
            lv.sendParticles(i % 4 == 0 ? ParticleTypes.FLAME : ParticleTypes.CLOUD, eye.x + look.x * 0.6, eye.y + look.y * 0.6, eye.z + look.z * 0.6, 0, d.x, d.y, d.z, 0.25 + lv.random.nextDouble() * 0.35);
        }
        CastFx.sound(lv, eye, SoundEvents.FIRE_EXTINGUISH, 1f, 0.6f);
        CastFx.sound(lv, eye, SoundEvents.FIRECHARGE_USE, 0.8f, 0.8f);
        Feedback.LOGGER.info("[sink] {}: held {} of {}, {} Tu, {} hurt on {}", p.getScoreboardName(), s.held, s.full, s.tu, hurt, hit);
    }
}

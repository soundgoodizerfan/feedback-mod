// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.core.unit.Work;

import io.github.soundgoodizerfan.feedback.core.FTuning;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.grab.GrabTuning;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Bowling, the throw's upgrade: the thrown body is the ball, knocking over what it hits. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Bowling {

    private Bowling() {
    }

    /** {@code power} is the throw's own ({@link Casts#power}), which is over by the time the ball strikes. */
    private record Ball(UUID body, long until, float power, Set<Integer> hit) {
    }

    private static final io.github.soundgoodizerfan.feedback.core.Transient<Ball> BALLS = io.github.soundgoodizerfan.feedback.core.Transient.create();

    /** Throw upgrade: a thrown body strikes what it meets, staggering each by its mass; it takes the knocks too. */
    public static void launch(ServerPlayer p, LivingEntity body) {
        BALLS.put(p.getUUID(), new Ball(body.getUUID(), p.level().getGameTime() + 40, Casts.power(p), new HashSet<>()));
        CastFx.sound(p.serverLevel(), p.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.6f);
    }

    /** Everyone the ball came within reach of over the last tick: a fast one covers more than its own reach. */
    private static Set<LivingEntity> passed(ServerPlayer p, LivingEntity body) {
        Vec3 now = body.getBoundingBox().getCenter(), step = body.position().subtract(body.xOld, body.yOld, body.zOld);
        Set<LivingEntity> out = new java.util.LinkedHashSet<>();
        int parts = Mth.clamp((int) Math.ceil(step.length()), 1, 8);
        for (int i = parts - 1; i >= 0; i--)
            out.addAll(near(p, now.subtract(step.scale((double) i / parts)), 1.3));
        return out;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || BALLS.get(p.getUUID()) == null)
            return;
        Ball b = BALLS.get(p.getUUID());
        ServerLevel lv = p.serverLevel();
        if (!(lv.getEntity(b.body()) instanceof LivingEntity body) || !body.isAlive() || p.level().getGameTime() >= b.until()
                || body.onGround() && p.level().getGameTime() > b.until() - 37) {
            BALLS.remove(p.getUUID());
            return;
        }
        float mass = BodyMass.of(body) + BodyMass.worn(body);
        for (LivingEntity e : passed(p, body)) {
            if (e == body || !b.hit().add(e.getId()))
                continue;
            if (e instanceof ServerPlayer catcher && Catching.take(catcher, body)) {
                BALLS.remove(p.getUUID());
                return;
            }
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), 4f * b.power());
            body.hurt(p.damageSources().playerAttack(p), 2f);
            if (body.isOnFire())
                e.igniteForSeconds(GrabTuning.LIGHT_SECONDS);
            if (stagger(p, e, new Work(mass * FTuning.GRAVITY_BLOCKS_PER_S2 * 1.5f * b.power())))
                StateMoves.land(p, "bowling", e);
            Vec3 c = e.getBoundingBox().getCenter();
            lv.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 14, 0.3, 0.3, 0.3, 0.4);
            CastFx.sound(lv, c, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.7f);
        }
        Vec3 c = body.getBoundingBox().getCenter();
        lv.sendParticles(CastFx.dust(CastFx.STEEL, 0.9f), c.x, c.y, c.z, 3, 0.2, 0.2, 0.2, 0);
    }
}

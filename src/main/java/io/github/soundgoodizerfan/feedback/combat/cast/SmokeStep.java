// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Smoke Step: the roll kicks up dust or snow from the ground you stand on, a small blinding puff that mobs lose you in. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class SmokeStep {

    private SmokeStep() {
    }

    private record Cloud(UUID owner, ServerLevel level, Vec3 at, double radius, long until, BlockState ground) {
    }

    private static final List<Cloud> CLOUDS = new ArrayList<>();

    /** Ground this soft or softer (destroy speed) throws a full cloud; harder ground kicks up only a fraction of it. */
    private static final float LOOSE_HARDNESS = 0.7f;
    /** A body this near (squared) still has hold of you. */
    private static final double ELBOW_SQR = 2.25;

    /** The roll that swallowed a blow kicks a puff off the ground you stand on (one a roll); loose ground (sand, dirt, snow) throws more. */
    static void puff(ServerPlayer p) {
        BlockState ground = p.level().getBlockState(p.blockPosition().below());
        long now = p.level().getGameTime();
        if (ground.isAir() || CLOUDS.stream().anyMatch(c -> c.owner().equals(p.getUUID()) && c.at().distanceToSqr(p.position()) < 4))
            return;
        float loose = ground.getDestroySpeed(p.level(), p.blockPosition().below()) <= LOOSE_HARDNESS ? CastTuning.LOOSE_RADIUS : CastTuning.HARD_SHARE;
        double radius = CastTuning.CLOUD_RADIUS * loose;
        Cloud c = new Cloud(p.getUUID(), p.serverLevel(), p.position().add(0, 0.5, 0), radius, now + CastTuning.CLOUD_TICKS, ground);
        CLOUDS.add(c);
        c.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), c.at().x, c.at().y, c.at().z,
                (int) (30 * radius), c.radius() * 0.4, 0.3, c.radius() * 0.4, 0.05);
        CastFx.pulse(c.level(), c.at(), Vec3.ZERO, CastFx.SHADOW, (float) radius, 8);
        CastFx.sound(c.level(), c.at(), FSounds.CAST_VEIL.get(), 1f, 1f);
    }

    /** Drives the clouds {@code from} picks along by {@code by}. */
    static void blow(ServerLevel level, java.util.function.Predicate<Vec3> from, Vec3 by) {
        CLOUDS.replaceAll(c -> c.level() == level && from.test(c.at())
                ? new Cloud(c.owner(), c.level(), c.at().add(by), c.radius(), c.until(), c.ground()) : c);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (CLOUDS.isEmpty())
            return;
        for (Iterator<Cloud> it = CLOUDS.iterator(); it.hasNext(); ) {
            Cloud c = it.next();
            if (c.level().getGameTime() >= c.until()) {
                it.remove();
                continue;
            }
            if (c.level().getGameTime() % 2 == 0) // a billow of the ground's own dust, thinning as it runs down
                c.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, c.ground()), c.at().x, c.at().y + 0.5, c.at().z, 4, c.radius() * 0.35, 0.5, c.radius() * 0.35, 0.01);
            if (!(c.level().getPlayerByUUID(c.owner()) instanceof ServerPlayer owner))
                continue;
            for (Mob m : c.level().getEntitiesOfClass(Mob.class, new AABB(c.at(), c.at()).inflate(c.radius()), Mob::isAlive))
                if (m.getTarget() == owner && m.distanceToSqr(owner) > ELBOW_SQR) {
                    Evade.lose(m, owner, (int) (c.until() - c.level().getGameTime()));
                    m.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false)); // dust in the eyes
                    Disorder.note(owner, m, Disorder.Kind.BLINDED);
                }
        }
    }
}

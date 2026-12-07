// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.hazard;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.darkcell.MobFacts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * A ball of space with no air to breathe or burn: filled with inert gas, or emptied. Inside, flames go out, what breathes runs out of
 * air, and a vessel standing in it runs its airless rows; an emptied one also hurts what is in it. In memory only, like {@link FumeCloud}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Shroud {

    private record Ball(Vec3 at, float radius, long until, boolean vacuum, Predicate<LivingEntity> reaches) {
    }

    /** How often a ball acts, in ticks. */
    private static final int INTERVAL = 10;

    private static final Map<Level, List<Ball>> BALLS = new WeakHashMap<>();

    private Shroud() {
    }

    /** @param reaches who the caster may do this to */
    public static void raise(ServerLevel level, Vec3 at, float radius, int ticks, boolean vacuum, Predicate<LivingEntity> reaches) {
        BALLS.computeIfAbsent(level, l -> new ArrayList<>()).add(new Ball(at, radius, level.getGameTime() + ticks, vacuum, reaches));
    }

    public static boolean covers(Level level, BlockPos pos) {
        List<Ball> balls = BALLS.get(level);
        if (balls == null)
            return false;
        for (Ball ball : balls)
            if (ball.until > level.getGameTime() && ball.at.distanceToSqr(Vec3.atCenterOf(pos)) <= ball.radius * ball.radius)
                return true;
        return false;
    }

    /** Whether {@code who} has its head in a ball that may take its air. */
    public static boolean chokes(LivingEntity who) {
        if (io.github.soundgoodizerfan.feedback.suit.Seal.sealed(who))
            return false;
        List<Ball> balls = BALLS.get(who.level());
        if (balls == null)
            return false;
        for (Ball ball : balls)
            if (ball.until > who.level().getGameTime() && ball.at.distanceToSqr(who.getEyePosition()) <= ball.radius * ball.radius
                    && ball.reaches.test(who))
                return true;
        return false;
    }

    /** Mobs here; a player's breath, with its gear and cabins, is {@code space/Breath}'s. */
    @SubscribeEvent
    public static void onBreathe(LivingBreatheEvent event) {
        LivingEntity who = event.getEntity();
        if (!(who instanceof Player) && !who.level().isClientSide && !who.getType().is(MobFacts.NON_BREATHERS) && !who.canBreatheUnderwater()
                && chokes(who))
            event.setCanBreathe(false);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % INTERVAL != 0)
            return;
        List<Ball> balls = BALLS.get(level);
        if (balls == null)
            return;
        balls.removeIf(b -> b.until <= level.getGameTime());
        for (Ball ball : balls) {
            level.sendParticles(ball.vacuum ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.CLOUD, ball.at.x, ball.at.y, ball.at.z, 8,
                    ball.radius * 0.4, ball.radius * 0.4, ball.radius * 0.4, 0.0);
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(ball.at.subtract(ball.radius, ball.radius, ball.radius)),
                    BlockPos.containing(ball.at.add(ball.radius, ball.radius, ball.radius))))
                if (level.getBlockState(pos).is(BlockTags.FIRE) && covers(level, pos))
                    level.removeBlock(pos.immutable(), false);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(ball.at, ball.at).inflate(ball.radius))) {
                if (victim.position().add(0, victim.getBbHeight() / 2, 0).distanceTo(ball.at) > ball.radius || !ball.reaches.test(victim)
                        || victim instanceof Player player && (player.isCreative() || player.isSpectator()))
                    continue;
                victim.clearFire();
                if (ball.vacuum)
                    victim.hurt(level.damageSources().drown(), 1f);
            }
        }
    }
}

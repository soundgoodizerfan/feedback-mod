// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.core.HandlessBreak;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Burrow: under soft ground for a moment, unseen and out of reach of blows, moving where the fighter looks, then up under a body. The body
 * stays in free space the whole way, hidden and guarded, so they always come up in a free place and no block is touched.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Burrow {

    private static final class Dig {
        ServerLevel level;
        int ticks;
    }

    private static final Transient<Dig> UNDER = Transient.create();

    private Burrow() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p) || p.isInWater())
            return Casts.refuse(p, "move_barred");
        BlockPos ground = soft(p, p.position());
        if (!p.onGround() || ground == null)
            return Casts.refuse(p, "burrow_ground");
        if (!may(p, ground))
            return Casts.refuse(p, "burrow_claim");
        Dig d = new Dig();
        d.level = p.serverLevel();
        p.stopUsingItem();
        UNDER.put(p.getUUID(), d);
        hide(p);
        churn(p, 40);
        CastFx.sound(d.level, p.position(), SoundEvents.ROOTED_DIRT_BREAK, 1f, 0.7f);
        Feedback.LOGGER.info("[burrow] {} goes under at {}", p.getScoreboardName(), ground.toShortString());
        return true;
    }

    /** The soft ground right under {@code at}, or null where it is stone, something built, or air a block deep. */
    @Nullable
    private static BlockPos soft(ServerPlayer p, Vec3 at) {
        for (double down : new double[] {-0.05, 0.2, 1.1}) {
            BlockPos pos = BlockPos.containing(at.x, at.y - down, at.z);
            BlockState s = p.level().getBlockState(pos);
            if (s.getCollisionShape(p.level(), pos).isEmpty() && !s.is(BlockTags.MINEABLE_WITH_SHOVEL))
                continue;
            return s.is(BlockTags.MINEABLE_WITH_SHOVEL) ? pos : null;
        }
        return null;
    }

    private static boolean may(ServerPlayer p, BlockPos at) {
        return p.mayBuild() && p.serverLevel().mayInteract(p, at) && HandlessBreak.allowed(p.serverLevel(), p, List.of(at));
    }

    private static void hide(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 3, 0, false, false));
        CastFx.under(p, 4);
        if (p.tickCount % 5 == 0)
            for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() == p))
                Evade.lose(m, p, 20);
    }

    private static void churn(ServerPlayer p, int n) {
        BlockPos at = soft(p, p.position());
        if (at != null)
            p.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, p.level().getBlockState(at)),
                    p.getX(), p.getY() + 0.1, p.getZ(), n, 0.35, 0.08, 0.35, 0.15);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (UNDER.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Dig d = UNDER.get(p.getUUID());
        if (d == null)
            return;
        if (p.serverLevel() != d.level || Moves.barred(p) || p.isInWater() || !Features.has(p, "drill")) {
            UNDER.remove(p.getUUID());
            return;
        }
        Vec3 way = Moves.look(p), ahead = p.position().add(way.scale(0.7));
        BlockPos next = soft(p, ahead);
        // a block of soft ground ahead is gone up; anything else in the way ends it
        boolean step = next != null && next.getY() >= p.getBlockY() && d.level.noCollision(p, p.getBoundingBox().move(way.scale(0.5)).move(0, 1.05, 0));
        boolean walled = !d.level.noCollision(p, p.getBoundingBox().move(way.scale(0.4)).move(0, 0.1, 0));
        if (++d.ticks >= MoveTuning.BURROW_TICKS || next == null || walled && !step || d.ticks % 4 == 0 && !may(p, next)) {
            surface(p, d);
            return;
        }
        Moves.go(p, new Vec3(way.x * MoveTuning.BURROW_SPEED, walled ? 0.45 : p.onGround() ? -0.1 : -0.3, way.z * MoveTuning.BURROW_SPEED));
        hide(p);
        churn(p, 6);
        if (d.ticks % 6 == 0)
            CastFx.sound(d.level, p.position(), SoundEvents.GRAVEL_BREAK, 0.7f, 0.6f);
    }

    private static void surface(ServerPlayer p, Dig d) {
        UNDER.remove(p.getUUID());
        LivingEntity under = Casts.near(p, p.position(), MoveTuning.BURROW_SEEK).stream().filter(e -> free(p, e.position()))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
        if (under != null)
            p.teleportTo(under.getX(), under.getY(), under.getZ());
        Vec3 at = p.position();
        Moves.go(p, Vec3.ZERO);
        for (LivingEntity e : Casts.near(p, at.add(0, 0.8, 0), MoveTuning.BURROW_ABOVE)) {
            Casts.commit(p, e, Casts.blow(p) * MoveTuning.BURROW_SHARE);
            Casts.fling(e, 0, MoveTuning.BURROW_THROW, 0);
        }
        churn(p, 60);
        CastFx.sound(d.level, at, SoundEvents.ROOTED_DIRT_BREAK, 1f, 1.2f);
        CastFx.pulse(d.level, at.add(0, 0.1, 0), Vec3.ZERO, CastFx.STEEL, (float) MoveTuning.BURROW_ABOVE, 8);
        Feedback.LOGGER.info("[burrow] {} comes up after {} ticks{}", p.getScoreboardName(), d.ticks,
                under == null ? "" : " under " + under.getName().getString());
    }

    /** Whether {@code p} can come up at {@code at}: on soft ground they may dig, with room for them. */
    private static boolean free(ServerPlayer p, Vec3 at) {
        BlockPos ground = soft(p, at);
        return ground != null && at.y - ground.getY() < 1.5 && may(p, ground)
                && p.level().noCollision(p, p.getBoundingBox().move(at.subtract(p.position())));
    }

    /** Whether {@code e} is under the ground, out of reach, and so can strike, shoot, cast and use nothing. */
    public static boolean under(net.minecraft.world.entity.Entity e) {
        return UNDER.size() > 0 && e instanceof ServerPlayer && UNDER.get(e.getUUID()) != null;
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (under(event.getEntity()) && (event.getSource().getEntity() != null || event.getSource().is(DamageTypeTags.IS_EXPLOSION)))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (under(event.getEntity()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseOn(PlayerInteractEvent.EntityInteract event) {
        if (under(event.getEntity()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStrike(AttackEntityEvent event) {
        if (under(event.getEntity()))
            event.setCanceled(true);
    }
}

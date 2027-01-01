// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.potion.PotionSpray;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.DoserDrive;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;

/** Cloud: a bottle blown out as a cone of vapor, which hangs and drifts on the way it was blown, and doses whoever is in it, the fighter as well. One a fighter. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class VaporCloud {

    private record Cone(ServerLevel level, Vec3 from, Vec3 look, double length, FluidStack fluid, long since) {
    }

    private static final Map<UUID, Cone> CONES = new HashMap<>();

    private VaporCloud() {
    }

    static boolean act(ServerPlayer p) {
        if (!Dosers.ready(p, SkillKey.CLOUD) || !Dosers.stocked(p) || !DoserDrive.run(p, DoserTuning.BOTTLE_EU))
            return false;
        FluidStack bottle = Vials.whole(p);
        ServerLevel lv = p.serverLevel();
        Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(0, -0.3, 0);
        double reach = Casts.reach(p, DoserTuning.CLOUD_LENGTH);
        HitResult wall = lv.clip(new ClipContext(from, from.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Cone c = new Cone(lv, from, look, Math.max(1, wall.getLocation().distanceTo(from)), bottle, lv.getGameTime());
        CONES.put(p.getUUID(), c);
        PotionSpray.landing(lv, p, from.add(look.scale(c.length() * 0.7)), bottle, bottle.getAmount());
        int rgb = PotionSpray.colour(bottle);
        CastFx.crack(lv, from, look, rgb, (float) c.length(), 8);
        for (int i = 0; i < 4; i++)
            show(c, c.from(), 1);
        CastFx.sound(lv, from, FSounds.CAST_VEIL.get(), 1f, 1.3f);
        return true;
    }

    /** Drives the cones whose middle {@code from} picks along by {@code by}. */
    static void blow(ServerLevel level, java.util.function.Predicate<Vec3> from, Vec3 by) {
        CONES.replaceAll((owner, c) -> c.level() == level && from.test(c.from().add(c.look().scale(c.length() / 2)))
                ? new Cone(c.level(), c.from().add(by), c.look(), c.length(), c.fluid(), c.since()) : c);
    }

    /** Vapor through the cone, which now starts at {@code from}. */
    private static void show(Cone c, Vec3 from, double thick) {
        var wisp = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | PotionSpray.colour(c.fluid()));
        for (double d = 1; d <= c.length(); d++) {
            Vec3 at = from.add(c.look().scale(d));
            double wide = d * 0.28;
            c.level().sendParticles(wisp, at.x, at.y, at.z, (int) Math.ceil((1 + d) * thick), wide, wide, wide, 0.0);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (CONES.isEmpty())
            return;
        CONES.entrySet().removeIf(en -> {
            Cone c = en.getValue();
            long age = c.level().getGameTime() - c.since();
            if (age >= DoserTuning.CLOUD_TICKS)
                return true;
            if (age % DoserTuning.CLOUD_EVERY == 0)
                dose(en.getKey(), c, c.from().add(c.look().scale(age * DoserTuning.CLOUD_DRIFT)));
            return false;
        });
    }

    private static void dose(UUID owner, Cone c, Vec3 from) {
        ServerLevel lv = c.level();
        var blower = lv.getPlayerByUUID(owner);
        int mb = c.fluid().getAmount() * DoserTuning.CLOUD_EVERY / DoserTuning.CLOUD_TICKS, n = 0;
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(from, from.add(c.look().scale(c.length()))).inflate(c.length() * 0.5), e -> e.isAlive() && !e.isSpectator())) {
            Vec3 at = e.getBoundingBox().getCenter(), to = at.subtract(from);
            double d = to.length();
            if (d > c.length() + e.getBbWidth() / 2 || d < 0.5 || to.scale(1 / d).dot(c.look()) < DoserTuning.CLOUD_WIDE
                    || lv.clip(new ClipContext(from, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() != HitResult.Type.MISS)
                continue;
            PotionSpray.body(lv, blower, e, c.fluid(), mb);
            n++;
        }
        show(c, from, 0.6);
        if (n > 0)
            Feedback.LOGGER.info("[cloud] {} mB to {}", mb, n);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        CONES.clear();
    }
}

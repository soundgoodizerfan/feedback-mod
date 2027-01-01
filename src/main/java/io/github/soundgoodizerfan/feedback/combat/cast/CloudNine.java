// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.potion.PotionSpray;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.DoserDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;

/** Cloud Nine: a bottle blown into a cloud that goes where you go, dosing whoever is in it, you and foes alike. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class CloudNine {

    private record Cloud(Level level, FluidStack fluid, long since) {
    }

    private static final Transient<Cloud> CLOUDS = Transient.create();

    private CloudNine() {
    }

    static boolean act(ServerPlayer p) {
        if (!Dosers.ready(p, SkillKey.CLOUD_NINE) || !Dosers.stocked(p) || !DoserDrive.run(p, DoserTuning.BOTTLE_EU))
            return false;
        FluidStack bottle = Vials.whole(p);
        CLOUDS.put(p.getUUID(), new Cloud(p.level(), bottle, p.level().getGameTime()));
        PotionSpray.landing(p.serverLevel(), p, p.position(), bottle, bottle.getAmount());
        Dosers.wisps(p, p.position().add(0, 1, 0), bottle, 120, TeamTuning.NINE_REACH / 2);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_VEIL.get(), 1f, 1.1f);
        Feedback.LOGGER.info("[cloud_nine] {} blows {} mB", p.getScoreboardName(), bottle.getAmount());
        return true;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (CLOUDS.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Cloud c = CLOUDS.get(p.getUUID());
        if (c == null)
            return;
        long age = p.level().getGameTime() - c.since();
        if (c.level() != p.level() || age >= TeamTuning.NINE_TICKS) {
            CLOUDS.remove(p.getUUID());
            return;
        }
        if (age % TeamTuning.NINE_EVERY != 0)
            return;
        Vec3 mid = p.position().add(0, 1, 0);
        int mb = Math.max(1, c.fluid().getAmount() * TeamTuning.NINE_EVERY / TeamTuning.NINE_TICKS);
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(TeamTuning.NINE_REACH),
                e -> e.isAlive() && !e.isSpectator())) {
            Vec3 at = e.getBoundingBox().getCenter();
            if (at.distanceTo(mid) <= TeamTuning.NINE_REACH
                    && p.level().clip(new ClipContext(mid, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS)
                PotionSpray.body(p.serverLevel(), p, e, c.fluid(), mb);
        }
        Dosers.wisps(p, mid, c.fluid(), 40, TeamTuning.NINE_REACH / 2);
    }
}

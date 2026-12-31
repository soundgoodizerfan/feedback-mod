// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Air Step: one burst of thrust in the air, the way the fighter is going, once until they land or a Rocket Uppercut lands. It holds the height, not the fall. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class AirStep {

    /** Who has stepped since they last stood on something. */
    private static final Set<UUID> STEPPED = new HashSet<>();

    private AirStep() {
    }

    static boolean act(ServerPlayer p) {
        if (p.onGround() || p.isInWater() || p.isInLava())
            return Casts.refuse(p, "air_step_ground");
        if (STEPPED.contains(p.getUUID()))
            return Casts.refuse(p, "air_step_again");
        if (!Exhaust.carries(p, SkillKey.AIR_STEP))
            return false;
        float lift = SuitServer.blast(p, DefenceTuning.AIR_STEP_BURN);
        if (lift <= 0f)
            return false;
        STEPPED.add(p.getUUID());
        // Going nowhere, it goes to the right of the look.
        Vec3 going = p.getKnownMovement().multiply(1, 0, 1);
        Vec3 way = going.length() < DefenceTuning.AIR_STEP_STILL ? Vec3.directionFromRotation(0f, p.getYRot() + 90f) : going.normalize();
        double speed = Mth.clamp(DefenceTuning.AIR_STEP_SPEED * lift * DefenceTuning.THRUST_BODY.value() / (BodyMass.of(p) + BodyMass.worn(p)),
                DefenceTuning.AIR_STEP_SPEED / 2, DefenceTuning.AIR_STEP_SPEED * 1.2);
        CastFx.ghost(p, CastFx.EMBER, 14);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.3, 0), CastFx.EMBER, 0.2f, DefenceTuning.AIR_STEP_TICKS + 4);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.4f);
        run(p, way, speed, DefenceTuning.AIR_STEP_TICKS);
        return true;
    }

    private static void run(ServerPlayer p, Vec3 way, double speed, int left) {
        if (Exhaust.broken(p) || p.horizontalCollision && left < DefenceTuning.AIR_STEP_TICKS)
            return;
        double v = left > 0 ? speed : speed * DefenceTuning.AIR_STEP_KEEP;
        p.setDeltaMovement(way.x * v, 0, way.z * v);
        p.hurtMarked = true;
        if (left > 0)
            Casts.later(p, 1, () -> run(p, way, speed, left - 1));
    }

    /** {@code p} has something to push off again. */
    static void again(ServerPlayer p) {
        STEPPED.remove(p.getUUID());
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!STEPPED.isEmpty() && event.getEntity() instanceof ServerPlayer p && (p.onGround() || p.isInWater() || p.isPassenger() || p.onClimbable()))
            again(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STEPPED.remove(event.getEntity().getUUID());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** An ally a cast has thrown takes no hurt from that flight's fall, whatever becomes of the thrower. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class TeamFlight {

    /** The tick each body was thrown. */
    private static final Transient<Long> UP = Transient.create(TeamTuning.FLIGHT_TICKS);

    private TeamFlight() {
    }

    static void fly(LivingEntity e) {
        UP.put(e.getUUID(), e.level().getGameTime());
        e.resetFallDistance();
    }

    /** Whether {@code e} is still in a thrown flight. */
    static boolean flying(LivingEntity e) {
        return UP.get(e.getUUID()) != null;
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (UP.size() > 0 && UP.get(event.getEntity().getUUID()) != null) {
            UP.remove(event.getEntity().getUUID());
            event.setCanceled(true);
        }
    }

    /** A flight that ends in water or on a ladder, with no fall, ends here. */
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (UP.size() == 0 || !(event.getEntity() instanceof LivingEntity e) || e.level().isClientSide)
            return;
        Long since = UP.get(e.getUUID());
        if (since != null && e.level().getGameTime() - since > 5 && (e.onGround() || e.isInWater() || e.onClimbable()))
            UP.remove(e.getUUID());
    }
}

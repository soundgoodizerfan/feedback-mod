// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import java.util.function.Consumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Goety's events, subscribed by class name so no Goety type is linked: a caster staggered by a parry or a kick cannot start or finish a
 * spell (Goety posts {@code StartMagicEvent} and {@code CastMagicEvent}, both cancellable {@code LivingEvent}s), and a player who has
 * become a lich keeps half the stamina bar they trained (their body no longer pays for stamina in hunger, so the bar is what it costs).
 * Casting itself costs no stamina: Goety's spells spend soul energy, and Feedback adds nothing to them.
 */
public final class GoetyHooks {

    private static final String HALVED_TAG = "feedback_lich_halved";

    private GoetyHooks() {
    }

    /** Called once from {@code Feedback} when Goety is loaded. */
    public static void init() {
        for (String name : new String[] { "StartMagicEvent", "CastMagicEvent" })
            try {
                @SuppressWarnings("unchecked")
                Class<LivingEvent> type = (Class<LivingEvent>) Class.forName("com.Polarice3.Goety.common.events.spell." + name);
                Consumer<LivingEvent> stagger = GoetyHooks::staggered;
                NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, type, stagger);
            } catch (ReflectiveOperationException | ClassCastException e) {
                Feedback.LOGGER.warn("Goety is present but {} could not be hooked: {}", name, e.toString());
            }
        NeoForge.EVENT_BUS.addListener(GoetyHooks::lichTick);
    }

    private static void staggered(LivingEvent event) {
        LivingEntity caster = event.getEntity();
        if (event instanceof ICancellableEvent cancellable && !caster.level().isClientSide && CombatState.of(caster).phase() == CombatPhase.STAGGER)
            cancellable.setCanceled(true);
    }

    private static void lichTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 7)
            return;
        var data = player.getPersistentData();
        if (data.getBoolean(HALVED_TAG) || !GoetyLink.isLich(player))
            return;
        CastState state = CastState.of(player);
        int half = Math.max(1, state.max() / 2);
        CastState.set(player, state.withTraining(half, 0f).withStamina(Math.min(state.stamina(), half)));
        io.github.soundgoodizerfan.feedback.combat.cast.Stamina.clampToMax(player);
        data.putBoolean(HALVED_TAG, true);
        Feedback.LOGGER.info("goety: {} became a lich; stamina bar {} -> {}", player.getGameProfile().getName(), state.max(), half);
    }
}

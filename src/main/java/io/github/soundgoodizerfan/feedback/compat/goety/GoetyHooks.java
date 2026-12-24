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

    private static Class<?> poiseType;
    private static java.lang.invoke.MethodHandle getPoise, setPoise;

    /** What Goety's poise grading gives a blow it cannot classify (any weapon outside its tags and classes). */
    private static final int GOETY_DEFAULT_POISE = 10;
    /** Poise a head as heavy as {@link ModularTuning#SMASH_REFERENCE_MU} adds over the default: a Goety hammer's 34 against 10. */
    private static final int HEAVY_HEAD_EXTRA_POISE = 24;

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
        NeoForge.EVENT_BUS.addListener(GoetyHooks::soulEater);
        try {
            poiseType = Class.forName("com.Polarice3.Goety.api.entities.IPoise");
            var l = java.lang.invoke.MethodHandles.publicLookup();
            getPoise = l.findVirtual(poiseType, "getPoise", java.lang.invoke.MethodType.methodType(int.class));
            setPoise = l.findVirtual(poiseType, "setPoise", java.lang.invoke.MethodType.methodType(void.class, int.class));
            NeoForge.EVENT_BUS.addListener(GoetyHooks::poise);
        } catch (ReflectiveOperationException e) {
            Feedback.LOGGER.warn("Goety is present but its poise could not be hooked: {}", e.toString());
        }
    }

    /** A modular weapon's Yield also reads as Goety's Soul Eater, level for level. Only a direct ask: listing queries stay as written. */
    private static void soulEater(net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent event) {
        var target = event.getTargetEnchant();
        if (target == null || !target.unwrapKey().map(k -> k.location().toString().equals("goety:soul_eater")).orElse(false))
            return;
        for (var a : io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.attunements(event.getStack()))
            if (a.kind().equals("fortune") && a.level() > 0)
                event.getEnchantments().upgrade(target, a.level());
    }

    private static void staggered(LivingEvent event) {
        LivingEntity caster = event.getEntity();
        if (event instanceof ICancellableEvent cancellable && !caster.level().isClientSide 
                && (CombatState.of(caster).phase() == CombatPhase.STAGGER || io.github.soundgoodizerfan.feedback.modular.attunement.QuellKinds.silenced(caster)))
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

    /**
     * Goety grades poise by item tag and class, so a Feedback weapon (one id for every build) always lands the default. The graded
     * amount comes from the head's mass instead: the default plus {@link #HEAVY_HEAD_EXTRA_POISE} scaled by the head against the
     * reference heavy head, never above Goety's own hammer. Only a blow in person with a modular weapon in the main hand.
     */
    private static void poise(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !poiseType.isInstance(target) || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || event.getSource().getDirectEntity() != attacker)
            return;
        var figures = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.figures(attacker.getMainHandItem());
        if (figures == null)
            return;
        float mass = figures.get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.HEAD_MASS);
        int extra = Math.round(HEAVY_HEAD_EXTRA_POISE * Math.min(1f, mass / io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.SMASH_REFERENCE_MU));
        if (extra <= 0)
            return;
        try {
            setPoise.invoke(target, (int) getPoise.invoke(target) + extra);
        } catch (Throwable t) {
            // a creature that will not take poise is left alone
        }
    }
}

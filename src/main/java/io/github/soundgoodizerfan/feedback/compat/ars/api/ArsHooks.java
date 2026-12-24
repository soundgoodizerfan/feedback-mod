// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.hollingsworth.arsnouveau.api.event.EffectResolveEvent;
import com.hollingsworth.arsnouveau.common.entity.LightningEntity;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectLightning;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectSmelt;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;

import io.github.soundgoodizerfan.feedback.core.hazard.Exposure;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;

import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Where Feedback takes an Ars effect over: its {@code EffectResolveEvent.Pre}, last in line so anything that forbids the effect has spoken.
 * Cancelling it skips only that effect; the rest of the spell resolves. A target with a spell-resolve listener (a Spell Receiver) is left
 * to Ars, which asks the listener after this event.
 */
final class ArsHooks {

    private ArsHooks() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, EffectResolveEvent.Pre.class, ArsHooks::resolve);
        NeoForge.EVENT_BUS.addListener(com.hollingsworth.arsnouveau.api.event.SpellCastEvent.class, event -> {
            if (!event.getEntity().level().isClientSide && io.github.soundgoodizerfan.feedback.modular.attunement.QuellKinds.silenced(event.getEntity()))
                event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(EffectResolveEvent.Post.class, ArsHooks::resolved);
        NeoForge.EVENT_BUS.addListener(EntityStruckByLightningEvent.class, ArsHooks::struck);
    }

    private static void resolved(EffectResolveEvent.Post event) {
        if (!event.world.isClientSide && event.resolveEffect == EffectLightning.INSTANCE)
            ArsWorkings.surge(new ArsInvert.Cast(event.world, event.shooter, event.rayTraceResult, event.spellStats, event.context, event.resolver));
    }

    /**
     * Ars's bolt takes wet feet and metal armor as a shock does. Ars sets the bolt's damage for each victim before posting this and puts
     * it back after the hit, so a raise here reaches this victim alone.
     */
    private static void struck(EntityStruckByLightningEvent event) {
        if (event.getLightning() instanceof LightningEntity bolt) {
            float exposure = Exposure.of(event.getEntity());
            if (exposure > 1f)
                bolt.setDamage(bolt.getDamage() * exposure);
        }
    }

    private static void resolve(EffectResolveEvent.Pre event) {
        if (event.world.isClientSide)
            return;
        boolean inverted = InvertAugment.on(event.spellStats);
        ArsInvert.Reverse reverse = inverted ? ArsInvert.of(event.resolveEffect) : null;
        if (reverse == null && event.resolveEffect != EffectSmelt.INSTANCE)
            return;
        if (event.rayTraceResult instanceof BlockHitResult block
                && event.world.getCapability(CapabilityRegistry.BLOCK_SPELL_RESOLVE_CAP, block.getBlockPos(), null) != null)
            return;
        if (event.rayTraceResult instanceof EntityHitResult entity
                && entity.getEntity().getCapability(CapabilityRegistry.ENTITY_SPELL_RESOLVE_CAP) != null)
            return;
        event.setCanceled(true);
        if (reverse != null)
            reverse.run(new ArsInvert.Cast(event.world, event.shooter, event.rayTraceResult, event.spellStats, event.context, event.resolver));
        else
            ArsHeat.resolve(event.world, event.shooter, event.rayTraceResult, event.spellStats, false);
    }
}

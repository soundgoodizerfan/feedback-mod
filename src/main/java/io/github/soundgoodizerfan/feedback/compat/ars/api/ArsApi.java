// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.spell.IResolveListener;
import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;

import io.github.soundgoodizerfan.feedback.machine.source.SpellReceiverBlockEntity;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import org.jetbrains.annotations.NotNull;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Everything of Feedback's that names an Ars Nouveau type, loaded only through {@link #init} (called by reflection from {@code Feedback} when
 * {@code ars_nouveau} is loaded; this package is compile-only against a local copy of the Ars jar). Registers the Glyph of Gauge and the
 * Spell Receiver's spell-resolve capability, and hooks the guide book ({@link ArsDocs}).
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): the public spell-resolve capability
 * {@code CapabilityRegistry.BLOCK_SPELL_RESOLVE_CAP} and {@code IResolveListener} (a block that hears a spell and may consume it), the spell
 * part registry and the {@code Spell} part list. Rejected: its code, assets and values; counting is by type, never by which glyph.
 */
public final class ArsApi {

    private ArsApi() {
    }

    public static void init(IEventBus modBus) {
        GlyphRegistry.registerSpell(GaugeGlyph.INSTANCE);
        GlyphRegistry.registerSpell(InvertAugment.INSTANCE);
        ArsGlyphs.register();
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            ArsInvert.init();
            ArsGlyphs.offerAugments();
        }));
        ArsHooks.init();
        modBus.addListener(ArsApi::capabilities);
        ArsArmor.init();
        ArsRelics.init();
        ArsReactive.init();
        ThermalSourcelink.init(modBus);
        ArsSpellGun.init();
        ArsPotions.init();
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient())
            ArsDocs.init();
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(CapabilityRegistry.BLOCK_SPELL_RESOLVE_CAP, FBlockEntities.SPELL_RECEIVER.get(), (receiver, ctx) -> new Listener(receiver));
    }

    /**
     * A spell that strikes a Spell Receiver ends there (each effect of it is consumed): its glyphs are counted (its parts that are not augments) and so are its Amplify
     * augments, as structure only. A Glyph of Gauge in it is allowed to run, so the one resolving on the receiver can write its reading.
     */
    private record Listener(SpellReceiverBlockEntity receiver) implements IResolveListener {

        @Override
        public ResolveStatus onPreResolve(Level world, @NotNull LivingEntity shooter, HitResult result, Spell spell, SpellContext context,
                                          AbstractEffect effect, SpellStats stats, SpellResolver resolver) {
            if (world.isClientSide)
                return ResolveStatus.CONSUME;
            if (effect == GaugeGlyph.INSTANCE)
                return ResolveStatus.CONTINUE;
            int glyphs = 0;
            int amplified = 0;
            for (var part : spell.unsafeList()) {
                if (part == AugmentAmplify.INSTANCE)
                    amplified++;
                else if (!(part instanceof AbstractAugment))
                    glyphs++;
            }
            receiver.receive(glyphs, amplified);
            return ResolveStatus.CONSUME;
        }
    }
}

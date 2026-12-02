// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.Set;

import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellSchool;
import com.hollingsworth.arsnouveau.api.spell.SpellSchools;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.machine.source.SpellReceiverBlockEntity;
import io.github.soundgoodizerfan.feedback.net.AimPayloads;

import org.jetbrains.annotations.NotNull;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * The Glyph of Gauge: an effect that reads what it resolves on, with the instruments the caster carries, never finer. It extends the caster's
 * reach, not their precision: a thermometer in the pack gives the temperature of a thermal body at the thermometer's step, and without one the
 * answer is a word. Resolved on a Spell Receiver it writes the figure it took of what the receiver is mounted against (the block behind the
 * face that was struck) into the receiver's channel 3, so a turret becomes a remote sensor paid in Source.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): the {@code AbstractEffect} extension points
 * ({@code onResolveBlock}, {@code onResolveEntity}, tier, cost, schools), {@code GlyphRegistry.registerSpell} and the glyph id convention.
 * Rejected: every figure and effect of its own glyphs, its augment set, and its mana.
 */
public class GaugeGlyph extends AbstractEffect {

    public static final GaugeGlyph INSTANCE = new GaugeGlyph();

    private GaugeGlyph() {
        super(Feedback.id("glyph_gauge"), "Gauge");
    }

    @Override
    public void onResolveBlock(BlockHitResult hit, Level world, @NotNull LivingEntity shooter, SpellStats stats, SpellContext context, SpellResolver resolver) {
        if (world.isClientSide)
            return;
        BlockPos pos = hit.getBlockPos();
        ServerPlayer player = shooter instanceof ServerPlayer p ? p : null;
        if (world.getBlockEntity(pos) instanceof SpellReceiverBlockEntity receiver) {
            // The receiver reads for the caster: whatever it is mounted against, behind the face that was struck.
            BlockPos behind = pos.relative(hit.getDirection().getOpposite());
            Float truth = temperatureAt(world, behind);
            Instrument instrument = Instruments.best(player, Quantity.TEMPERATURE);
            receiver.writeGauge(truth == null || instrument == null ? 0f : instrument.shown(Quantity.TEMPERATURE, truth));
            return;
        }
        Float truth = temperatureAt(world, pos);
        if (player == null)
            return;
        if (truth == null) {
            player.displayClientMessage(Component.translatable("feedback.ars.gauge.nothing"), true);
            return;
        }
        Instrument instrument = Instruments.best(player, Quantity.TEMPERATURE);
        if (instrument == null) {
            player.displayClientMessage(Component.translatable("feedback.ars.gauge.words", word(truth)), true);
            return;
        }
        float shown = instrument.shown(Quantity.TEMPERATURE, truth);
        AimPayloads.dial(player, pos, instrument, Component.translatable("feedback.readout.tu", Math.round(shown)), Quantity.TEMPERATURE, shown);
    }

    @Override
    public void onResolveEntity(EntityHitResult hit, Level world, @NotNull LivingEntity shooter, SpellStats stats, SpellContext context, SpellResolver resolver) {
        if (!world.isClientSide && shooter instanceof ServerPlayer player)
            player.displayClientMessage(Component.translatable("feedback.ars.gauge.nothing"), true);
    }

    /** The temperature of the thermal body at {@code pos}, or null when none stands there. */
    private static Float temperatureAt(Level world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof ThermalBody body ? body.getTemperature().value() : null;
    }

    /** The word a reading without an instrument is given: the adjective the hand would have used. */
    private static Component word(float tu) {
        String key = tu < 40f ? "cold" : tu < 150f ? "warm" : tu < 500f ? "hot" : "glowing";
        return Component.translatable("feedback.ars.gauge.word." + key);
    }

    @Override
    public int getDefaultManaCost() {
        return 10;
    }

    @NotNull
    @Override
    public Set<AbstractAugment> getCompatibleAugments() {
        return Set.of();
    }

    @NotNull
    @Override
    public Set<SpellSchool> getSchools() {
        return setOf(SpellSchools.MANIPULATION);
    }

    @Override
    public SpellTier defaultTier() {
        return SpellTier.ONE;
    }

    @Override
    public String getBookDescription() {
        return "Reads what it strikes with the instruments the caster carries. Without the right instrument the answer comes in words. Struck on a Spell Receiver, it writes the reading of the block behind it.";
    }
}

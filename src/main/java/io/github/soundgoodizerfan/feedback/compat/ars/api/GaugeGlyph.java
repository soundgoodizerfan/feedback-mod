// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellSchool;
import com.hollingsworth.arsnouveau.api.spell.SpellSchools;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;

import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAOE;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentDampen;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentExtendTime;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentPierce;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentSensitive;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.hazard.PressureHolder;
import io.github.soundgoodizerfan.feedback.logistics.sort.SortReader;
import io.github.soundgoodizerfan.feedback.machine.Wearing;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselCore;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.process.Mixture;
import io.github.soundgoodizerfan.feedback.process.MoltenVessel;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.machine.source.SpellReceiverBlockEntity;
import io.github.soundgoodizerfan.feedback.net.AimPayloads;

import org.jetbrains.annotations.NotNull;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The Glyph of Gauge: an effect that reads what it resolves on, with the instruments the caster carries, never finer. It extends the caster's
 * reach, not their precision: a thermometer in the pack gives the temperature of a thermal body at the thermometer's step, and without one the
 * answer is a word. Resolved on a Spell Receiver it writes the figure it took of what the receiver is mounted against (the block behind the
 * face that was struck) into the receiver's channel 3, so a turret becomes a remote sensor paid in Source.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): the {@code AbstractEffect} extension points
 * ({@code onResolveBlock}, {@code onResolveEntity}, tier, cost, schools), {@code GlyphRegistry.registerSpell} and the glyph id convention.
 * Rejected: every figure and effect of its own glyphs and its mana. Its augments are accepted, each given a reading of our own:
 * AOE mass, Pierce pressure, Amplify fill, Dampen wear, Extend Time rate, none temperature; they stack, and each Sensitive halves the step.
 * The extra readings are told to the caster only; a Spell Receiver is written the plain temperature, so nothing here can be automated finer.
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
            Instrument instrument = Instruments.best(player, Quantity.TEMPERATURE, truth == null ? Float.NaN : truth);
            receiver.writeGauge(truth == null || instrument == null ? 0f : instrument.shown(Quantity.TEMPERATURE, truth));
            return;
        }
        if (player != null)
            report(player, world, pos, stats);
    }

    /** The finest a stack of Sensitive augments sharpens a figure: the instrument's step halved this many times at most. */
    private static final int SHARPEN_MAX = 3;

    /** What the augments ask for, in the order they are read out. No such augment asks the temperature alone. */
    private static List<Quantity> asked(SpellStats stats) {
        List<Quantity> out = new ArrayList<>();
        if (stats.getBuffCount(AugmentAOE.INSTANCE) > 0)
            out.add(Quantity.MASS);
        if (stats.getBuffCount(AugmentPierce.INSTANCE) > 0)
            out.add(Quantity.PRESSURE);
        if (stats.getBuffCount(AugmentAmplify.INSTANCE) > 0)
            out.add(Quantity.CHARGE);
        if (stats.getBuffCount(AugmentDampen.INSTANCE) > 0)
            out.add(Quantity.CONDITION);
        if (stats.getBuffCount(AugmentExtendTime.INSTANCE) > 0)
            out.add(Quantity.HEATING_RATE);
        if (out.isEmpty())
            out.add(Quantity.TEMPERATURE);
        return out;
    }

    private static void report(ServerPlayer player, Level world, BlockPos pos, SpellStats stats) {
        int sharpen = Math.min(SHARPEN_MAX, stats.getBuffCount(AugmentSensitive.INSTANCE));
        List<Quantity> quantities = asked(stats);
        MutableComponent line = Component.empty();
        int read = 0;
        Instrument only = null;
        float onlyShown = 0f;
        Component onlyFigure = null;
        for (Quantity q : quantities) {
            Float truth = truth(world, pos, q);
            if (truth == null)
                continue;
            // Fill has no instrument of its own and a rate is a thermometer watched: both borrow one's step.
            Quantity by = q == Quantity.CHARGE ? Quantity.CONDITION : q == Quantity.HEATING_RATE ? Quantity.TEMPERATURE : q;
            Instrument instrument = Instruments.best(player, by);
            Component figure;
            if (instrument == null) {
                figure = q == Quantity.TEMPERATURE ? Component.translatable("feedback.ars.gauge.words", word(truth))
                        : Component.translatable("feedback.ars.gauge.uncalibrated." + q.getSerializedName());
            } else {
                float step = instrument.resolution(by) / (1 << sharpen);
                boolean share = q == Quantity.CHARGE || q == Quantity.CONDITION;
                float shown = Instruments.quantise(truth, step);
                String number = share ? Instruments.format(shown * 100f, step * 100f) : Instruments.format(shown, step);
                figure = Component.translatable("feedback.ars.gauge.figure." + q.getSerializedName(), number);
                only = instrument;
                onlyShown = shown;
                onlyFigure = figure;
            }
            if (read++ > 0)
                line.append(Component.literal(", "));
            line.append(figure);
        }
        if (read == 0)
            player.displayClientMessage(Component.translatable("feedback.ars.gauge.nothing"), true);
        else if (read == 1 && only != null && quantities.get(0) == Quantity.TEMPERATURE)
            AimPayloads.dial(player, pos, only, onlyFigure, Quantity.TEMPERATURE, onlyShown);
        else
            player.displayClientMessage(line, true);
    }

    /** The true figure of {@code q} at {@code pos}, or null where nothing has one: shares are 0 to 1, a rate is Tu a second. */
    private static Float truth(Level world, BlockPos pos, Quantity q) {
        var be = world.getBlockEntity(pos);
        if (be == null)
            return null;
        IItemHandler items = world.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        IFluidHandler fluids = world.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
        FluidTank melt = be instanceof MoltenVessel vessel ? vessel.getTank() : null;
        return switch (q) {
            case TEMPERATURE -> temperatureAt(world, pos);
            case PRESSURE -> be instanceof PressureHolder holder ? holder.getPressure().value() : null;
            case CONDITION -> be instanceof Wearing wearing ? wearing.getCondition() : null;
            case HEATING_RATE -> be instanceof ThermalVesselCore vessel ? vessel.warmingPerSecond() : null;
            case CHARGE -> {
                if (melt != null)
                    yield melt.getFluidAmount() / (float) melt.getCapacity();
                if (fluids != null && fluids.getTanks() > 0 && fluids.getTankCapacity(0) > 0)
                    yield fluids.getFluidInTank(0).getAmount() / (float) fluids.getTankCapacity(0);
                if (items == null || items.getSlots() == 0)
                    yield null;
                int used = 0;
                for (int i = 0; i < items.getSlots(); i++)
                    if (!items.getStackInSlot(i).isEmpty())
                        used++;
                yield used / (float) items.getSlots();
            }
            case MASS -> {
                if (items == null && fluids == null && melt == null)
                    yield null;
                float mass = 0f;
                if (items != null)
                    for (int i = 0; i < items.getSlots(); i++)
                        mass += items.getStackInSlot(i).getCount() * SortReader.unitMass(items.getStackInSlot(i));
                if (melt != null)
                    mass += fluidMass(melt.getFluid());
                else if (fluids != null)
                    for (int i = 0; i < fluids.getTanks(); i++)
                        mass += fluidMass(fluids.getFluidInTank(i));
                yield mass;
            }
            default -> null;
        };
    }

    /** Mass (Mu) of a fluid stack: its material's liquid density, or water's where it names none. */
    private static float fluidMass(FluidStack stack) {
        if (stack.isEmpty())
            return 0f;
        var materials = MaterialTable.get().materials();
        return stack.getAmount() * Mixture.fluidMaterial(materials, stack.getFluid()).map(materials::get)
                .map(m -> m.molten().density().orElse(m.density()).muPerMb()).orElse(1f);
    }

    @Override
    public void onResolveEntity(EntityHitResult hit, Level world, @NotNull LivingEntity shooter, SpellStats stats, SpellContext context, SpellResolver resolver) {
        if (!world.isClientSide && shooter instanceof ServerPlayer player)
            player.displayClientMessage(Component.translatable("feedback.ars.gauge.nothing"), true);
    }

    /** The temperature of the thermal body at {@code pos}, or null when none stands there. */
    private static Float temperatureAt(Level world, BlockPos pos) {
        return io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(world.getBlockEntity(pos)) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body ? body.getTemperature().value() : null;
    }

    /** The word a reading without an instrument is given: the adjective the hand would have used. */
    private static Component word(float tu) {
        String key = tu < 40f ? "cold" : tu < 150f ? "warm" : tu < 500f ? "hot" : "glowing";
        return Component.translatable("feedback.ars.gauge.word." + key);
    }

    @Override
    public int getDefaultManaCost() {
        return 5;
    }

    @NotNull
    @Override
    public Set<AbstractAugment> getCompatibleAugments() {
        return augmentSetOf(AugmentAOE.INSTANCE, AugmentPierce.INSTANCE, AugmentAmplify.INSTANCE, AugmentDampen.INSTANCE,
                AugmentExtendTime.INSTANCE, AugmentSensitive.INSTANCE);
    }

    @Override
    public void addAugmentDescriptions(Map<AbstractAugment, String> map) {
        super.addAugmentDescriptions(map);
        map.put(AugmentAOE.INSTANCE, "Reads the mass held.");
        map.put(AugmentPierce.INSTANCE, "Reads pressure.");
        map.put(AugmentAmplify.INSTANCE, "Reads how full it is.");
        map.put(AugmentDampen.INSTANCE, "Reads how worn it is.");
        map.put(AugmentExtendTime.INSTANCE, "Reads how fast it warms or cools.");
        map.put(AugmentSensitive.INSTANCE, "Halves the step of every figure.");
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
        return "Reads what it strikes with the instruments the caster carries. Without the right instrument the answer comes in words. Augments choose what is read, and Sensitive sharpens it. Struck on a Spell Receiver, it writes the temperature of the block behind it.";
    }
}

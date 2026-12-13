// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.fluid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;

import io.github.soundgoodizerfan.feedback.core.hazard.PressureBurst;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatedTank;
import io.github.soundgoodizerfan.feedback.machine.pipe.PipeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * One connected run of pipes, with one shared fluid ledger -- the {@code RotationNetwork} idea
 * applied to fluid ({@code spec_petrochemistry.md} 5.2). The fluid belongs to the run, not to any
 * pipe, so a long pipe is not a chain of tanks equalising one block at a time.
 * <p>
 * The ledger is a {@link HeatedTank}, so temperature merges by the one rule every tank uses and a
 * hot line is as hot as what was put in. Capacity is fixed at construction because any change to
 * membership builds a new network ({@link FluidNetworks#flush}).
 *
 * <h2>Flow</h2>
 * Pumps fill the run and draw from it through the pipes' ordinary handlers. The run itself only
 * pushes outward: each tick it offers up to {@link FluidTuning#PIPE_FLOW_MB_PER_TICK} to whatever
 * handler touches it, valves and tanks included. It never pulls from a neighbour.
 */
public class FluidNetwork {

    public final Set<PipeBlockEntity> members = new HashSet<>();
    public final HeatedTank ledger;
    private boolean changed;
    /** The faces that push outward, collected on first tick (null: to collect); the run is rebuilt, not edited, when its pipes change. */
    private List<Outlet> outlets;
    /** No push is tried before this game time: the last pass moved nothing and nothing has changed since. */
    private long idleUntil;
    private static final int IDLE_TICKS = 20;
    /** Set when the run is dissolved, so its capability caches stop being valid. */
    boolean retired;

    /** Liquid volume of the run; a gas may be compressed to {@link FluidTuning#PIPE_COMPRESSION_HEADROOM} times it. */
    private final int volume;

    FluidNetwork(int size) {
        volume = size * FluidTuning.PIPE_VOLUME_MB;
        ledger = new HeatedTank(volume * FluidTuning.PIPE_COMPRESSION_HEADROOM, () -> {
            changed = true;
            idleUntil = 0L;
        });
    }

    public static boolean isGas(FluidStack stack) {
        return stack.getFluidType().getDensity() < 0;
    }

    public int volume() {
        return volume;
    }

    /** Gas pressure: what is held over the run's volume. A liquid run reads zero (no thermal expansion yet). */
    public Pu pressure() {
        return new Pu(ledger.isEmpty() || !isGas(ledger.getFluid()) ? 0f
                : (float) ledger.getFluidAmount() / volume * FluidTuning.PIPE_PU_PER_VOLUME);
    }

    /**
     * Takes up to what the run holds: a liquid up to its volume, a gas up to its volume too unless
     * {@code compressed}, when it may be forced up to the headroom. Passive flow from a well or a
     * neighbouring tank never raises a run past one volume's worth; that takes a compressor.
     */
    public int accept(FluidStack resource, boolean compressed, IFluidHandler.FluidAction action) {
        int limit = compressed && isGas(resource) ? ledger.getCapacity() : volume;
        int room = Math.max(0, limit - ledger.getFluidAmount());
        return room <= 0 ? 0 : ledger.fill(resource.copyWithAmount(Math.min(room, resource.getAmount())), action);
    }

    void tick(Level level) {
        if (ledger.isEmpty())
            return;
        if (hazard(level) || eat(level))
            return;
        int budget = isGas(ledger.getFluid())
                ? Math.min(FluidTuning.PIPE_FLOW_MB_PER_TICK, Math.max(1, Math.round(pressure().value() * FluidTuning.PIPE_GAS_FLOW_PER_PU)))
                : FluidTuning.PIPE_FLOW_MB_PER_TICK;
        if (!(level instanceof ServerLevel server))
            return;
        long now = level.getGameTime();
        if (now < idleUntil)
            return;
        if (outlets == null) {
            outlets = collectOutlets(level);
            Feedback.LOGGER.debug("Fluid network of {} pipes collected {} outlets", members.size(), outlets.size());
        }
        int moved = 0;
        for (Outlet outlet : outlets) {
            if (budget <= 0 || ledger.isEmpty())
                return;
            if (!level.isLoaded(outlet.beyond))
                continue;
            IFluidHandler target = outlet.handler(server);
            if (target == null)
                continue;
            FluidStack offered = ledger.drain(budget, IFluidHandler.FluidAction.SIMULATE);
            int fits = target.fill(offered, IFluidHandler.FluidAction.SIMULATE);
            if (fits > 0) {
                int took = target.fill(ledger.drain(fits, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
                budget -= took;
                moved += took;
            }
        }
        // Nothing took any: look again when an outlet's capability changes or the ledger gains, or after a second (a tank may have emptied).
        if (moved == 0)
            idleUntil = now + IDLE_TICKS;
    }

    /** One face of the run that touches something that is not a pipe, in the order the run's pipes and the directions are walked. */
    private static final class Outlet {
        final BlockPos beyond;
        final Direction face;
        final FluidNetwork owner;
        private BlockCapabilityCache<IFluidHandler, Direction> cache;

        Outlet(BlockPos beyond, Direction face, FluidNetwork owner) {
            this.beyond = beyond;
            this.face = face;
            this.owner = owner;
        }

        /** The handler there now: the cache is made once the chunk is loaded and tells us when the block or its capability changes. */
        IFluidHandler handler(ServerLevel level) {
            if (cache == null)
                cache = BlockCapabilityCache.create(Capabilities.FluidHandler.BLOCK, level, beyond, face,
                        () -> !owner.retired, () -> owner.idleUntil = 0L);
            return cache.getCapability();
        }
    }

    private List<Outlet> collectOutlets(Level level) {
        List<Outlet> out = new ArrayList<>();
        for (PipeBlockEntity pipe : members)
            for (Direction d : Direction.values()) {
                BlockPos beyond = pipe.getBlockPos().relative(d);
                if (level.isLoaded(beyond) && level.getBlockEntity(beyond) instanceof PipeBlockEntity)
                    continue;
                out.add(new Outlet(beyond, d.getOpposite(), this));
            }
        return out;
    }

    /** Membership changed without a rebuild (a chunk unloaded): the outlets are collected again. */
    void resetOutlets() {
        outlets = null;
        idleUntil = 0L;
    }

    /** A run held over the vessel danger line lets go the way a boiler does (spec 5.5): the lost fluid goes with it. True if it burst. */
    private boolean hazard(Level level) {
        if (level.getGameTime() % 10 != 0 || members.isEmpty()
                || !PressureBurst.fails(pressure(), FluidTuning.PRESSURE_VESSEL_DANGER_PU, FluidTuning.PRESSURE_VESSEL_CRITICAL_PU, level.random))
            return false;
        PipeBlockEntity weak = members.stream().skip(level.random.nextInt(members.size())).findFirst().get();
        ledger.setFluid(FluidStack.EMPTY);
        PressureBurst.burst(level, weak.getBlockPos(), FluidTuning.PIPE_BURST_POWER);
        return true;
    }

    /**
     * An acid or a base in the run eats at a segment of a metal that does not resist it (the pipe's own material, as with a vessel's shell and
     * {@code space/AcidRain}): every {@link #CORRODE_TICKS} ticks one random segment under {@link io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning#CORROSIVE_BITE}
     * is eaten through with a chance that grows with the shortfall. The segment is lost and the run's fluid with it, so the damage is seen and patched. True if one went.
     */
    private boolean eat(Level level) {
        if (level.getGameTime() % CORRODE_TICKS != 0 || members.isEmpty()
                || !io.github.soundgoodizerfan.feedback.core.hazard.Corrosion.corrosive(ledger.getFluid()))
            return false;
        PipeBlockEntity pipe = members.stream().skip(level.random.nextInt(members.size())).findFirst().get();
        if (!(pipe.getBlockState().getBlock() instanceof io.github.soundgoodizerfan.feedback.item.FormBlock block))
            return false;
        var material = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials().get(block.material());
        float resistance = material == null ? 1f : material.corrosionResistance().orElse(1f);
        float bite = io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning.CORROSIVE_BITE;
        if (resistance >= bite || level.random.nextFloat() >= (bite - resistance) / bite * CORRODE_CHANCE)
            return false;
        ledger.setFluid(FluidStack.EMPTY);
        level.destroyBlock(pipe.getBlockPos(), false);
        return true;
    }

    /** Invented. How often (ticks) a corrosive run is looked at, and the most chance a segment of the least resistant metal is eaten through. */
    private static final int CORRODE_TICKS = 100;
    private static final float CORRODE_CHANCE = 0.3f;
}

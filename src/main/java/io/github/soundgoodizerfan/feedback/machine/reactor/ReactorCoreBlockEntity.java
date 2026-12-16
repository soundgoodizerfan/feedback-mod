// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.reactor;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.core.hazard.PressureBurst;
import io.github.soundgoodizerfan.feedback.core.hazard.PressureHolder;
import io.github.soundgoodizerfan.feedback.core.hazard.RadiationEmitter;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.heatexchanger.HeatExchangerBlock;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The reactor core (fission spec): the controller block at the top centre of a 7 x 7 x 7 shell. The lattice is the 5 x 5 x 5 cells
 * under it; the walls are the shell's six faces (edges free), any block whose material is dense enough (or a heat exchanger or a
 * boiler built into the lid, which is where the coolant loop leaves). The core never refuses to run: holes in the shell and poor layouts
 * are reported as flaws and felt as dose and hot spots.
 *
 * <h2>How it runs</h2>
 * Once a second the core re-reads the lattice (fuel channels, control assemblies, moderator blocks, the shell) and caches each fuel
 * cell's multiplication from its six neighbours: moderator raises it, live fuel beside it adds a little, absorber next to it is taken off
 * as the rod moves. Each tick it sums the cached figure less what the control rods soak up, turns it into a target power, and lets the
 * real power chase the target through a spring, so it coasts and can overshoot. A hotter core is slightly less reactive. Fission and
 * decay heat go into the core's own temperature ({@link Heat#warm}); a heat exchanger beside it carries heat to a boiler, and the
 * boiler line makes the steam. The core makes heat only.
 *
 * <h2>Stopping and failing</h2>
 * A SCRAM (a trip block in the shell over its temperature, or any control rod set in) ends the chain but decay heat keeps coming,
 * a share of the last power that falls over half an hour. Past {@code REACTOR_FUEL_DAMAGE_TU} (or overpower) fuel loses condition;
 * past the vessel's onset the pressure rises through {@link PressureBurst}, and a burst scatters radioactive slag. Reached only by
 * lost cooling, withdrawn rods or overpower.
 * shortcut: a core in an unloaded chunk makes no new fission (heat and decay catch up, power does not).
 */
public class ReactorCoreBlockEntity extends BlockEntity implements ThermalBody, PressureHolder, RadiationEmitter {

    private float temperature = ThermalTuning.AMBIENT_TU.value();
    private float power;
    private float velocity;
    private float decayWork;
    private long last = Long.MIN_VALUE;
    private int scanIn;

    private final List<FuelChannelBlockEntity> fuel = new ArrayList<>();
    private final List<ControlAssemblyBlockEntity> controls = new ArrayList<>();
    private final List<float[]> controlFuel = new ArrayList<>();
    private final List<String> flaws = new ArrayList<>();
    private float sumBase;
    private int trips;
    private boolean formed;
    private float health = 1f;
    private float meanK;
    private boolean scrammed;
    @org.jetbrains.annotations.Nullable
    private CoolantPortBlockEntity port;
    private int channels;
    private boolean flowing;
    private boolean starSeated;
    private float coolantAcc;

    public ReactorCoreBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.REACTOR_CORE.get(), pos, state);
    }

    // --- ThermalBody -----------------------------------------------------------------------

    @Override
    public Tu getTemperature() {
        return new Tu(temperature);
    }

    @Override
    public void setTemperature(Tu tu) {
        temperature = tu.value();
    }

    @Override
    public ThermalMass getThermalMass() {
        return ReactorTuning.FISSION_CORE_MASS;
    }

    // --- readings --------------------------------------------------------------------------

    public float power() {
        return power;
    }

    public float decayWork() {
        return decayWork;
    }

    public int fuelCount() {
        return fuel.size();
    }

    public boolean formed() {
        return formed;
    }

    public List<String> flaws() {
        return flaws;
    }

    public float health() {
        return health;
    }

    public float meanK() {
        return meanK;
    }

    public boolean scrammed() {
        return scrammed;
    }

    /** Whether a Nether star is seated in the lattice. */
    public boolean starSeated() {
        return starSeated;
    }

    /** Coolant channels in the lattice, and whether the port is feeding them water. */
    public int channels() {
        return channels;
    }

    public boolean flowing() {
        return flowing;
    }

    public List<ControlAssemblyBlockEntity> controls() {
        return controls;
    }

    /** Pressure the hot core holds: nothing under the onset, rising with temperature over it. */
    @Override
    public Pu getPressure() {
        return new Pu(Math.max(0f, temperature - ReactorTuning.REACTOR_PRESSURE_ONSET_TU) * ReactorTuning.REACTOR_PU_PER_TU);
    }

    /** The dose a running core gives off at point blank: its power plus what its fuel holds is the rods' own business. */
    @Override
    public float radiationRu() {
        return power * ReactorTuning.REACTOR_RUNNING_RU;
    }

    // --- the lattice -----------------------------------------------------------------------

    /** Re-reads the shell and the lattice and caches each fuel cell's multiplication. Once a second, not every tick. */
    private void scan(ServerLevel level) {
        flaws.clear();
        fuel.clear();
        controls.clear();
        controlFuel.clear();
        trips = 0;
        sumBase = 0f;
        port = null;
        channels = 0;
        starSeated = false;
        int bad = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int r = ReactorTuning.REACTOR_SHELL_RADIUS;
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -2 * r; dy <= 0; dy++)
                for (int dz = -r; dz <= r; dz++) {
                    int edge = (Math.abs(dx) == r ? 1 : 0) + (Math.abs(dz) == r ? 1 : 0) + (dy == -2 * r || dy == 0 ? 1 : 0);
                    if (edge != 1 || (dx == 0 && dy == 0 && dz == 0))
                        continue;
                    pos.set(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(FBlocks.SCRAM_TRIP.get())) {
                        trips++;
                        continue;
                    }
                    if (level.getBlockEntity(pos) instanceof CoolantPortBlockEntity p) {
                        if (port == null)
                            port = p;
                        continue;
                    }
                    if (state.is(FBlocks.NEUTRON_REFLECTOR.get()))
                        continue;
                    if (state.getBlock() instanceof HeatExchangerBlock || level.getBlockEntity(pos) instanceof io.github.soundgoodizerfan.feedback.machine.boiler.BoilerBlockEntity)
                        continue;
                    if (Neutrons.density(state) < ReactorTuning.REACTOR_WALL_MIN_DENSITY) {
                        bad++;
                        if (flaws.size() < 8)
                            flaws.add("wall " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
                    }
                }
        if (bad > flaws.size())
            flaws.add("and " + (bad - flaws.size()) + " more");
        formed = bad == 0;

        flowing = port != null && (port.water() > 0 || port.metal() > 0);
        int in = r - 1;
        for (int dx = -in; dx <= in; dx++)
            for (int dy = -2 * r + 1; dy <= -1; dy++)
                for (int dz = -in; dz <= in; dz++) {
                    pos.set(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz);
                    BlockEntity be = level.getBlockEntity(pos);
                    if (level.getBlockState(pos).is(FBlocks.COOLANT_CHANNEL.get()))
                        channels++;
                    if (be instanceof StarSeatBlockEntity seat && seat.seated())
                        starSeated = true;
                    if (be instanceof FuelChannelBlockEntity ch && ch.live())
                        fuel.add(ch);
                    else if (be instanceof ControlAssemblyBlockEntity ca)
                        controls.add(ca);
                }
        float healthSum = 0f;
        for (FuelChannelBlockEntity ch : fuel) {
            float k = 0f;
            boolean slowed = false;
            BlockPos at = ch.getBlockPos();
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                BlockPos n = at.relative(d);
                BlockState ns = level.getBlockState(n);
                if (ns.isAir())
                    continue;
                if (level.getBlockEntity(n) instanceof FuelChannelBlockEntity other) {
                    if (other.live())
                        k += ReactorTuning.REACTOR_FUEL_NEIGHBOUR_GAIN;
                    continue;
                }
                if (ns.is(FBlocks.NEUTRON_REFLECTOR.get())) {
                    k += ReactorTuning.REACTOR_REFLECTOR_GAIN;
                    continue;
                }
                if (flowing && ns.is(FBlocks.COOLANT_CHANNEL.get())) {
                    k += ReactorTuning.REACTOR_COOLANT_MODERATION;
                    slowed = true;
                    continue;
                }
                float slow = Neutrons.of(ns).map(m -> m.moderation()).orElse(0f);
                if (slow > 0f)
                    slowed = true;
                k += slow * ReactorTuning.REACTOR_MODERATOR_GAIN;
            }
            ch.spectrum(slowed ? ReactorTuning.REACTOR_FAST_MODERATED_SHARE : 1f);
            k += ch.fissile() + (starSeated ? ReactorTuning.REACTOR_STAR_K : 0f);
            sumBase += k;
            healthSum += ch.condition();
        }
        health = fuel.isEmpty() ? 1f : healthSum / fuel.size();
        for (ControlAssemblyBlockEntity ca : controls) {
            int adjacent = 0;
            for (FuelChannelBlockEntity ch : fuel)
                if (ch.getBlockPos().distManhattan(ca.getBlockPos()) == 1)
                    adjacent++;
            controlFuel.add(new float[]{adjacent});
        }
    }

    // --- tick ------------------------------------------------------------------------------

    public void tickServer() {
        if (!(level instanceof ServerLevel server))
            return;
        long now = server.getGameTime();
        if (last != Long.MIN_VALUE && now - last > 1)
            awayFor(server, now - last);
        last = now;
        if (scanIn-- <= 0) {
            scanIn = 20;
            scan(server);
        }
        step(server, now, false);
        setChanged();
    }

    /**
     * A core back from an unloaded chunk. One that was running is simulated tick by tick for up to {@code REACTOR_OFFLINE_MAX_TICKS}
     * (power, fuel burn, coolant, damage, the burst ladder), so an abandoned core with no one to scram it can still end badly; the rest of the
     * gap, and any core that was idle, settles in one step as decay heat and cooling.
     */
    private void awayFor(ServerLevel server, long gap) {
        long simulated = 0;
        if (power > 0.001f) {
            scan(server);
            scanIn = 20;
            simulated = Math.min(gap, ReactorTuning.REACTOR_OFFLINE_MAX_TICKS);
            long from = server.getGameTime() - gap;
            for (long t = 0; t < simulated; t++) {
                step(server, from + t, true);
                if (isRemoved() || !(server.getBlockEntity(worldPosition) == this))
                    return;
            }
        }
        long rest = gap - simulated;
        if (rest > 0) {
            float tau = ReactorTuning.REACTOR_DECAY_TAU_TICKS;
            float decayed = decayWork * (float) Math.exp(-rest / tau);
            Heat.warm(this, decayWork * tau * (1f - (float) Math.exp(-rest / tau)));
            Tu ambient = AmbientTable.at(server, worldPosition);
            Heat.relax(this, ambient, ambient, false, rest);
            decayWork = decayed;
            power = 0f;
            velocity = 0f;
        }
    }

    /** One tick of the chain reaction, the heat it makes, the coolant that takes it and the damage it does. {@code replay}: a tick of away-time, not a live one. */
    private void step(ServerLevel server, long now, boolean replay) {
        // SCRAM: a trip block in the shell over its temperature drops every rod, unpowered.
        if (trips > 0 && temperature > ReactorTuning.REACTOR_TRIP_TU && !scrammed) {
            scrammed = true;
            for (ControlAssemblyBlockEntity ca : controls)
                ca.scram();
        }
        if (scrammed && temperature < ReactorTuning.REACTOR_TRIP_TU - ReactorTuning.REACTOR_TRIP_RESET_TU)
            scrammed = false;

        float absorbed = 0f;
        int f = fuel.size();
        for (int i = 0; i < controls.size(); i++) {
            ControlAssemblyBlockEntity ca = controls.get(i);
            absorbed += ca.strength() * ca.insertion()
                    * (ReactorTuning.REACTOR_ABSORB_ADJACENT_GAIN * controlFuel.get(i)[0] + ReactorTuning.REACTOR_ABSORB_GLOBAL_GAIN * f);
        }
        meanK = f == 0 ? 0f : Math.max(0f, sumBase - absorbed) / f;
        float cycle = Math.max(0f, Math.min(ReactorTuning.REACTOR_POWER_CEILING,
                (meanK - ReactorTuning.REACTOR_K_CRITICAL) / (ReactorTuning.REACTOR_K_FULL - ReactorTuning.REACTOR_K_CRITICAL)));
        float feedback = Math.max(0f, 1f - ReactorTuning.REACTOR_TEMPERATURE_FEEDBACK
                * Math.max(0f, temperature - ReactorTuning.REACTOR_FEEDBACK_ONSET_TU - (starSeated ? ReactorTuning.REACTOR_STAR_FEEDBACK_BONUS_TU : 0f)));
        float target = cycle * feedback * health;
        velocity = (velocity + (target - power) * ReactorTuning.REACTOR_SPRING) * ReactorTuning.REACTOR_DAMP;
        power = Math.max(0f, Math.min(ReactorTuning.REACTOR_POWER_CEILING, power + velocity));
        if (f == 0) {
            // A seated star keeps a core with no fuel at a low idle; without one the chain is simply out.
            power = starSeated ? ReactorTuning.REACTOR_STAR_IDLE_POWER : 0f;
            velocity = 0f;
        } else if (power < 0.0005f) {
            power = 0f;
            velocity = 0f;
        }

        float cells = f + (f == 0 && starSeated ? ReactorTuning.REACTOR_STAR_IDLE_CELLS : 0f);
        float work = power * cells * ReactorTuning.REACTOR_CELL_WORK;
        decayWork = Math.max(decayWork * (1f - 1f / ReactorTuning.REACTOR_DECAY_TAU_TICKS), ReactorTuning.REACTOR_DECAY_SHARE * work);
        Heat.warm(this, work + decayWork);
        coolant();
        Tu ambient = AmbientTable.at(server, worldPosition);
        Heat.tick(this, ambient, ambient, false);

        // Fuel damage: too hot, or far over power. Condition only falls; the rods never refuse to run.
        float over = Math.max(0f, temperature - ReactorTuning.REACTOR_FUEL_DAMAGE_TU) * ReactorTuning.REACTOR_FUEL_DAMAGE_PER_TU
                + Math.max(0f, power - ReactorTuning.REACTOR_OVERPOWER) * ReactorTuning.REACTOR_OVERPOWER_DAMAGE;
        for (FuelChannelBlockEntity ch : fuel) {
            ch.advance(power);
            ch.damage(over);
        }

        hazard(server, now, replay);
        if (!replay && !formed && power > 0.05f && now % 40 == 0)
            server.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 4, 0.3, 0.1, 0.3, 0.01);
    }

    /**
     * The coolant channels carry heat off the core as water boiling to steam in the port: work per tick in proportion to how far over the
     * boiling point the core stands, limited by the water in the port and the room for steam. A port with no water takes nothing, and the
     * core climbs.
     */
    private void coolant() {
        if (port == null || channels == 0)
            return;
        // A liquid metal (sodium) and water in one port is a blast; a liquid metal alone carries heat off without boiling.
        if (level instanceof ServerLevel server && port.meet(server))
            return;
        if (port.metal() > 0) {
            float rise = temperature - AmbientTable.at(level, worldPosition).value();
            if (rise > 0f)
                Heat.warm(this, -port.carry(Math.min(channels * ReactorTuning.REACTOR_CHANNEL_MAX_WORK, channels * ReactorTuning.REACTOR_CHANNEL_CONDUCT * rise), temperature));
            return;
        }
        var cut = io.github.soundgoodizerfan.feedback.process.ThermalProcessTable.get()
                .boiling(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1)).orElse(null);
        if (cut == null)
            return;
        float over = temperature - cut.boil().value();
        if (over <= 0f) {
            coolantAcc = 0f;
            return;
        }
        coolantAcc += Math.min(channels * ReactorTuning.REACTOR_CHANNEL_MAX_WORK, channels * ReactorTuning.REACTOR_CHANNEL_CONDUCT * over) / cut.latent();
        int mb = (int) coolantAcc;
        if (mb <= 0)
            return;
        var gas = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(cut.gasFluid());
        int moved = port.boil(mb, io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat.stamp(new net.neoforged.neoforge.fluids.FluidStack(gas, 1), temperature));
        coolantAcc = moved < mb ? 0f : coolantAcc - mb;
        Heat.warm(this, -moved * cut.latent());
    }

    /** Warning, then the burst ladder over the core's own pressure. */
    private void hazard(ServerLevel server, long now, boolean replay) {
        float p = getPressure().value();
        if (!replay && p > ReactorTuning.REACTOR_DANGER_PU.value() * ReactorTuning.REACTOR_WARN_FRACTION && now % 20 == 0) {
            PressureBurst.hiss(server, worldPosition);
            server.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.05);
        }
        if (now % 10 == 0
                && PressureBurst.fails(new Pu(p), ReactorTuning.REACTOR_DANGER_PU, ReactorTuning.REACTOR_CRITICAL_PU, server.random))
            breach(server);
    }

    /** The vessel lets go: a steam blast, then slag around the hole that stays radioactive. */
    private void breach(ServerLevel server) {
        BlockPos pos = worldPosition;
        PressureBurst.burst(server, pos, ReactorTuning.REACTOR_BURST_POWER);
        server.setBlock(pos, FBlocks.CORE_SLAG.get().defaultBlockState(), 3);
        if (server.getBlockEntity(pos) instanceof CoreSlagBlockEntity slag)
            slag.stamp(ReactorTuning.REACTOR_SLAG_RU, server.getGameTime());
        int reach = ReactorTuning.REACTOR_SLAG_REACH;
        for (int i = 0; i < ReactorTuning.REACTOR_SLAG_BLOCKS; i++) {
            BlockPos at = pos.offset(server.random.nextIntBetweenInclusive(-reach, reach),
                    server.random.nextIntBetweenInclusive(-reach * 2, 0), server.random.nextIntBetweenInclusive(-reach, reach));
            BlockState here = server.getBlockState(at);
            if (here.isAir() || here.canBeReplaced()) {
                server.setBlock(at, FBlocks.CORE_SLAG.get().defaultBlockState(), 3);
                if (server.getBlockEntity(at) instanceof CoreSlagBlockEntity s)
                    s.stamp(ReactorTuning.REACTOR_SLAG_RU, server.getGameTime());
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Temperature", temperature);
        tag.putFloat("Power", power);
        tag.putFloat("Velocity", velocity);
        tag.putFloat("Decay", decayWork);
        tag.putLong("Last", last);
        tag.putBoolean("Scrammed", scrammed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        power = tag.getFloat("Power");
        velocity = tag.getFloat("Velocity");
        decayWork = tag.getFloat("Decay");
        last = tag.contains("Last") ? tag.getLong("Last") : Long.MIN_VALUE;
        scrammed = tag.getBoolean("Scrammed");
    }
}

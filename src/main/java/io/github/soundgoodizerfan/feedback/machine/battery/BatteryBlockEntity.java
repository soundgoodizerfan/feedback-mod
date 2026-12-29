// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.battery;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.ElectricMachineTuning;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricPropagator;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricRules;
import io.github.soundgoodizerfan.feedback.core.hazard.HotIgnition;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.machine.Weldable;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import org.jetbrains.annotations.NotNull;

/**
 * A lead-acid battery: {@code cells} secondary cells in series, built at the Engineering Table (roadmap E4), rated the band of its case.
 * It charges when its band or a higher one is fed to it (a lower band never charges it, and it supplies instead) and supplies its
 * band when nothing at its band or above is on the line, holding its full current until nearly empty. It stores Eu.
 *
 * <h2>One role at a time, like the Leyden Jar</h2>
 * A sink while charging, a source while supplying; a flip rebuilds its run ({@code ElectricPropagator.rebuildFrom}), an
 * event and not a per-tick cost. {@link #onResolved} integrates the amps the run delivered or drew (a few float
 * operations); self-discharge is caught up from the last game time every ten seconds, and gas and ignition are checked
 * once or twice a second and only while there is gas.
 *
 * <h2>What the figures are</h2>
 * {@code capacity} is one cell's Eu (series cells add to the energy held, not to the current rated). The plates' empty share and Eu per
 * ingot are the plate material's {@code electrical.secondary_cell}, copied into the block at build; the case's insulation
 * band is the band the battery is rated. Capacity falls with condition, with cold (body temperature below ambient) and
 * with exposed plates (low water). Misuse only: overcharge vents water and releases hydrogen, overdraw heats the case and
 * costs condition, heat over {@link ElectricMachineTuning#BATTERY_HOT_TU} costs condition, a band over the case's costs condition.
 */
public class BatteryBlockEntity extends ElectricNode implements ThermalBody, Weldable, io.github.soundgoodizerfan.feedback.core.hazard.Corrodible {

    private int cells = 1;
    private float capacity = 48000f * FTuning.BATTERY_INGOTS_PER_CELL;
    private float emptyShare = 0.8f, coldFactor = 0.5f;
    private float chargeEfficiency = FTuning.BATTERY_CHARGE_EFFICIENCY;
    private boolean gassing = true;
    /** The fluid the cells were first filled with (null while dry): any ion-carrying fluid the chemistry takes, and it stays until the cell is empty. */
    private ResourceLocation electrolyte;
    /** How well the worse plate resists a corrosive electrolyte, 0 to 1 ({@code corrosion_resistance}). */
    private float plateResistance = 1f;
    /** Whether a powered Rectifier touches it, re-read every {@link ElectricMachineTuning#RECTIFIER_SCAN_TICKS} ticks. */
    private boolean rectified;
    private VoltageBand caseBand = VoltageBand.LV;
    /** Runaway figures of the chemistry ({@code secondary_cell}); {@link Float#MAX_VALUE} is "never". */
    private float runawayTu = Float.MAX_VALUE, runawayHeat, chargeFloorTu = -Float.MAX_VALUE;
    private boolean sealed;
    /** A cell is running away (heating itself, burning its charge); and one has been charged under its floor and may short on a heavy draw. */
    private boolean runaway, plated;

    private float charge;
    private float condition = 1f;
    private float maxCondition = 1f;
    private float water;
    private float acid;
    private float gas;
    private float temperature = ThermalTuning.AMBIENT_TU.value();
    private boolean supplying;
    private boolean venting;
    private long lastTime = -1;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.BATTERY.get(), pos, state);
    }

    // --- figures ------------------------------------------------------------------------------

    public int cells() {
        return cells;
    }

    /** Whether this chemistry can run away at all. */
    private boolean prone() {
        return runawayTu < Float.MAX_VALUE / 2f;
    }

    public boolean isRunaway() {
        return runaway;
    }

    private float coldShare() {
        float t = temperature;
        float room = io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level, worldPosition).value();
        if (t >= room)
            return 1f;
        return Mth.lerp(Mth.clamp((t - ElectricMachineTuning.BATTERY_DEEP_COLD_TU) / (room - ElectricMachineTuning.BATTERY_DEEP_COLD_TU), 0f, 1f), coldFactor, 1f);
    }

    private float waterShare() {
        if (sealed)
            return 1f;
        float low = ElectricMachineTuning.BATTERY_WATER_LOW_SHARE * FTuning.BATTERY_WATER_TANK_MB;
        return water >= low ? 1f : Mth.lerp(water / low, ElectricMachineTuning.BATTERY_DRY_CAPACITY, 1f);
    }

    /** Eu one cell can hold right now. */
    private float cellCapacity() {
        return capacity * condition * coldShare() * waterShare();
    }

    /** Eu the cells can hold right now. */
    public float effectiveCapacity() {
        return cells * cellCapacity();
    }

    /** Packets a tick the cells carry over {@code ticks} ticks, whatever their number: one cell's Eu over the packet. */
    private float amps(float ticks) {
        return cellCapacity() / ticks / ElectricRules.packetEu(caseBand);
    }

    /** A pulse put in by a piezo part under strain: {@code eu} of charge, never past {@code capShare} of what the cells hold now. */
    public void inject(float eu, float capShare) {
        charge = Math.max(charge, Math.min(charge + eu, capShare * effectiveCapacity()));
        setChanged();
    }

    /**
     * Takes {@code eu} of charge for a one-off draw (a starter motor turning an engine over), all or nothing: false, and nothing spent, when the
     * cells are unfilled (no acid) or hold less than that.
     */
    public boolean spend(float eu) {
        if (!ready() || charge < eu)
            return false;
        charge -= eu;
        setChanged();
        return true;
    }

    /** State of charge, 0 to 1 of what it can hold now. */
    public float stateOfCharge() {
        float eff = effectiveCapacity();
        return eff <= 0f ? 0f : Mth.clamp(charge / eff, 0f, 1f);
    }

    /** Puts the cells at {@code share} (0 to 1) of what they can hold now, from nowhere: the test command. */
    public void setStateOfCharge(float share) {
        charge = Mth.clamp(share, 0f, 1f) * effectiveCapacity();
        setChanged();
    }

    /** The share of its rated current the cells still give: all of it down to the knee, then the cliff to the empty share. */
    private float cliff() {
        float soc = stateOfCharge();
        return soc > 0.1f ? 1f : Mth.lerp(soc / 0.1f, emptyShare, 1f);
    }

    /** Acid filled to the cells' need: without it nothing happens. */
    public boolean ready() {
        return acid >= cells * FTuning.BATTERY_ACID_MB_PER_CELL - 0.5f;
    }

    public float water() {
        return water;
    }

    public float acid() {
        return acid;
    }

    public float gas() {
        return gas;
    }

    public boolean isSupplying() {
        return supplying;
    }

    public boolean isVenting() {
        return venting;
    }

    public VoltageBand caseBand() {
        return caseBand;
    }

    private boolean full() {
        return charge >= effectiveCapacity() - 1e-3f;
    }

    // --- electric -----------------------------------------------------------------------------

    @Override
    public Role role() {
        return supplying ? Role.SOURCE : Role.SINK;
    }

    @Override
    public VoltageBand ratedBand() {
        return caseBand;
    }

    @Override
    public VoltageBand touchBand() {
        return caseBand.compareTo(ElectricMachineTuning.SHOCK_MIN_BAND) >= 0 && charge > 0f ? caseBand : null;
    }

    @Override
    public boolean reserve() {
        return supplying;
    }

    @Override
    public float reserveWantedAmps() {
        return full() || runaway ? 0f : amps(rectified ? ElectricMachineTuning.RECTIFIER_CHARGE_TICKS : ElectricMachineTuning.BATTERY_CHARGE_TICKS);
    }

    @Override
    public VoltageBand sourceBand() {
        return supplying && ready() && charge > 0f ? caseBand : null;
    }

    @Override
    public float sourceAmps() {
        return supplying && !runaway && ready() && charge > 0f ? Math.min(amps(ElectricMachineTuning.BATTERY_DISCHARGE_TICKS) * cliff(), charge / ElectricRules.packetEu(caseBand)) * io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(level, worldPosition) : 0f;
    }

    /** Charges while its band or a higher one is fed to it; a full cell asks only a trickle, and only when the band is over its own (gassing). */
    @Override
    public float wantedAmps() {
        if (supplying || runaway || !ready())
            return 0f;
        float chargeAmps = amps(rectified ? ElectricMachineTuning.RECTIFIER_CHARGE_TICKS : ElectricMachineTuning.BATTERY_CHARGE_TICKS);
        if (!ElectricRules.accepts(getBand(), getPacketEu(), caseBand))
            return 0f;
        if (!full())
            return chargeAmps;
        return gassing && getBand().compareTo(caseBand) > 0 ? chargeAmps * ElectricMachineTuning.BATTERY_TRICKLE_SHARE : 0f;
    }

    @Override
    public void onResolved(VoltageBand band, float eu, float amps, float wanted, boolean blocked) {
        super.onResolved(band, eu, amps, wanted, blocked);
        if (level == null)
            return;
        boolean dirty = false;
        float heat = 0f;
        if (supplying) {
            if (amps > 0f) {
                charge = Math.max(0f, charge - amps * eu);
                float limit = amps(ElectricMachineTuning.BATTERY_DISCHARGE_TICKS);
                float over = limit <= 0f ? 0f : amps / limit - 1f;
                if (plated && limit > 0f && amps / limit >= ElectricMachineTuning.BATTERY_PLATED_TRIP_SHARE) {
                    runaway = true;
                    dirty = true;
                }
                if (over > 0f) {
                    condition = Math.max(ElectricMachineTuning.BATTERY_CONDITION_FLOOR, condition - ElectricMachineTuning.BATTERY_OVERDRAW_WEAR * over * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(design));
                    heat += ElectricMachineTuning.BATTERY_OVERDRAW_HEAT * over;
                }
                dirty = true;
            } else if (amps < 0f) {
                // Charged from a same-band generator's surplus (a reserve).
                charge = Math.min(effectiveCapacity(), charge - amps * eu * chargeEfficiency);
                heat -= amps * eu * (1f - chargeEfficiency);
                dirty = true;
            }
        } else if (amps > 0f) {
            boolean wasFull = full();
            float ventAmps = 0f;
            if (wasFull && gassing)
                ventAmps = amps;
            else {
                charge = Math.min(effectiveCapacity(), charge + amps * eu * chargeEfficiency);
                heat += amps * eu * (1f - chargeEfficiency);
                if (gassing)
                    ventAmps = amps * Math.min(1f, ElectricRules.overBand(band, caseBand));
            }
            if (prone()) {
                // A cell that does not vent turns what it cannot take (full, or a band over its own) into heat.
                if (wasFull)
                    heat += amps * eu;
                else
                    heat += amps * eu * Math.min(1f, ElectricRules.overBand(band, caseBand));
                if (temperature < chargeFloorTu) {
                    plated = true;
                    condition = Math.max(ElectricMachineTuning.BATTERY_CONDITION_FLOOR, condition - ElectricMachineTuning.BATTERY_PLATING_WEAR_PER_PACKET * amps
                            * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(design));
                }
            }
            if (ventAmps > 0f) {
                float vented = Math.min(water, ventAmps * ElectricMachineTuning.BATTERY_VENT_WATER_PER_PACKET);
                water -= vented;
                gas += ventAmps * ElectricMachineTuning.BATTERY_VENT_GAS_PER_PACKET;
                venting = true;
            }
            dirty = true;
        }
        float excess = ElectricRules.overVoltage(band, eu, caseBand);
        if (excess > 0f && !supplying && amps > 0f) {
            condition = Math.max(ElectricMachineTuning.BATTERY_CONDITION_FLOOR, condition - ElectricMachineTuning.BATTERY_OVERVOLT_WEAR * excess * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(design));
            dirty = true;
        }
        if (heat > 0f)
            Heat.warm(this, heat);
        Tu ambient = AmbientTable.at(level, worldPosition);
        Heat.tick(this, ambient, ambient, false);
        if (temperature > ElectricMachineTuning.BATTERY_HOT_TU) {
            condition = Math.max(ElectricMachineTuning.BATTERY_CONDITION_FLOOR,
                    condition - (temperature - ElectricMachineTuning.BATTERY_HOT_TU) * ElectricMachineTuning.BATTERY_HEAT_WEAR_PER_TU * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(design));
            dirty = true;
        }
        if (dirty)
            setChanged();
    }

    // --- server tick: role flip, lazy catch-up, gas ---------------------------------------------

    public void tickServer() {
        if (level == null)
            return;
        long now = level.getGameTime();
        if (now % 20 == 0 && getAmps() != 0f && level instanceof net.minecraft.server.level.ServerLevel server) {
            if (supplying && io.github.soundgoodizerfan.feedback.machine.cell.GalvanicCellBlockEntity.drivesMachine(getRun()))
                io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.running(server, worldPosition, 20);
            if (io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.work(server, worldPosition, 20))
                return;
        }
        if (lastTime < 0)
            lastTime = now;
        if (now - lastTime >= 200) {
            if (charge > 0f)
                charge *= (float) Math.pow(1.0 - ElectricMachineTuning.BATTERY_SELF_DISCHARGE_PER_DAY, (now - lastTime) / 24000.0);
            // An electrolyte the plates do not resist eats them, a misuse the player can read off the condition.
            condition = Math.max(ElectricMachineTuning.BATTERY_CONDITION_FLOOR, condition - corrosionPerSecond() * (now - lastTime) / 20f);
            lastTime = now;
            setChanged();
        }
        if ((now + worldPosition.asLong()) % ElectricMachineTuning.RECTIFIER_SCAN_TICKS == 0) {
            boolean found = false;
            for (Direction d : Direction.values())
                found |= level.getBlockEntity(worldPosition.relative(d)) instanceof io.github.soundgoodizerfan.feedback.machine.rectifier.RectifierBlockEntity r && r.isPowered();
            rectified = found;
        }
        boolean flip = supplying
                ? charge <= 0f || !ready() || isBlocked()
                : ready() && charge > 0f && !(getPacketEu() > 0f && getBand().compareTo(caseBand) > 0);
        if (flip) {
            supplying = !supplying;
            setChanged();
            ElectricPropagator.rebuildFrom(level, worldPosition);
        }
        if (plated && !runaway && charge <= 0f)
            plated = false;
        if (prone() || sealed)
            tickRunaway(now);
        if (gas > 0f) {
            if (now % ElectricMachineTuning.RUNAWAY_FLAME_TICKS == 0)
                ignite();
            if (now % 20 == 0)
                dispose();
        } else
            venting = false;
    }

    /** Whether water touches the case: standing in it, a water block beside it, or rain on an open top. */
    private boolean wet() {
        if (level.isRainingAt(worldPosition.above()) || getBlockState().getFluidState().is(FluidTags.WATER))
            return true;
        for (Direction d : Direction.values())
            if (level.getFluidState(worldPosition.relative(d)).is(FluidTags.WATER))
                return true;
        return false;
    }

    /**
     * Thermal runaway and the seal. A sealed cell that meets water makes hydrogen and loses condition, and a charged one
     * flares into runaway; a cell prone to it starts when its case reaches the trigger (checked every ten ticks), then burns
     * its stored charge into the case: faster the hotter it is, so a full cell burns longest. The heat warms the case, spreads to
     * a neighbouring battery (conduction, so a stack cascades by itself), lights air beside it, and is eased by sand beside it.
     * Idle cells cost one temperature compare every ten ticks; nothing else runs.
     */
    private void tickRunaway(long now) {
        if (!(level instanceof ServerLevel server))
            return;
        if (sealed && !runaway && (now + worldPosition.asLong()) % ElectricMachineTuning.BATTERY_SEAL_CHECK_TICKS == 0 && wet()) {
            gas += ElectricMachineTuning.RUNAWAY_WATER_GAS_MB;
            condition = Math.max(ElectricMachineTuning.BATTERY_CONDITION_FLOOR, condition - ElectricMachineTuning.BATTERY_WET_WEAR);
            if (charge > 0f && prone())
                runaway = true;
            setChanged();
        }
        if (!runaway) {
            if (prone() && (now + worldPosition.asLong()) % ElectricMachineTuning.RUNAWAY_FLAME_TICKS == 0 && temperature >= runawayTu) {
                runaway = true;
                setChanged();
            }
            return;
        }
        float over = Math.max(0f, temperature - runawayTu);
        float burn = Math.min(charge, effectiveCapacity() * ElectricMachineTuning.RUNAWAY_BURN_SHARE * (1f + over / ElectricMachineTuning.RUNAWAY_TEMP_SCALE));
        charge -= burn;
        float work = burn * runawayHeat * ElectricMachineTuning.RUNAWAY_WORK_PER_EU;
        boolean smothered = false;
        for (Direction d : Direction.values())
            smothered |= level.getBlockState(worldPosition.relative(d)).is(net.minecraft.tags.BlockTags.SAND);
        if (smothered)
            work *= 1f - ElectricMachineTuning.RUNAWAY_SMOTHER_SHARE;
        Heat.warm(this, work);
        if (!isLive()) {
            // On a line, onResolved cools it; off one, it is cooled here, so a cell cools once a tick either way.
            Tu ambient = AmbientTable.at(level, worldPosition);
            Heat.tick(this, ambient, ambient, false);
        }
        for (Direction d : Direction.values()) {
            // One side of a pair does the exchange: the other, if it is also running away, leaves it to this one.
            if (level.getBlockEntity(worldPosition.relative(d)) instanceof BatteryBlockEntity other && other != this
                    && (!other.runaway || worldPosition.asLong() < other.worldPosition.asLong()))
                Heat.exchange(this, other, new Conductance(ElectricMachineTuning.RUNAWAY_LINK));
        }
        condition = Math.max(ElectricMachineTuning.BATTERY_CONDITION_FLOOR, condition - ElectricMachineTuning.RUNAWAY_WEAR
                * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(design));
        if (now % ElectricMachineTuning.RUNAWAY_FLAME_TICKS == 0) {
            server.sendParticles(ParticleTypes.FLAME, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.02);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.01);
            for (Direction d : Direction.values()) {
                BlockPos at = worldPosition.relative(d);
                if (level.getBlockState(at).isAir() && net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState().canSurvive(level, at)
                        && level.random.nextFloat() < ElectricMachineTuning.RUNAWAY_FIRE_CHANCE
                        && level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOFIRETICK))
                    level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState());
            }
            if (wet()) {
                // Water on a burning cell: hydrogen, and the flame sets it off at the next ignition check.
                gas += ElectricMachineTuning.RUNAWAY_WATER_GAS_MB;
            }
        }
        if (charge <= 0f && temperature < runawayTu - ElectricMachineTuning.RUNAWAY_SETTLE_TU) {
            runaway = false;
            plated = false;
        }
        setChanged();
    }

    /** A flame or lit block beside the vent sets the loose hydrogen off once there is enough of it. */
    private void ignite() {
        if (gas < ElectricMachineTuning.BATTERY_GAS_BLAST_MB || !(level instanceof ServerLevel server))
            return;
        boolean lit = runaway || HotIgnition.isSource(getBlockState());
        for (Direction d : Direction.values())
            lit |= HotIgnition.isSource(level.getBlockState(worldPosition.relative(d)));
        if (!lit)
            return;
        float power = Math.min(ElectricMachineTuning.BATTERY_GAS_BLAST_MAX, gas * ElectricMachineTuning.BATTERY_GAS_BLAST_PER_MB);
        gas = 0f;
        server.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                power, Level.ExplosionInteraction.BLOCK);
    }

    /** Loose hydrogen goes into a neighbouring gas holder if one takes it, else drifts off; a weep shows while it hangs. */
    private void dispose() {
        for (Direction d : Direction.values()) {
            if (gas < 1f)
                break;
            IFluidHandler holder = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(d), d.getOpposite());
            if (holder == null)
                continue;
            int took = holder.fill(new FluidStack(FFluids.source("hydrogen").get(), (int) gas), IFluidHandler.FluidAction.EXECUTE);
            gas -= took;
        }
        gas = Math.max(0f, gas * (1f - ElectricMachineTuning.BATTERY_GAS_LEAK_PER_SECOND));
        if (gas < 0.5f)
            gas = 0f;
        if (gas >= ElectricMachineTuning.BATTERY_GAS_WEEP_MB && level instanceof ServerLevel server)
            server.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                    2, 0.15, 0.05, 0.15, 0.01);
        setChanged();
    }

    /** What the tank shows: the electrolyte the cells hold, sulfuric acid while dry. */
    private Fluid electrolyteFluid() {
        return electrolyte == null ? FFluids.source("sulfuric_acid").get() : net.minecraft.core.registries.BuiltInRegistries.FLUID.get(electrolyte);
    }

    /**
     * Whether {@code stack} can fill the cells: it carries ions and, unless the chemistry is sealed against water, is a water solution (a sealed
     * cell takes only a non-aqueous one). Once filled, only the fluid already in.
     */
    private boolean takes(FluidStack stack) {
        net.minecraft.world.level.material.Fluid f = stack.getFluid();
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(f);
        if (acid > 0f && electrolyte != null)
            return id.equals(electrolyte);
        io.github.soundgoodizerfan.feedback.process.Material m = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials().get(id);
        return m != null && m.traits().contains(io.github.soundgoodizerfan.feedback.process.Material.Trait.ELECTROLYTE) && m.get(MaterialFacets.PH).isPresent() != sealed;
    }

    /** Condition lost per second to the electrolyte eating the plates: its pH distance from neutral, the plates' shortfall in resistance, and a base biting a share of an acid. */
    private float corrosionPerSecond() {
        if (acid <= 0f || electrolyte == null)
            return 0f;
        io.github.soundgoodizerfan.feedback.process.Material m = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials().get(electrolyte);
        if (m == null || m.get(MaterialFacets.PH).isEmpty())
            return 0f;
        float ph = m.get(MaterialFacets.PH).get();
        return io.github.soundgoodizerfan.feedback.core.hazard.Corrosion.wearPerSecond(plateResistance) * MaterialFacets.corrosivity(m) / 7f
                * (ph > 7f ? ElectricMachineTuning.BATTERY_BASE_BITE : 1f);
    }

    // --- filling: the acid, then water -----------------------------------------------------------

    /** The fluid face: acid fills to the cells' need, water refills the tank; nothing drains. */
    public final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tank == 0 ? new FluidStack(electrolyteFluid(), (int) acid)
                    : new FluidStack(net.minecraft.world.level.material.Fluids.WATER, (int) water);
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 ? cells * FTuning.BATTERY_ACID_MB_PER_CELL : FTuning.BATTERY_WATER_TANK_MB;
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank == 0 ? takes(stack) : !sealed && stack.is(FluidTags.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            boolean isAcid = takes(resource);
            if (!isAcid && (sealed || !resource.is(FluidTags.WATER)))
                return 0;
            float have = isAcid ? acid : water;
            int cap = getTankCapacity(isAcid ? 0 : 1);
            int take = Math.min(resource.getAmount(), Math.max(0, cap - (int) Math.ceil(have)));
            if (take > 0 && action.execute()) {
                if (isAcid) {
                    if (acid <= 0f)
                        electrolyte = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(resource.getFluid());
                    acid += take;
                }
                else
                    water += take;
                setChanged();
            }
            return take;
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    // --- Wearing, ThermalBody -------------------------------------------------------------------

    @Override
    public float getCondition() {
        return condition;
    }

    @Override
    public void corrode(float amount) {
        condition = Math.max(ElectricMachineTuning.BATTERY_CONDITION_FLOOR, condition - amount);
        setChanged();
    }

    @Override
    public float maxCondition() {
        return maxCondition;
    }

    @Override
    public void weld(float newCondition, float newMax) {
        condition = newCondition;
        maxCondition = newMax;
        setChanged();
    }

    @Override
    public boolean isRunning() {
        return supplying && getAmps() > 0f;
    }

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
        return new ThermalMass(ElectricMachineTuning.BATTERY_MASS_PER_CELL * cells);
    }

    @Override
    public Conductance getLeak() {
        return new Conductance(ElectricMachineTuning.BATTERY_LEAK_PER_CELL * cells);
    }

    // --- persistence ----------------------------------------------------------------------------

    /** The design the battery was built from, kept so the broken block drops the same item. */
    private GearBuild design;
    private ModularFigures figures;

    /** The physical state, as the item carries it ({@code FDataComponents.BATTERY}) and the block saves it. */
    private CompoundTag writeState(CompoundTag tag) {
        tag.putInt("Cells", cells);
        tag.putFloat("Capacity", capacity);
        tag.putFloat("EmptyShare", emptyShare);
        tag.putFloat("ColdFactor", coldFactor);
        tag.putString("CaseBand", caseBand.getSerializedName());
        tag.putFloat("ChargeEfficiency", chargeEfficiency);
        tag.putBoolean("Gassing", gassing);
        if (electrolyte != null)
            tag.putString("Electrolyte", electrolyte.toString());
        tag.putFloat("PlateResistance", plateResistance);
        tag.putFloat("RunawayTu", runawayTu);
        tag.putFloat("RunawayHeat", runawayHeat);
        tag.putBoolean("Sealed", sealed);
        tag.putFloat("ChargeFloorTu", chargeFloorTu);
        tag.putBoolean("Runaway", runaway);
        tag.putBoolean("Plated", plated);
        tag.putFloat("Charge", charge);
        tag.putFloat("Condition", condition);
        tag.putFloat("MaxCondition", maxCondition);
        tag.putFloat("Water", water);
        tag.putFloat("Acid", acid);
        tag.putFloat("Gas", gas);
        tag.putFloat("Temperature", temperature);
        tag.putBoolean("Supplying", supplying);
        tag.putLong("LastTime", lastTime);
        return tag;
    }

    private void readState(CompoundTag tag) {
        cells = Math.max(1, tag.getInt("Cells"));
        capacity = tag.contains("Capacity") ? tag.getFloat("Capacity") : capacity;
        emptyShare = tag.contains("EmptyShare") ? tag.getFloat("EmptyShare") : emptyShare;
        coldFactor = tag.contains("ColdFactor") ? tag.getFloat("ColdFactor") : coldFactor;
        chargeEfficiency = tag.contains("ChargeEfficiency") ? tag.getFloat("ChargeEfficiency") : FTuning.BATTERY_CHARGE_EFFICIENCY;
        gassing = !tag.contains("Gassing") || tag.getBoolean("Gassing");
        electrolyte = tag.contains("Electrolyte") ? ResourceLocation.parse(tag.getString("Electrolyte")) : null;
        plateResistance = tag.contains("PlateResistance") ? tag.getFloat("PlateResistance") : 1f;
        caseBand = VoltageBand.CODEC.parse(NbtOps.INSTANCE, StringTag.valueOf(tag.getString("CaseBand"))).result().orElse(VoltageBand.LV);
        runawayTu = tag.contains("RunawayTu") ? tag.getFloat("RunawayTu") : Float.MAX_VALUE;
        runawayHeat = tag.getFloat("RunawayHeat");
        sealed = tag.getBoolean("Sealed");
        chargeFloorTu = tag.contains("ChargeFloorTu") ? tag.getFloat("ChargeFloorTu") : -Float.MAX_VALUE;
        runaway = tag.getBoolean("Runaway");
        plated = tag.getBoolean("Plated");
        charge = tag.getFloat("Charge");
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
        maxCondition = tag.contains("MaxCondition") ? tag.getFloat("MaxCondition") : 1f;
        water = tag.getFloat("Water");
        acid = tag.getFloat("Acid");
        gas = tag.getFloat("Gas");
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        supplying = tag.getBoolean("Supplying");
        lastTime = tag.contains("LastTime") ? tag.getLong("LastTime") : -1;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        CompoundTag state = input.get(FDataComponents.BATTERY.get());
        if (state != null)
            readState(state);
        // A machine fresh from the Engineering Table has no saved state: its start condition rides the item.
        else if (input.get(FDataComponents.TOOL_CONDITION.get()) != null)
            condition = input.get(FDataComponents.TOOL_CONDITION.get());
        design = input.get(FModular.BUILD.get());
        figures = input.get(FModular.FIGURES.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(FDataComponents.BATTERY.get(), writeState(new CompoundTag()));
        if (design != null)
            components.set(FModular.BUILD.get(), design);
        if (figures != null)
            components.set(FModular.FIGURES.get(), figures);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeState(tag);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        if (design != null)
            GearBuild.CODEC.encodeStart(ops, design).result().ifPresent(t -> tag.put("Design", t));
        if (figures != null)
            ModularFigures.CODEC.encodeStart(ops, figures).result().ifPresent(t -> tag.put("Figures", t));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readState(tag);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        design = tag.contains("Design") ? GearBuild.CODEC.parse(ops, tag.get("Design")).result().orElse(null) : null;
        figures = tag.contains("Figures") ? ModularFigures.CODEC.parse(ops, tag.get("Figures")).result().orElse(null) : null;
    }
}

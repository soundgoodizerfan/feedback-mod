// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.coil;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.ElectricMachineTuning;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.machine.Wearing;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A resistive element: the Work the current does in it is its heat, and it is the fire for
 * whatever stands on it.
 *
 * <h2>Its own body, not a flame temperature</h2>
 * A firebox's fire has no mass (see {@link HeatSource}); an element does, and a small one. So the
 * element is a {@link ThermalBody}: each tick the current puts {@code volts x amps x}
 * {@link ElectricMachineTuning#COIL_WORK_PER_EU} into it (Joule's law in this mod's units, the one
 * physical constant, as {@code QU_PER_PACKET} is Faraday's), and it gives heat to the body above
 * by the same {@code FIRE_CONDUCTANCE x difference} the body takes from it in {@code Heat.tick} --
 * so what the vessel gains the element loses, and the element settles a little above its load. A
 * fire's temperature is what it burns at; an element's is what its power and its load leave it at.
 * <p>
 * That small mass is electrical heat's character (philosophy 11): cut the supply and the element
 * has almost nothing to coast on. The thermal mass that stays is the vessel's.
 *
 * <h2>The element's limit is its metal's</h2>
 * Above its element's {@code service_temperature} the element softens and the coil wears, by the
 * excess -- force that cannot go into the work goes into the machine. Over-voltage needs no rule of
 * its own: more volts is more heat, and that is where it shows. A copper element is cheap and
 * wears above 300 Tu, an iron one holds to 500: a better element is a hotter coil. Condition
 * multiplies the heat; a coil never breaks.
 *
 * <h2>And its wire's</h2>
 * The element is rated for the current its metal's ampacity allows over its section ({@code Ampacity}, which caps its {@code Amps}). Fed a
 * higher band than it is rated for, a resistive element draws more current, and past what its wire carries it wears by the excess
 * ({@link io.github.soundgoodizerfan.feedback.core.electric.ElectricRules#overCurrent}); fed as rated it never does.
 */
public class CoilBlockEntity extends ElectricNode implements ThermalBody, HeatSource, Wearing, io.github.soundgoodizerfan.feedback.core.hazard.Corrodible, io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder {

    @Override
    public io.github.soundgoodizerfan.feedback.modular.bake.FigureStore figures() {
        return figures;
    }

    /** The design rides to the client so the element takes its metal's colour. */
    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    /** What a built coil keeps of its element's design: the amps it draws, the heat each Eu makes, its heat mass and the hottest it runs unworn ({@code BlockFigures}). */
    private final io.github.soundgoodizerfan.feedback.modular.bake.FigureStore figures = new io.github.soundgoodizerfan.feedback.modular.bake.FigureStore();

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        figures.set(input.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.BLOCK_FIGURES.get()),
                input.get(io.github.soundgoodizerfan.feedback.registry.FModular.BUILD.get()), input.get(io.github.soundgoodizerfan.feedback.registry.FModular.FIGURES.get()));
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        figures.collect(components);
    }

    private float temperature = ThermalTuning.AMBIENT_TU.value();
    private float condition = 1f;
    private boolean powered;

    public CoilBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.COIL.get(), pos, state);
    }

    // --- sink ---------------------------------------------------------------------------------

    @Override
    public Role role() {
        return Role.SINK;
    }

    @Override
    public float wantedAmps() {
        return figures.get("Amps", ElectricMachineTuning.COIL_AMPS);
    }

    @Override
    public VoltageBand ratedBand() {
        return VoltageBand.LV;
    }

    @Override
    public void onResolved(VoltageBand band, float eu, float amps, float wanted, boolean blocked) {
        super.onResolved(band, eu, amps, wanted, blocked);
        powered = eu > 0f && amps > 0f;
        float over = io.github.soundgoodizerfan.feedback.core.electric.ElectricRules.overCurrent(amps, eu, ratedBand(), figures.get("Ampacity", 0f));
        if (over > 0f) {
            condition = Math.max(ElectricMachineTuning.COIL_CONDITION_FLOOR, condition - ElectricMachineTuning.COIL_WEAR_PER_OVERCURRENT * over
                    * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(this));
            setChanged();
        }
        if (powered)
            Heat.warm(this, eu * amps * figures.get("Work", ElectricMachineTuning.COIL_WORK_PER_EU) * condition
                    * (level == null ? 1f : io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(level, worldPosition)));
        if (host != null)
            tickServer();
    }

    /** The hottest the element runs without wearing: its metal's service temperature, a copper element's for a coil built from nothing. */
    public Tu serviceTemperature() {
        return new Tu(figures.get("ServiceTu", 300f));
    }

    /** The vessel this element is clamped to as a Coil Fitting; null for a placed block. */
    private ThermalBody host;

    /** Makes this an element fitted to {@code vessel}: it heats that alone and the run's resolve steps it. */
    public void mountedOn(ThermalBody vessel) {
        host = vessel;
    }

    public void tickServer() {
        if (level == null)
            return;
        if (host == null)
            HeatSource.radiate(this);
        Tu ambient = AmbientTable.at(level, worldPosition);
        ThermalBody above = host != null ? host
                : io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(level.getBlockEntity(worldPosition.relative(heatFacing()))) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body ? body.host() : null;
        // What the body above takes in its own Heat.tick, under the same condition it applies.
        if (temperature > ambient.value() && above != null)
            Heat.warm(this, -ThermalTuning.FIRE_CONDUCTANCE.workPerTickPerTu()
                    * (temperature - above.getTemperature().value()));
        Heat.tick(this, ambient, ambient, false);
        if (powered && above != null && temperature > above.getTemperature().value()
                && level instanceof net.minecraft.server.level.ServerLevel server && server.getGameTime() % 20 == 0) {
            io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.running(server, worldPosition, 20);
            if (io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.work(server, worldPosition, 20))
                return;
        }

        float excess = temperature - serviceTemperature().value();
        if (excess > 0f) {
            condition = Math.max(ElectricMachineTuning.COIL_CONDITION_FLOOR, condition - ElectricMachineTuning.COIL_WEAR_PER_TU_EXCESS * excess);
            setChanged();
        }
    }

    // --- HeatSource ---------------------------------------------------------------------------

    @Override
    public net.minecraft.core.Direction heatFacing() {
        return HeatSource.facingOf(getBlockState());
    }

    @Override
    public Tu getFireTu() {
        return new Tu(temperature);
    }

    // --- Wearing ------------------------------------------------------------------------------

    @Override
    public float getCondition() {
        return condition;
    }

    @Override
    public void corrode(float amount) {
        condition = Math.max(ElectricMachineTuning.COIL_CONDITION_FLOOR, condition - amount);
        setChanged();
    }

    @Override
    public boolean isRunning() {
        return powered;
    }

    // --- ThermalBody --------------------------------------------------------------------------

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
        return new ThermalMass(figures.get("Mass", ElectricMachineTuning.COIL_MASS.workPerTu()));
    }

    @Override
    public Conductance getLeak() {
        return ElectricMachineTuning.COIL_LEAK;
    }

    // --- persistence --------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Temperature", temperature);
        tag.putFloat("Condition", condition);
        figures.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Temperature"))
            temperature = tag.getFloat("Temperature");
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
        figures.load(tag, registries);
    }
}

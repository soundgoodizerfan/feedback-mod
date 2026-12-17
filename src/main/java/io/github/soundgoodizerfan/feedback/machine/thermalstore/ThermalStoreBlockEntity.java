// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.thermalstore;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Catchup;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureStore;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The grid's bulk store (grid spec 2.3): a huge thermal mass that holds heat, not electricity. It is a body like the Hearth
 * ({@link HeatSource#at} under it is the fire that charges it: a coil, an arc head, a heat exchanger or a firebox) and a fire to
 * what stands on it, so a Boiler set on top draws it down into steam for the turbine. It adds no rule of its own: the round trip
 * is whatever the fire's contact, the leak to air and the boiler's own losses leave, which is poor by construction. It cannot get
 * hotter than what charges it, and it cools toward ambient at {@link VesselTuning#THERMAL_STORE_LEAK}.
 */
public class ThermalStoreBlockEntity extends BlockEntity implements io.github.soundgoodizerfan.feedback.core.multiblock.Pooled, ThermalBody, HeatSource {

    private float temperature = ThermalTuning.AMBIENT_TU.value();
    private final Catchup offline = new Catchup();

    private final FigureStore figures = new FigureStore();

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        figures.set(input.get(FDataComponents.BLOCK_FIGURES.get()), input.get(FModular.BUILD.get()), input.get(FModular.FIGURES.get()));
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        figures.collect(components);
    }

    public ThermalStoreBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.THERMAL_STORE.get(), pos, state);
    }

    /** One temperature for the whole joined store, held by its first block. */
    @Override
    public Tu getTemperature() {
        return new Tu(lead().temperature);
    }

    @Override
    public void setTemperature(Tu tu) {
        lead().temperature = tu.value();
    }

    /** Volume stores heat: the members' masses add. */
    @Override
    public ThermalMass getThermalMass() {
        float sum = 0f;
        for (ThermalStoreBlockEntity m : members())
            sum += m.figures.get("Mass", VesselTuning.THERMAL_STORE_MASS.workPerTu());
        return new ThermalMass(sum);
    }

    /** Surface loses it: the mean block's leak over the exposed faces, so a cube keeps heat and a long run leaks. */
    @Override
    public Conductance getLeak() {
        float sum = 0f;
        var all = members();
        for (ThermalStoreBlockEntity m : all)
            sum += m.figures.get("Leak", VesselTuning.THERMAL_STORE_LEAK.workPerTickPerTu());
        return new Conductance(sum / all.size() * area());
    }

    // --- joined ----------------------------------------------------------------------------

    private static final io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule JOIN = io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule.all(
            io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning.JOINED_MAX_BLOCKS, io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure::new);
    private io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure;

    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule join() {
        return JOIN;
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure) {
        this.structure = structure;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.load(this);
    }

    @Override
    public void setRemoved() {
        io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.remove(this);
        super.setRemoved();
    }

    private io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure joined() {
        return structure instanceof io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure j && !j.cells().isEmpty() ? j : null;
    }

    private ThermalStoreBlockEntity lead() {
        var j = joined();
        return j != null && j.leader() instanceof ThermalStoreBlockEntity b ? b : this;
    }

    private java.util.List<ThermalStoreBlockEntity> members() {
        var j = joined();
        if (j == null)
            return java.util.List.of(this);
        var out = new java.util.ArrayList<ThermalStoreBlockEntity>();
        for (var p : j.cells())
            if (p instanceof ThermalStoreBlockEntity b)
                out.add(b);
        return out;
    }

    /** Faces touching no other member, over six: 1 alone, and the square-cube law's surface for a joined body. */
    private float area() {
        var j = joined();
        return j == null ? 1f : j.exposed() / 6f;
    }

    @Override
    public float pooledTemperature() {
        return temperature;
    }

    @Override
    public void setPooledTemperature(float tu) {
        temperature = tu;
    }

    @Override
    public Tu getFireTu() {
        return getTemperature();
    }

    public void tickServer() {
        if (level == null || lead() != this)
            return;
        Tu ambient = AmbientTable.at(level, worldPosition);
        // Charged by whatever heats any member: the hottest reaches it, and the area it touches is how many blocks are reached.
        Tu fireTu = ambient;
        var all = members();
        float[] fires = new float[all.size()];
        for (int i = 0; i < fires.length; i++) {
            fires[i] = HeatSource.at(level, all.get(i)).value();
            if (fires[i] > fireTu.value())
                fireTu = new Tu(fires[i]);
        }
        float contact = 0f;
        for (float f : fires)
            if (fireTu.value() > ambient.value())
                contact += Math.max(0f, Math.min(1f, (f - ambient.value()) / (fireTu.value() - ambient.value())));
        long away = offline.take(level);
        if (away > 0L)
            Catchup.settle(this, HeatSource.spanAt(level, this, away), ambient, away);
        Heat.tick(this, fireTu, ambient, fireTu.value() > ambient.value(), contact);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Temperature", temperature);
        figures.save(tag, registries);
        offline.save(tag, level);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        figures.load(tag, registries);
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        offline.load(tag);
    }
}

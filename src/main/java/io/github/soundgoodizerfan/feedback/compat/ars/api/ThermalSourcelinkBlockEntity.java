// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.ArrayList;
import java.util.List;


import io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure;
import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Pooled;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Turns heat into Source: an Ars sourcelink that is also a thermal body. Heat it takes in from whatever fires any member leaves through its
 * exposed faces, and each crystal set in the body turns a share of that flow into Source, which Ars's own sourcelink tick sends to jars in
 * range. So the difference with the surroundings is what pays: a wet or iced face sheds more, hot country sheds less, and a lump sheds less a
 * block than a slab. Output is held under {@link #PER_HEATED} for each member that has a fire under it, half of what a Source Hearth burns, so
 * the two never make a free loop. Past the crystal's service temperature it cracks, gives less, and crumbles if taken out.
 *
 * Shortcut: no catch-up across unloaded time, as the Source Hearth has none.
 */
final class ThermalSourcelinkBlockEntity extends CrystalSourcelinkBlockEntity implements Pooled, ThermalBody {

    /** Source a Work of heat shed gives through a whole crystal. */
    private static final float SOURCE_PER_WORK = 0.001f;
    /** Times a face's own leak that water or ice against it adds. */
    private static final float WET_LEAK = 4f;
    /** Condition a crystal loses a tick past its service temperature. */
    private static final float CRACK_PER_TICK = 0.0001f;

    private float temperature = ThermalTuning.AMBIENT_TU.value();
    private float cooling = 1f;

    public ThermalSourcelinkBlockEntity(BlockPos pos, BlockState state) {
        super(Sourcelinks.THERMAL_ENTITY.get(), pos, state);
    }

    @Override
    void drive() {
        if (lead() != this)
            return;
        var all = members();
        Tu ambient = AmbientTable.at(level, worldPosition);
        Tu hottest = ambient;
        float[] fires = new float[all.size()];
        int heated = 0;
        for (int i = 0; i < fires.length; i++) {
            fires[i] = HeatSource.at(level, all.get(i)).value();
            if (fires[i] > ambient.value())
                heated++;
            if (fires[i] > hottest.value())
                hottest = new Tu(fires[i]);
        }
        float contact = 0f;
        for (float fire : fires)
            if (fire > ambient.value())
                contact += Math.min(1f, (fire - ambient.value()) / (hottest.value() - ambient.value()));
        if (level.getGameTime() % 20 == 0)
            cooling = cooling(all);
        Heat.tick(this, hottest, ambient, hottest.value() > ambient.value(), contact);
        produce(all, ambient.value(), heated);
        setChanged();
    }

    private void produce(List<ThermalSourcelinkBlockEntity> all, float ambient, int heated) {
        float t = lead().temperature;
        float share = 0f;
        for (ThermalSourcelinkBlockEntity m : all) {
            var made = m.material();
            if (made != null && t > made.thermal().serviceTemperature().get().value())
                m.wear(CRACK_PER_TICK);
            share += m.share();
        }
        float shed = Math.max(0f, t - ambient) * getLeak().workPerTickPerTu();
        float made = Math.min(MOST * heated, SOURCE_PER_WORK * shed * share / all.size());
        give(made);
        for (ThermalSourcelinkBlockEntity m : all)
            m.show(made > 0f);
    }

    /** The mean over members of what their surroundings add to their leak: 1 dry, more with water or ice against faces. */
    private float cooling(List<ThermalSourcelinkBlockEntity> all) {
        float sum = 0f;
        for (ThermalSourcelinkBlockEntity m : all) {
            int wet = 0;
            for (Direction d : Direction.values()) {
                BlockPos at = m.worldPosition.relative(d);
                if (level.getFluidState(at).is(FluidTags.WATER) || level.getBlockState(at).is(BlockTags.ICE))
                    wet++;
            }
            sum += 1f + WET_LEAK * wet / 6f;
        }
        return sum / all.size();
    }

    // --- one body ---

    @Override
    public Tu getTemperature() {
        return new Tu(lead().temperature);
    }

    @Override
    public void setTemperature(Tu tu) {
        lead().temperature = tu.value();
    }

    @Override
    public ThermalMass getThermalMass() {
        return new ThermalMass(VesselTuning.THERMAL_STORE_MASS.workPerTu() * 0.25f * members().size());
    }

    @Override
    public Conductance getLeak() {
        var j = joined();
        return new Conductance(ThermalTuning.VESSEL_LEAK.workPerTickPerTu() * (j == null ? 1f : j.exposed() / 6f) * lead().cooling);
    }

    private static final JoinRule JOIN = JoinRule.all(VesselTuning.JOINED_MAX_BLOCKS, JoinedStructure::new);
    private Structure structure;

    @Override
    public JoinRule join() {
        return JOIN;
    }

    @Override
    public Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(Structure structure) {
        this.structure = structure;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        Multiblocks.load(this);
    }

    @Override
    public void setRemoved() {
        Multiblocks.remove(this);
        super.setRemoved();
    }

    private JoinedStructure joined() {
        return structure instanceof JoinedStructure j && !j.cells().isEmpty() ? j : null;
    }

    private ThermalSourcelinkBlockEntity lead() {
        var j = joined();
        return j != null && j.leader() instanceof ThermalSourcelinkBlockEntity b ? b : this;
    }

    private List<ThermalSourcelinkBlockEntity> members() {
        var j = joined();
        if (j == null)
            return List.of(this);
        var out = new ArrayList<ThermalSourcelinkBlockEntity>();
        for (var p : j.cells())
            if (p instanceof ThermalSourcelinkBlockEntity b)
                out.add(b);
        return out;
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
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Temperature", temperature);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
    }
}

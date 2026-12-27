// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.induction;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.ElectricMachineTuning;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleBlockEntity;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.process.Mixture;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An induction furnace coil around a crucible: a changing field heats the metal in the vessel directly, with no flame and no smoke,
 * up to {@link ElectricMachineTuning#INDUCTION_CEILING_TU}.
 *
 * <h2>A fire that is an electrical sink, and picky</h2>
 * It is a {@link HeatSource} facing the vessel, like the arc head, but {@link #heats} is true only while the crucible there holds
 * metal (a held item whose material is a metal, or any molten metal): an empty crucible or bare ceramic is not heated, because there
 * is nothing for the field to couple to. The field follows the power the line delivers through a small thermal mass, so a sag lowers
 * it and cutting the supply lets it die away. It draws current only while there is a charge.
 */
public class InductionCoilBlockEntity extends ElectricNode implements HeatSource, io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody {

    private float fieldTu = ThermalTuning.AMBIENT_TU.value();
    private float power;
    private boolean charged;
    private long checkedAt = Long.MIN_VALUE / 2;

    public InductionCoilBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.INDUCTION_COIL.get(), pos, state);
    }

    // --- sink ---------------------------------------------------------------------------------

    @Override
    public Role role() {
        return Role.SINK;
    }

    @Override
    public float wantedAmps() {
        return charged ? ElectricMachineTuning.INDUCTION_COIL_AMPS : 0f;
    }

    @Override
    public VoltageBand ratedBand() {
        return VoltageBand.MV;
    }

    @Override
    public void onResolved(VoltageBand band, float eu, float amps, float wanted, boolean blocked) {
        super.onResolved(band, eu, amps, wanted, blocked);
        float full = ElectricTuning.PACKET_MV_EU * ElectricMachineTuning.INDUCTION_COIL_AMPS;
        power = eu > 0f && amps > 0f ? Math.min(1f, eu * amps / full) : 0f;
    }

    // --- the charge ---------------------------------------------------------------------------

    /** Whether the crucible at {@code target} holds metal. */
    private static boolean holdsMetal(Level level, BlockPos target) {
        if (!(level.getBlockEntity(target) instanceof CrucibleBlockEntity vessel))
            return false;
        var materials = MaterialTable.get().materials();
        for (ItemStack held : vessel.getContents())
            if (Induction.isMetal(held))
                return true;
        for (var fluid : vessel.moltenFluids())
            if (Mixture.fluidMaterial(materials, fluid).map(materials::get)
                    .filter(m -> m.kind().filter(k -> k == Material.Kind.METAL).isPresent()).isPresent())
                return true;
        return false;
    }

    @Override
    public Tu getTemperature() {
        return new Tu(fieldTu);
    }

    @Override
    public void setTemperature(Tu tu) {
        fieldTu = tu.value();
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.ThermalMass getThermalMass() {
        return ElectricMachineTuning.INDUCTION_COIL_MASS;
    }

    public void tickServer() {
        if (level == null)
            return;
        // The metal search walks the material table, so it is looked at a few times a second, not every tick.
        long now = level.getGameTime();
        if (now - checkedAt >= ElectricMachineTuning.INDUCTION_CHARGE_CHECK_TICKS || now < checkedAt) {
            checkedAt = now;
            charged = holdsMetal(level, worldPosition.relative(heatFacing()));
        }
        float ambient = AmbientTable.at(level, worldPosition).value();
        float target = charged ? ambient + (ElectricMachineTuning.INDUCTION_CEILING_TU.value() - ambient) * power : ambient;
        // The field is driven electrically, not by flame: a grip of 1 Work/t/Tu on the target it is driven to.
        io.github.soundgoodizerfan.feedback.core.thermal.Heat.tick(this, new Tu(target), new Tu(ambient), true, 1f / ThermalTuning.FIRE_CONDUCTANCE.workPerTickPerTu());
        fieldTu = Math.max(ambient, fieldTu);
    }

    // --- HeatSource ---------------------------------------------------------------------------

    @Override
    public Direction heatFacing() {
        return HeatSource.facingOf(getBlockState());
    }

    @Override
    public boolean heats(Level level, io.github.soundgoodizerfan.feedback.core.port.PortAddress target) {
        return charged && target.pos().equals(worldPosition.relative(heatFacing()));
    }

    @Override
    public Tu getFireTu() {
        return new Tu(fieldTu);
    }

    // --- persistence --------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Field", fieldTu);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fieldTu = tag.contains("Field") ? tag.getFloat("Field") : ThermalTuning.AMBIENT_TU.value();
    }
}

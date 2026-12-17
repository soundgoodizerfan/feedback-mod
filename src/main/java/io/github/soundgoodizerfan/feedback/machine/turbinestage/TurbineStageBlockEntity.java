// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.turbinestage;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.machine.steamengine.SteamEngineBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One rotor stage of a multistage turbine: a steam engine that works on cooler steam than a lone turbine (it is built for the tail of the
 * expansion), pulls the previous stage's exhaust through the same neighbour pull and exhausts a drop cooler to the next. It does nothing
 * with no blades; blades are any item stamped with a material, set in by hand. The last stages run on steam so cool it is wet: below
 * {@code STAGE_WET_TU} droplets pit the blades, a harder blade (a higher yield strength) wearing slower. Wear only from that misuse, and
 * the output falls with the blades' condition.
 */
public class TurbineStageBlockEntity extends SteamEngineBlockEntity implements Part {

    @Nullable
    private Structure structure;
    private ItemStack blades = ItemStack.EMPTY;
    private int lastStep = 10;

    public TurbineStageBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.TURBINE_STAGE.get(), pos, state, VesselTuning.STEAM_TURBINE_TANK_MB);
    }

    @Override protected float minTu() { return StageTuning.STAGE_MIN_TU; }
    @Override protected float bandTu() { return VesselTuning.STEAM_TURBINE_BAND_TU; }
    @Override protected int bands() { return VesselTuning.STEAM_TURBINE_BANDS; }
    @Override protected int mbPerTick() { return VesselTuning.STEAM_TURBINE_MB_PER_TICK; }
    @Override protected float exhaustDropTu() { return VesselTuning.STEAM_TURBINE_EXHAUST_DROP_TU; }
    @Override protected Rpm workingRpm() { return VesselTuning.STEAM_TURBINE_RPM; }
    @Override protected Su fullCapacity() { return new Su(StageTuning.STAGE_CAPACITY_SU * bladeCondition()); }
    @Override protected io.github.soundgoodizerfan.feedback.core.unit.Inertia inertia() { return VesselTuning.STEAM_TURBINE_INERTIA; }
    @Override protected boolean runs() { return hasBlades(); }

    // --- blades ---------------------------------------------------------------------------------

    public boolean insertBlades(ItemStack stack) {
        if (!blades.isEmpty() || stack.isEmpty() || !stack.has(FModular.FILL.get()))
            return false;
        blades = stack.split(1);
        setChanged();
        return true;
    }

    public ItemStack takeBlades() {
        ItemStack out = blades;
        blades = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    public boolean hasBlades() {
        return !blades.isEmpty();
    }

    public float bladeCondition() {
        return hasBlades() ? blades.getOrDefault(FDataComponents.TOOL_CONDITION.get(), 1f) : 0f;
    }

    /** Whether the steam now in this stage is wet: warm enough to run on but under the line where droplets form. */
    public boolean wet() {
        return getTank().getFluidAmount() > 0 && getTank().temperature().value() < StageTuning.STAGE_WET_TU;
    }

    /** Once per level tick from the structure: wet steam pits the blades; a harder blade wears slower. */
    void wear() {
        if (!hasBlades() || !wet())
            return;
        var made = blades.get(FModular.FILL.get());
        Material m = made == null ? null : MaterialTable.get().materials().get(made.material());
        float yield = m == null ? 0f : m.mechanical().yieldStrength().map(st -> st.value()).orElse(0f);
        float condition = Math.max(StageTuning.STAGE_BLADE_FLOOR, bladeCondition() - StageTuning.STAGE_WET_WEAR_PER_TICK / (1f + yield / StageTuning.STAGE_YIELD_REF));
        blades.set(FDataComponents.TOOL_CONDITION.get(), condition);
        setChanged();
        // The ledger re-reads capacity only when it steps, so tell it when the condition has moved a tenth.
        int step = Math.round(condition * 10f);
        if (step != lastStep) {
            lastStep = step;
            loadChanged();
        }
    }

    // --- Part -----------------------------------------------------------------------------------

    private Direction.Axis axis() {
        return getBlockState().getValue(io.github.soundgoodizerfan.feedback.machine.steamengine.SteamEngineBlock.FACING).getAxis();
    }

    @Override
    public String role() {
        return TurbineStageStructure.STAGE;
    }

    @Override
    public boolean connects(Direction face) {
        return face.getAxis() == axis();
    }

    @Override
    public RoleRule rule() {
        return TurbineStageStructure.of(axis());
    }

    @Nullable
    @Override
    public Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(@Nullable Structure structure) {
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (hasBlades())
            tag.put("Blades", blades.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        blades = tag.contains("Blades") ? ItemStack.parseOptional(registries, tag.getCompound("Blades")) : ItemStack.EMPTY;
    }
}

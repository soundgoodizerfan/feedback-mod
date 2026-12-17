// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.shaftfurnace;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.machine.bellows.Blown;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A furnace's tuyere, a side part of its stack: air from a bellows against it ({@link Blown}) or hydrogen from a pipe, each held in a small
 * buffer the hearth draws from. More tuyeres blow more at once.
 */
public class TuyereBlockEntity extends BlockEntity implements Part, Blown {

    @Nullable
    private Structure structure;
    private float air;
    private final FluidTank hydrogen = new FluidTank(ShaftFurnaceTuning.TUYERE_H2_MAX, stack -> stack.is(FTags.HYDROGEN_GASES)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    public TuyereBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.TUYERE.get(), pos, state);
    }

    @Override
    public void addAir(Mb added) {
        air = Math.min(ShaftFurnaceTuning.TUYERE_AIR_MAX, air + added.value());
        setChanged();
    }

    /** Takes a tick's air; whether the buffer had it. */
    boolean blowAir() {
        if (air < ShaftFurnaceTuning.AIR_PER_TICK)
            return false;
        air -= ShaftFurnaceTuning.AIR_PER_TICK;
        return true;
    }

    int hydrogen() {
        return hydrogen.getFluidAmount();
    }

    void drainHydrogen(int mb) {
        hydrogen.drain(mb, IFluidHandler.FluidAction.EXECUTE);
    }

    public IFluidHandler handler() {
        return hydrogen;
    }

    // --- Part -----------------------------------------------------------------------------------

    @Override
    public String role() {
        return ShaftFurnaceStructure.TUYERE;
    }

    @Override
    public boolean connects(Direction face) {
        return true;
    }

    @Override
    public RoleRule rule() {
        return ShaftFurnaceStructure.RULE;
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
        tag.putFloat("Air", air);
        tag.put("Hydrogen", hydrogen.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        air = tag.getFloat("Air");
        hydrogen.readFromNBT(registries, tag.getCompound("Hydrogen"));
    }
}

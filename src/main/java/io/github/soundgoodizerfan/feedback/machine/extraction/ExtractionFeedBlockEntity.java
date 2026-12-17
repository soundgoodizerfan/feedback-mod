// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.extraction;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The bottom of an extraction column: a spent rod and hydrochloric acid go in, plutonium comes out. The stages above it (the structure
 * counts them) say how much of the rod's plutonium is recovered: each stage takes half of what is left, so {@code 1 - 0.5^stages}. One stage
 * is the crude path of the vessel row (three nuggets a rod). The rod dissolves for {@code EXTRACTION_TICKS}, held up (not wasted) while the
 * output slot is full or the acid is short.
 */
public class ExtractionFeedBlockEntity extends BlockEntity implements Part {

    private static final ResourceLocation PLUTONIUM = ResourceLocation.fromNamespaceAndPath("feedback", "plutonium_nugget");

    @Nullable
    private Structure structure;
    private int progress;
    private int stages;

    /** Slot 0 takes a spent rod, slot 1 holds what came out (nothing can be put into it). */
    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.is(FTags.SPENT_FUEL);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final FluidTank acid = new FluidTank(ExtractionTuning.ACID_TANK_MB, stack -> stack.is(FTags.REPROCESSING_ACID)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    public ExtractionFeedBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.EXTRACTION_FEED.get(), pos, state);
    }

    public ItemStackHandler items() {
        return items;
    }

    public FluidTank acid() {
        return acid;
    }

    public int stages() {
        return stages;
    }

    public int progress() {
        return progress;
    }

    /** Once per level tick from the structure: dissolve, and recover by the stages above. */
    public void run(Level level, int stageCount) {
        stages = stageCount;
        ItemStack rod = items.getStackInSlot(0);
        ItemStack out = items.getStackInSlot(1);
        if (rod.isEmpty() || acid.getFluidAmount() < ExtractionTuning.ACID_MB_PER_ROD
                || (!out.isEmpty() && out.getCount() + ExtractionTuning.NUGGETS_PER_ROD > out.getMaxStackSize())) {
            progress = 0;
            return;
        }
        if (++progress < ExtractionTuning.EXTRACTION_TICKS)
            return;
        progress = 0;
        acid.drain(ExtractionTuning.ACID_MB_PER_ROD, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        items.extractItem(0, 1, false);
        float expected = ExtractionTuning.NUGGETS_PER_ROD * (1f - (float) Math.pow(0.5, stageCount));
        int count = (int) expected + (level.random.nextFloat() < expected - (int) expected ? 1 : 0);
        if (count > 0) {
            ItemStack made = new ItemStack(BuiltInRegistries.ITEM.get(PLUTONIUM), count);
            items.insertItem(1, made, false);
        }
    }

    // --- Part -----------------------------------------------------------------------------------

    @Override
    public String role() {
        return ExtractionStructure.FEED;
    }

    @Override
    public boolean connects(Direction face) {
        return face.getAxis() == Direction.Axis.Y;
    }

    @Override
    public RoleRule rule() {
        return ExtractionStructure.RULE;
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
        tag.put("Items", items.serializeNBT(registries));
        tag.put("Acid", acid.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        acid.readFromNBT(registries, tag.getCompound("Acid"));
        progress = tag.getInt("Progress");
    }
}

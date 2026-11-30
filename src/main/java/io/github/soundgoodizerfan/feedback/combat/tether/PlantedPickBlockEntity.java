// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.tether;

import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The tool a planted pick is, kept whole with everything on it. */
public class PlantedPickBlockEntity extends PitonBlockEntity {

    private ItemStack tool = ItemStack.EMPTY;

    public PlantedPickBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.PLANTED_PICK.get(), pos, state);
    }

    public ItemStack tool() {
        return tool;
    }

    public void setTool(ItemStack stack) {
        tool = stack;
        lineChanged();
    }

    /** The tool, leaving none: it is dropped once. */
    public ItemStack takeTool() {
        ItemStack out = tool;
        tool = ItemStack.EMPTY;
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!tool.isEmpty())
            tag.put("Tool", tool.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tool = ItemStack.parseOptional(registries, tag.getCompound("Tool"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        if (!tool.isEmpty())
            tag.put("Tool", tool.save(registries));
        return tag;
    }
}

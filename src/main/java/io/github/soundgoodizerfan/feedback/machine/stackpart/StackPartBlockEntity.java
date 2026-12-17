// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.stackpart;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The block entity of a {@link StackPartBlock}: a {@link Part} whose role, rule and faces come from its block. */
public class StackPartBlockEntity extends BlockEntity implements Part {

    @Nullable
    private Structure structure;

    public StackPartBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.STACK_PART.get(), pos, state);
    }

    private StackPartBlock block() {
        return (StackPartBlock) getBlockState().getBlock();
    }

    @Override
    public String role() {
        return block().role();
    }

    @Override
    public boolean connects(Direction face) {
        return block().connects(face);
    }

    @Override
    public RoleRule rule() {
        return block().rule();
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
}

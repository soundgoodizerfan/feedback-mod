// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.dam;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** The bottom of a dam stack and a rotation source: the runner turns at a set speed with a supply of {@code SU_PER_HEAD} for every block of head. */
public class TurbineHouseBlockEntity extends RotationNode implements Part {

    @Nullable
    private Structure structure;
    private int head;
    private boolean wet;

    public TurbineHouseBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.TURBINE_HOUSE.get(), pos, state);
    }

    /** From the structure each tick: the head over the runner and whether the intake has water. The ledger is told only when either changes. */
    void feed(int newHead, boolean newWet) {
        if (newHead == head && newWet == wet)
            return;
        head = newHead;
        wet = newWet;
        loadChanged();
    }

    public int head() {
        return head;
    }

    public boolean wet() {
        return wet;
    }

    @Override
    public Rpm getGeneratedRpm() {
        return wet && head > 0 ? DamTuning.RUNNER_RPM : ZERO_RPM;
    }

    @Override
    public Su getCapacitySu() {
        return wet && head > 0 ? new Su(DamTuning.SU_PER_HEAD * head) : NO_SU;
    }

    // --- Part -----------------------------------------------------------------------------------

    @Override
    public String role() {
        return DamStructure.HOUSE;
    }

    @Override
    public boolean connects(Direction face) {
        return face.getAxis() == Direction.Axis.Y;
    }

    @Override
    public RoleRule rule() {
        return DamStructure.RULE;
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

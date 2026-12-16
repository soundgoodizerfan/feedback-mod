// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.adapter;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.core.rotation.Rotatable;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPorts;
import io.github.soundgoodizerfan.feedback.machine.dynamo.DynamotorBlock;
import io.github.soundgoodizerfan.feedback.machine.dynamo.DynamotorBlockEntity;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A motor flanged onto a machine's shaft end: electricity at that face turns the machine's shaft. */
public class MotorFittingItem extends AdapterFittingItem {

    public MotorFittingItem(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean fits(Level level, AdaptedBlockEntity host, Direction side) {
        BlockState state = host.getBlockState();
        // The face must take a shaft, and nothing turning may already sit against it.
        return RotationPorts.of(host) != null && state.getBlock() instanceof Rotatable rotatable && rotatable.hasShaftTowards(level, host.getBlockPos(), state, side)
                && RotationPorts.at(level, host.getBlockPos().relative(side)) == null;
    }

    @Override
    ElectricNode createNode(AdaptedBlockEntity host, Direction side, ItemStack stack) {
        var state = FBlocks.DYNAMOTOR.get().defaultBlockState().setValue(DynamotorBlock.FACING, side)
                .setValue(DynamotorBlock.MODE, DynamotorBlock.Mode.MOTOR);
        DynamotorBlockEntity motor = new DynamotorBlockEntity(host.getBlockPos(), state);
        motor.applyComponentsFromItemStack(stack);
        motor.mountedOn(host);
        return motor;
    }
}

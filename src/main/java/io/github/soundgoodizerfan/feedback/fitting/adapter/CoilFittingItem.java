// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.adapter;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.machine.boiler.BoilerBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.coil.CoilBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselCore;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A Heating Coil clamped onto a vessel: electricity at that face becomes heat in the vessel. */
public class CoilFittingItem extends AdapterFittingItem {

    public CoilFittingItem(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean fits(Level level, RotationNode host, Direction side) {
        // The vessels whose tick reads a fitted element: the furnaces, the crucible and the boiler.
        return host instanceof ThermalVesselBlockEntity || host instanceof CrucibleBlockEntity || host instanceof BoilerBlockEntity;
    }

    @Override
    ElectricNode createNode(RotationNode host, Direction side, ItemStack stack) {
        var state = FBlocks.HEATING_COIL.get().defaultBlockState().setValue(BlockStateProperties.FACING, side.getOpposite());
        CoilBlockEntity coil = new CoilBlockEntity(host.getBlockPos(), state);
        coil.applyComponentsFromItemStack(stack);
        coil.mountedOn((ThermalVesselCore) host);
        return coil;
    }
}

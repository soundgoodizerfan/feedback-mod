// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * The fluid type of every Feedback fluid: a vanilla bucket filled with it becomes that fluid's {@link FluidBuckets bucket}
 * (the stock lookup goes through the fluid's {@code BaseFlowingFluid} properties, which none of the fluid registers set).
 */
public class BucketedFluidType extends FluidType {

    public BucketedFluidType(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack getBucket(FluidStack stack) {
        return FluidBuckets.filled(stack.getFluid());
    }
}

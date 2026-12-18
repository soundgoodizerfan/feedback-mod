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

    /** An ester is named from the acid and the alcohol it was made of. */
    @Override
    public net.minecraft.network.chat.Component getDescription(FluidStack stack) {
        String pair = stack.get(FDataComponents.ESTER.get());
        if (pair == null || !pair.contains("|"))
            return super.getDescription(stack);
        String[] ids = pair.split("\\|");
        return net.minecraft.network.chat.Component.translatable("fluid.feedback.ester.named", name(ids[0]), name(ids[1]));
    }

    private static net.minecraft.network.chat.Component name(String id) {
        var fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(net.minecraft.resources.ResourceLocation.parse(id));
        return fluid.getFluidType().getDescription();
    }

    @Override
    public ItemStack getBucket(FluidStack stack) {
        return FluidBuckets.filled(stack.getFluid());
    }
}

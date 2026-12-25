// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.jei;

import io.github.soundgoodizerfan.feedback.compat.Interop;

import mezz.jei.api.ingredients.IIngredientHelper;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import net.neoforged.neoforge.fluids.FluidStack;

/**
 * {@link ModNameMixin} for fluids. JEI's fluid helper leaves {@code getDisplayModId} to the interface default (read in its 19.54, 19.71
 * and 19.76 bytecode), so there is nothing to inject into: this adds the method, and repeats the default for every other fluid.
 */
@Pseudo
@Mixin(targets = "mezz.jei.library.plugins.vanilla.ingredients.fluid.FluidIngredientHelper", remap = false)
public abstract class FluidModNameMixin {

    @SuppressWarnings("unchecked")
    public String getDisplayModId(Object ingredient) {
        String name = ingredient instanceof FluidStack stack ? Interop.brand(stack.getFluid()) : null;
        return name != null ? name : ((IIngredientHelper<Object>) (Object) this).getResourceLocation(ingredient).getNamespace();
    }
}

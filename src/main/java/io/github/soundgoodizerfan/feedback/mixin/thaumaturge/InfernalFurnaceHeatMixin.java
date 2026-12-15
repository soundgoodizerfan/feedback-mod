// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.thaumaturge;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Infernal Furnace runs on vis, not fuel, and looks up a smelting recipe for what it is given. Its fire is a stated one
 * ({@link ForeignHeatTuning#INFERNAL_FURNACE_TU}): an item is smelted only if it becomes something else at that heat, and comes out at it.
 *
 * <p>Taken from Thaumaturge: the class and {@code getCookingRecipe} names as the injection point. Rejected: its recipe lookup.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.content.infernalfurnace.BlockEntityInfernalFurnace", remap = false)
public abstract class InfernalFurnaceHeatMixin {

    @Inject(method = "getCookingRecipe", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$byHeat(ItemStack input, CallbackInfoReturnable<Optional<AbstractCookingRecipe>> cir) {
        var level = ((BlockEntity) (Object) this).getLevel();
        if (level == null || level.isClientSide()) {
            cir.setReturnValue(Optional.empty());
            return;
        }
        cir.setReturnValue(ForeignHeat.smeltsAt(level, input, ForeignHeatTuning.INFERNAL_FURNACE_TU, "Thaumaturge Infernal Furnace"));
    }
}

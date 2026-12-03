// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.artifacts;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Optional;

/**
 * The Pickaxe Heater swaps a mined ore's drop by smelting recipe. Here the drop comes out at the heater's heat, changed only if the thermal
 * rows change it there.
 *
 * <p>Taken from Artifacts (13.2.5): the class and method names and its smelting lookup as an injection point. Rejected: the recipe swap.
 */
@Pseudo
@Mixin(targets = "artifacts.event.ArtifactHooks", remap = false)
public abstract class PickaxeHeaterMixin {

    @Redirect(method = "applySmeltOresAbility", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"),
            require = 0)
    private static Optional<?> feedback$byHeat(RecipeManager recipes, RecipeType<?> type, RecipeInput input, Level level) {
        return ForeignHeat.dropAt(level, input, ForeignHeatTuning.PICKAXE_HEATER_TU, "Pickaxe Heater");
    }
}

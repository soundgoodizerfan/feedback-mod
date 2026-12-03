// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.malum;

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
 * Malum's Rite of Smelting turns blocks by recipe. Here it puts a set heat on them, and the thermal rows decide.
 *
 * <p>Taken: the class and method names and its smelting recipe lookup as an injection point. Rejected: the recipe swap.
 */
@Pseudo
@Mixin(targets = "com.sammy.malum.common.spiritrite.effect.infernal.BlockSmeltingRiteEffect", remap = false)
public abstract class SmeltingRiteMixin {

    @Redirect(method = "applyEffect", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"), require = 0)
    private Optional<?> feedback$byHeat(RecipeManager recipes, RecipeType<?> type, RecipeInput input, Level level) {
        return ForeignHeat.blockAt(level, input, ForeignHeatTuning.SMELTING_RITE_TU, "Rite of Smelting");
    }
}

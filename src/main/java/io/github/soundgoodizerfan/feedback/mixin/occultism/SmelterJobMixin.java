// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.occultism;

import io.github.soundgoodizerfan.feedback.compat.occultism.SpiritHeat;
import io.github.soundgoodizerfan.feedback.process.LooseCooking;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Optional;

/**
 * Smelter spirits read the vanilla cooking recipes with no heat at all. Here they work the thermal rows their own rank's heat reaches.
 *
 * <p>Taken from Occultism: the class, {@code update}, {@code onInit}, the {@code itemsToPickUp} list, the superclass's {@code entity} field
 * and the recipe lookups as an injection point. Rejected: its recipe choice.
 */
@Pseudo
@Mixin(targets = "com.klikli_dev.occultism.common.entity.job.SmelterJob", remap = false)
public abstract class SmelterJobMixin {

    @Shadow
    protected List<Ingredient> itemsToPickUp;

    @Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"),
            require = 0)
    private Optional<?> feedback$byHeat(RecipeManager recipes, RecipeType<?> type, RecipeInput input, Level level) {
        return SpiritHeat.recipe(this, type, input, level);
    }

    @Inject(method = "onInit", at = @At("TAIL"), require = 0)
    private void feedback$pickUpRows(CallbackInfo ci) {
        itemsToPickUp.addAll(LooseCooking.looseInputs());
    }
}

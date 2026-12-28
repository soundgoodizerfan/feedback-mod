// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.twilightforest;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.process.LooseCooking;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The fiery pickaxe swaps each drop for its smelting result. Here a drop comes out at the pickaxe's heat, changed only if the thermal rows
 * change it there.
 *
 * <p>Taken from Twilight Forest (4.8.3345): the class and method names as an injection point. Rejected: the recipe swap and its experience.
 */
@Pseudo
@Mixin(targets = "twilightforest.loot.modifiers.FieryToolSmeltingModifier", remap = false)
public abstract class FieryPickMixin {
    @Inject(method = "doApply", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$byHeat(ObjectArrayList<ItemStack> loot, LootContext context, CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir) {
        ForeignHeat.took("Twilight Forest fiery pickaxe");
        ObjectArrayList<ItemStack> out = new ObjectArrayList<>(loot.size());
        for (ItemStack stack : loot)
            out.add(LooseCooking.instant(context.getLevel(), stack, ForeignHeatTuning.FIERY_TOOL_TU));
        cir.setReturnValue(out);
    }
}

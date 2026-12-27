// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.irons;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Alchemist Cauldron counts any liquid in it as boiling. Here it boils only when the temperature that reaches it boils water, and what is
 * in it brews faster the hotter that is ({@link ForeignHeat#boilRate}).
 *
 * <p>Taken from Iron's Spells 'n Spellbooks: the class name and {@code isBoiling} and the brewing time in {@code serverTick} as injection points. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.block.alchemist_cauldron.AlchemistCauldronTile", remap = false)
public abstract class AlchemistCauldronHeatMixin extends BlockEntity {

    protected AlchemistCauldronHeatMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "isBoiling", at = @At("RETURN"), cancellable = true, require = 0)
    private void feedback$boils(CallbackInfoReturnable<Boolean> cir) {
        Level level = getLevel();
        if (level != null && cir.getReturnValueZ()) {
            ForeignHeat.took("Iron's Alchemist Cauldron");
            cir.setReturnValue(ForeignHeat.boils(level, getBlockPos()));
        }
    }

    @ModifyExpressionValue(method = "serverTick", at = @At(value = "CONSTANT", args = "intValue=100"), require = 0)
    private static int feedback$brewTime(int ticks, Level level, BlockPos pos, @Local ItemStack brewing) {
        // an empty slot has no time to work out; at a rate of zero the time is without end
        return brewing.isEmpty() ? ticks : Math.round(ticks / ForeignHeat.boilRate(level, pos));
    }
}

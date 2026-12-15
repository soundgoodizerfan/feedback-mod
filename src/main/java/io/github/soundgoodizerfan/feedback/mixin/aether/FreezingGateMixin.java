// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.aether;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A world block holds no heat, so the Aether's block freezing asks the cold that reaches it: the block under the freezer's reach turns only if the
 * source doing the freezing is a Feedback source colder than the freezing point of water. Anything else that freezes through the same call
 * (no Feedback cold behind it) is left as the Aether has it.
 *
 * <p>Taken from the Aether: the {@code FreezingBlock.freezeFromRecipe} call as the injection point.
 */
@Pseudo
@Mixin(targets = "com.aetherteam.aether.block.FreezingBlock", remap = false)
public interface FreezingGateMixin {

    @Inject(method = "freezeFromRecipe(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)I", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$cold(Level level, BlockPos pos, BlockPos origin, BlockState source, int flag, CallbackInfoReturnable<Integer> cir) {
        if (level.getBlockEntity(origin) instanceof HeatSource cold) {
            ForeignHeat.took("Aether block freezing");
            if (cold.getFireTu().value() > ForeignHeatTuning.FREEZES_TU.value())
                cir.setReturnValue(0);
        }
    }
}

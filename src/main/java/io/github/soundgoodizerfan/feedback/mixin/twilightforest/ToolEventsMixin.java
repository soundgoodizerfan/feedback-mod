// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.twilightforest;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.twilight.GiantDig;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Twilight Forest tells its giant and mazebreaker pickaxes by item class, which no modular tool is. Here a tool whose head carries the perk
 * counts too: it digs the giant volume, and is not worn sixteen times over by mazestone.
 *
 * <p>Taken from Twilight Forest (4.8.3345): the method names as injection points. Rejected: nothing of its rule, only the class test.
 */
@Pseudo
@Mixin(targets = "twilightforest.events.ToolEvents", remap = false)
public abstract class ToolEventsMixin {
    @Inject(method = "damageNonMazebreakerToolsMore", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$mazebreaker(BlockEvent.BreakEvent event, CallbackInfo ci) {
        if (ModularTraits.has(event.getPlayer().getMainHandItem(), "mazebreak"))
            ci.cancel();
    }

    @Inject(method = "canHarvestWithGiantPick", at = @At("HEAD"), cancellable = true, require = 0)
    private static void feedback$giantDig(Player player, BlockState state, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!ModularTraits.has(player.getMainHandItem(), "giant_dig"))
            return;
        ForeignHeat.took("Twilight Forest giant dig");
        GiantDig.mark(player);
        cir.setReturnValue(EventHooks.doPlayerHarvestCheck(player, state, player.level(), pos));
    }
}

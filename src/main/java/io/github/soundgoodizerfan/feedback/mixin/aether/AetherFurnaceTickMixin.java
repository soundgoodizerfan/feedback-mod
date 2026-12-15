// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.aether;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Aether's furnaces share one static tick (a copy of the vanilla furnace's). The freezer keeps a temperature of its own, so it is
 * stepped on either side of that tick ({@link ForeignHeat.Stepped}); the Altar, which shares it, keeps none and is left alone.
 *
 * <p>Taken from the Aether: the class and method names as injection points.
 */
@Pseudo
@Mixin(targets = "com.aetherteam.aether.blockentity.AbstractAetherFurnaceBlockEntity", remap = false)
public abstract class AetherFurnaceTickMixin {

    @Inject(method = "serverTick", at = @At("HEAD"), require = 0)
    private static void feedback$before(Level level, BlockPos pos, BlockState state, @Coerce AbstractFurnaceBlockEntity self, CallbackInfo ci) {
        ForeignHeat.step(self, false);
    }

    @Inject(method = "serverTick", at = @At("TAIL"), require = 0)
    private static void feedback$after(Level level, BlockPos pos, BlockState state, @Coerce AbstractFurnaceBlockEntity self, CallbackInfo ci) {
        ForeignHeat.step(self, true);
    }
}

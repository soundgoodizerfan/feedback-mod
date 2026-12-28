// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.twilightforest;

import io.github.soundgoodizerfan.feedback.compat.twilight.TwilightHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Their drying rack runs a fixed timer whatever the weather. Here the air round it sets the pace ({@link TwilightHeat#dries}), as it does
 * for Feedback's own rack.
 *
 * <p>Taken from Twilight Forest (4.8.3345): the class, field and method names as injection points. Rejected: the fixed time.
 */
@Pseudo
@Mixin(targets = "twilightforest.block.entity.DryingRackBlockEntity", remap = false)
public abstract class DryingRackMixin implements TwilightHeat.Rack {
    @Shadow
    protected int dryTime;

    @Shadow
    public abstract ItemStack getTheItem();

    @Override
    public ItemStack feedbackHung() {
        return getTheItem();
    }

    @Override
    public void feedbackDry(int ticks) {
        dryTime += ticks;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private static void feedback$byAir(Level level, BlockPos pos, BlockState state, @Coerce BlockEntity self, CallbackInfo ci) {
        if (!level.isClientSide && self instanceof TwilightHeat.Rack rack && !TwilightHeat.dries(level, pos, rack))
            ci.cancel();
    }
}

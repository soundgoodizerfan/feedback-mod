// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.thaumaturge;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Arcane Bellows speeds only furnaces. It also blows air into a Feedback fire it faces: heat, not speed.
 *
 * <p>Taken from Thaumaturge: the class name and {@code boostFurnace} as an injection point. Rejected: its progress boost for our fires.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.content.essentia.bellows.BlockEntityBellows", remap = false)
public abstract class ArcaneBellowsMixin {

    @Inject(method = "boostFurnace", at = @At("HEAD"), require = 0)
    private void feedback$blow(Level level, BlockPos target, CallbackInfo ci) {
        ForeignHeat.blow(level, target, ForeignHeatTuning.ARCANE_BELLOWS_AIR, "Arcane Bellows");
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.malum;

import io.github.soundgoodizerfan.feedback.compat.malum.MalumCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Malum's infernal furnace rite casts {@code AbstractFurnaceBlockEntity}, which no Feedback furnace is. Where the block in its reach is a
 * thermal vessel the rite warms it instead ({@link MalumCompat#quickenVessel}).
 *
 * <p>Taken from Malum (1.8.2): the class and method names as an injection point, and the rite's {@code impact} figure. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.sammy.malum.common.spiritrite.effect.infernal.FurnaceAccelerationRiteEffect", remap = false)
public abstract class FurnaceRiteMixin {

    @Inject(method = "applyEffect(Lnet/minecraft/server/level/ServerLevel;Lcom/sammy/malum/common/entity/activator/BlockRiteEffectActivatorEntity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;F)V",
            at = @At("HEAD"), require = 0)
    private void feedback$vessel(ServerLevel level, @Coerce Object activator, BlockState state, BlockPos pos, float impact, CallbackInfo ci) {
        MalumCompat.quickenVessel(level, pos, impact);
    }
}

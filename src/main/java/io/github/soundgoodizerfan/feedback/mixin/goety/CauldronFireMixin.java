// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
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
 * The Witch's Cauldron asks the block below it for fire by class. Here the temperature that reaches it answers instead: it works over
 * anything that boils water.
 *
 * <p>Taken from Goety (MIT part): the private method name {@code checkFire} as an injection point. Rejected: its block class test.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.blocks.entities.BrewCauldronBlockEntity", remap = false)
public abstract class CauldronFireMixin extends BlockEntity {

    protected CauldronFireMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "checkFire", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$boils(CallbackInfoReturnable<Boolean> cir) {
        Level level = getLevel();
        if (level != null) {
            ForeignHeat.took("Goety Witch's Cauldron");
            cir.setReturnValue(ForeignHeat.boils(level, getBlockPos()));
        }
    }
}

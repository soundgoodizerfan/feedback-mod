// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A heated Witch's Cauldron hurts the creature in it as often as a creature can be hurt. Here the temperature says how often
 * ({@link ForeignHeat#scalds}), at the same pace as Iron's Blood Cauldron.
 *
 * <p>Taken from Goety (MIT part): the class name and the {@code hurt} call in {@code entityInside} as an injection point. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.blocks.BrewCauldronBlock", remap = false)
public abstract class CauldronScaldMixin {

    @WrapOperation(method = "entityInside", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), require = 0)
    private boolean feedback$scalds(Entity entity, DamageSource source, float amount, Operation<Boolean> original,
            BlockState state, Level level, BlockPos pos) {
        ForeignHeat.took("Goety Witch's Cauldron scald");
        return ForeignHeat.scalds(level, pos, entity, 10) && original.call(entity, source, amount);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.irons;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Blood Cauldron, and an empty cauldron on its way to being one, cook a creature only over a lit campfire. Here they do when the
 * temperature that reaches them boils water.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks: the class name and {@code attemptCookEntity}'s campfire test as an injection point. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.block.BloodCauldronBlock", remap = false)
public abstract class BloodCauldronHeatMixin {

    @WrapOperation(method = "attemptCookEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/CampfireBlock;isLitCampfire(Lnet/minecraft/world/level/block/state/BlockState;)Z"), require = 0)
    private static boolean feedback$boils(BlockState below, Operation<Boolean> original, BlockState state, Level level, BlockPos pos) {
        ForeignHeat.took("Iron's Blood Cauldron");
        return ForeignHeat.boils(level, pos);
    }
}

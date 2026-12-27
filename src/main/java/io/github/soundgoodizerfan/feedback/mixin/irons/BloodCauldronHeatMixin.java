// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.irons;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Blood Cauldron, and an empty cauldron on its way to being one, cook a creature only over a lit campfire, once a second and once in two.
 * Here the temperature that reaches them says how often ({@link ForeignHeat#boilRate}): both ask twice as often as they did
 * ({@link CauldronBloodingMixin} for the empty one), and the rate picks which of those take.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks: the class name, {@code attemptCookEntity}'s campfire test and {@code entityInside}'s interval as injection points. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.block.BloodCauldronBlock", remap = false)
public abstract class BloodCauldronHeatMixin {

    @ModifyExpressionValue(method = "entityInside", at = @At(value = "CONSTANT", args = "intValue=20"), require = 0)
    private int feedback$twiceAsOften(int ticks) {
        return ticks / 2;
    }

    @WrapOperation(method = "attemptCookEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/CampfireBlock;isLitCampfire(Lnet/minecraft/world/level/block/state/BlockState;)Z"), require = 0)
    private static boolean feedback$cooks(BlockState below, Operation<Boolean> original, BlockState state, Level level, BlockPos pos, Entity entity) {
        ForeignHeat.took("Iron's Blood Cauldron");
        int asked = state.is(Blocks.CAULDRON) ? 20 : 10;
        return ForeignHeat.beats(entity.tickCount / asked, ForeignHeat.boilRate(level, pos) / 2f) > 0;
    }
}

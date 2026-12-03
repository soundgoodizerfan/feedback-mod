// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import io.github.soundgoodizerfan.feedback.compat.ForeignCampfires;
import io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlock;
import io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A campfire in {@code feedback:foreign_campfires} is a plain vanilla campfire block; it gets Feedback's campfire entity and handling. */
@Mixin(CampfireBlock.class)
public abstract class CampfireTakeoverMixin {

    @Inject(method = "newBlockEntity", at = @At("HEAD"), cancellable = true)
    private void feedback$entity(BlockPos pos, BlockState state, CallbackInfoReturnable<BlockEntity> cir) {
        if (state.is(ForeignCampfires.TAG)) {
            io.github.soundgoodizerfan.feedback.Feedback.LOGGER.info("Foreign campfire {} at {} runs as a Feedback campfire", state.getBlock(), pos);
            cir.setReturnValue(new FeedbackCampfireBlockEntity(pos, state));
        }
    }

    @Inject(method = "getTicker", at = @At("HEAD"), cancellable = true)
    private <T extends BlockEntity> void feedback$ticker(Level level, BlockState state, BlockEntityType<T> type,
            CallbackInfoReturnable<BlockEntityTicker<T>> cir) {
        if (state.is(ForeignCampfires.TAG))
            cir.setReturnValue(FeedbackCampfireBlock.ticker(level, state, type));
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void feedback$use(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (state.is(ForeignCampfires.TAG))
            cir.setReturnValue(FeedbackCampfireBlock.use(held, level, pos, player, hand));
    }
}

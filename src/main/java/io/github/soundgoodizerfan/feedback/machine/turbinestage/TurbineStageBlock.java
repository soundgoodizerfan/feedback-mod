// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.turbinestage;

import io.github.soundgoodizerfan.feedback.machine.steamengine.SteamEngineBlock;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

/** A rotor stage: the steam engine's block (a shaft on its facing axis) with blades set in by hand and a stage's block entity. */
public class TurbineStageBlock extends SteamEngineBlock {

    public TurbineStageBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurbineStageBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof TurbineStageBlockEntity stage && !stage.hasBlades()) {
            if (!level.isClientSide ? stage.insertBlades(stack) : stack.has(FModular.FILL.get()))
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TurbineStageBlockEntity stage) {
            if (player.isShiftKeyDown() && stage.hasBlades())
                player.getInventory().placeItemBackInInventory(stage.takeBlades());
            else
                io.github.soundgoodizerfan.feedback.net.AimPayloads.report(player, pos, Component.translatable("message.feedback.turbine_stage",
                        stage.hasBlades() ? Math.round(stage.bladeCondition() * 100f) : 0, stage.wet() ? 1 : 0));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

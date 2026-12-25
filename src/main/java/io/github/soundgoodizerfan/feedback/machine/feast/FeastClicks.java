// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.feast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.prep.Plating;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Sneak-use with a container or a dish in the main hand sets it down on the block that was clicked. An event, because the container may be
 * any item a dish type takes (a bowl, a skewer, a flatbread, a lump of dough). A sneaking player's use also has to reach a placed dish,
 * where it eats or rolls: the game keeps it from any block while something is in the hand.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class FeastClicks {

    private FeastClicks() {
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (!player.isSecondaryUseActive() || player.isSpectator() || event.getUseBlock() == TriState.TRUE)
            return;
        if (level.getBlockState(event.getPos()).getBlock() instanceof FeastBlock) {
            event.setUseBlock(TriState.TRUE);
            return;
        }
        ItemStack held = event.getItemStack();
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getFace() == null || !Plating.container(level, held))
            return;
        BlockPos at = level.getBlockState(event.getPos()).canBeReplaced() ? event.getPos() : event.getPos().relative(event.getFace());
        if (!place(level, at, player, event, held))
            return;
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    private static boolean place(Level level, BlockPos at, Player player, PlayerInteractEvent.RightClickBlock event, ItemStack held) {
        BlockState feast = FBlocks.FEAST.get().defaultBlockState();
        if (!level.getBlockState(at).canBeReplaced() || !level.getFluidState(at).isEmpty() || !feast.canSurvive(level, at) || !level.mayInteract(player, at)
                || !player.mayUseItemAt(at, event.getFace(), held))
            return false;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(at, feast);
            if (level.getBlockEntity(at) instanceof FeastBlockEntity be)
                be.set(held);
            held.consume(1, player);
            level.playSound(null, at, SoundEvents.DECORATED_POT_PLACE, SoundSource.BLOCKS, 0.7f, 1.2f);
        }
        return true;
    }
}

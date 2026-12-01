// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.logistics;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.logistics.belt.BeltBlock;
import io.github.soundgoodizerfan.feedback.machine.tube.TubeStationBlock;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Lets the sneaking clicks logistics blocks answer reach them. Vanilla skips a block's own use when a sneaking player holds anything in
 * either hand (unless every held item bypasses), so a station's dye and Sort Gauge and a belt cell's slope change would never arrive.
 * Dyes are vanilla items and cannot say they bypass, so the block use is allowed here, for these pairs only.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class LogisticsClicks {

    private LogisticsClicks() {
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getEntity().isSecondaryUseActive())
            return;
        Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
        ItemStack main = event.getEntity().getMainHandItem(), off = event.getEntity().getOffhandItem();
        boolean station = block instanceof TubeStationBlock && (setsStation(main) || setsStation(off));
        // A belt cell takes a sneaking belt in the main hand as a change of slope.
        boolean slope = block instanceof BeltBlock && main.is(block.asItem());
        if (station || slope) {
            event.setUseBlock(TriState.TRUE);
            Feedback.LOGGER.debug("logistics: sneak use passed to {} at {} ({} / {})", block, event.getPos(), main.getItem(), off.getItem());
        }
    }

    private static boolean setsStation(ItemStack stack) {
        return stack.is(FItems.SORT_GAUGE.get()) || stack.getItem() instanceof DyeItem;
    }
}

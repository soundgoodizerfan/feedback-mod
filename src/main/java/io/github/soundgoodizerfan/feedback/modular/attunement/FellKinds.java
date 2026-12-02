// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * {@code fell} (Chainsaw, whose Apothic enchantment cut a whole tree): a log cut with the held part brings down the logs joined to it,
 * following the trunk and its branches (any block in {@code #minecraft:logs}, never by id), up to a count per level. Each extra log costs the tool one
 * point of wear, per use and never more than leaves it one point short of breaking. Machine heads read it as a deeper cut ({@link MachineKinds}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class FellKinds {

    /** Extra logs felled per level (placeholder, invented). */
    private static final int LOGS_PER_LEVEL = 6;

    private FellKinds() {
    }

    public static void register() {
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (!(event.getLevel() instanceof ServerLevel level) || player.isCreative() || !event.getState().is(BlockTags.LOGS))
            return;
        ItemStack held = player.getMainHandItem();
        int level0 = held.isEmpty() ? 0 : TideKinds.level(held, "fell");
        if (level0 <= 0)
            return;
        int limit = level0 * LOGS_PER_LEVEL;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(event.getPos());
        queue.add(event.getPos());
        int felled = 0;
        while (!queue.isEmpty() && felled < limit) {
            BlockPos at = queue.poll();
            for (BlockPos n : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                BlockPos p = n.immutable();
                if (felled >= limit || !seen.add(p) || !level.getBlockState(p).is(BlockTags.LOGS))
                    continue;
                if (held.getDamageValue() >= held.getMaxDamage() - 1)
                    return;
                level.destroyBlock(p, true, player);
                held.setDamageValue(Math.min(held.getMaxDamage() - 1, held.getDamageValue() + 1));
                felled++;
                queue.add(p);
            }
        }
    }
}

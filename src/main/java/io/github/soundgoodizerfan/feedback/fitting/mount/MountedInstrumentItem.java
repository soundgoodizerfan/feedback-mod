// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.mount;

import io.github.soundgoodizerfan.feedback.net.AimPayloads;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * An instrument that is read the same way held or mounted. Used on a block whose figure it reads, it reports before the block takes
 * the click; on any other block only once the block has had its turn (so a probe in hand still opens a door), and then it reads the
 * surroundings. A world reader used on nothing reads the air where the player stands.
 */
public abstract class MountedInstrumentItem extends Item implements Mountable {

    protected MountedInstrumentItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this).getPath());
    }

    /** Whether the clicked block has a figure of its own for this instrument, so reading it comes before the block's own use. */
    protected boolean claims(Mount mount) {
        return false;
    }

    private Mount probe(UseOnContext context, ItemStack stack) {
        return Mount.probe(context.getLevel(), context.getClickedPos(), context.getClickedFace(), stack, context.getHorizontalDirection());
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isSecondaryUseActive() || !claims(probe(context, stack)))
            return InteractionResult.PASS;
        return read(context, stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isSecondaryUseActive())
            return InteractionResult.PASS;
        return read(context, context.getItemInHand());
    }

    private InteractionResult read(UseOnContext context, ItemStack stack) {
        if (!context.getLevel().isClientSide)
            AimPayloads.report(context.getPlayer(), context.getClickedPos(), report(probe(context, stack)));
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!worldReader())
            return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            BlockPos at = player.blockPosition();
            Mount here = Mount.probe(level, at.below(), Direction.UP, stack, player.getDirection());
            if (!player.isSecondaryUseActive() || !cycleMode(here, player))
                AimPayloads.report(player, at, report(here));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.malum;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Spirit Gauge, an instrument: used on a creature it says in words whether its soul is whole, laid bare or spent; used on oneself (sneaking
 * or not) it says how much soul ward one holds. Words only: it gives no figure, and an instrument that gives figures is a later resolution.
 */
public class SpiritGaugeItem extends Item {

    public SpiritGaugeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!player.level().isClientSide)
            player.displayClientMessage(Component.translatable("message.feedback.spirit_gauge.soul." + MalumCompat.soulState(target)), true);
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            double ward = MalumCompat.ward(player);
            String word = ward < 0 ? "unknown" : ward <= 0 ? "none" : ward < 6 ? "thin" : "firm";
            player.displayClientMessage(Component.translatable("message.feedback.spirit_gauge.ward." + word), true);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}

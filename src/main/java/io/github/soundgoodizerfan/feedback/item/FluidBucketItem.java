// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * A vanilla-style bucket of one Feedback fluid: one item per fluid, made for every liquid by
 * {@link io.github.soundgoodizerfan.feedback.registry.FluidBuckets}. Emptying it returns a vanilla bucket, and
 * {@code BucketedFluidType} lets a vanilla bucket be filled with the fluid from any tank.
 * <p>
 * A fluid with no world block (everything but the molten metals) stays contained: the bucket fills and empties
 * through tanks but never sets the fluid down, since the placed block would be air and the contents lost.
 */
public class FluidBucketItem extends BucketItem {

    public FluidBucketItem(Fluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (content.defaultFluidState().createLegacyBlock().isAir())
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        return super.use(level, player, hand);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.feedback.fluid_bucket", content.getFluidType().getDescription());
    }

    @Override
    public String getDescriptionId() {
        return "item.feedback.fluid_bucket";
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.adapter;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.fitting.Fittable;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A fitting that gives a machine a second energy, made from the part that does the converting and carrying that part's design and
 * figures. Using it on a face of a machine that can take it mounts it there; the line connects to that face. A pry face takes it off.
 */
public abstract class AdapterFittingItem extends Item {

    protected AdapterFittingItem(Properties properties) {
        super(properties);
    }

    /** Whether {@code host} can take this fitting on {@code side}. */
    protected abstract boolean fits(Level level, RotationNode host, Direction side);

    /** A fresh node for this fitting on {@code side} of {@code host}, with the stack's figures on it. Not yet in a level. */
    abstract ElectricNode createNode(RotationNode host, Direction side, ItemStack stack);

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof RotationNode host))
            return InteractionResult.PASS;
        Direction side = context.getClickedFace();
        if (!host.adapters().at(side).isEmpty() || host instanceof Fittable fittable && fittable.hasSidedFitting(side) || !fits(level, host, side))
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            host.adapters().mount(side, stack);
            level.playSound(null, host.getBlockPos(), SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.8f, 1f);
            Player player = context.getPlayer();
            if (player != null && !player.getAbilities().instabuild)
                stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ModularTooltip.add(stack, tooltip);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.machine.glow.RadiationField;
import io.github.soundgoodizerfan.feedback.net.AimPayloads;

import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Two gold leaves in a jar: charged, they stand apart, and a radiation field bleeds the charge off. The cruder radiation instrument:
 * it answers only to a strong field, and in wide steps. It makes no sound.
 */
public class LeafDetectorItem extends MountedInstrumentItem {

    public LeafDetectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.RADIATION;
    }

    @Override
    public float resolution(Quantity quantity) {
        return ItemTuning.LEAF_DETECTOR_RESOLUTION;
    }

    @Override
    public float floor(Quantity quantity) {
        return ItemTuning.LEAF_DETECTOR_FLOOR_RU;
    }

    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        return RadiationField.at(mount.level(), mount.ahead());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide)
            AimPayloads.report(player, player.blockPosition(),
                    report(Mount.probe(level, player.blockPosition().below(), Direction.UP, stack, player.getDirection())));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}

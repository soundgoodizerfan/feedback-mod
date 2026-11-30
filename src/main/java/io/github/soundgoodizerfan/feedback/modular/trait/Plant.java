// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.entity.PlantedShield;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The tall rectangular shield: a sneaking use on the ground stands it there as cover ({@link PlantedShield}) and the
 * bearer walks away without it. Only a face of {@code min_size} or more is tall enough to stand.
 */
public final class Plant implements ModularTrait {

    private static final double REACH = 3;

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack shield, Params params) {
        if (!player.isShiftKeyDown() || ModularStacks.broken(shield) || !tall(shield, params))
            return InteractionResultHolder.pass(shield);
        var from = player.getEyePosition();
        BlockHitResult ground = level.clip(new ClipContext(from, from.add(player.getLookAngle().scale(REACH)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (ground.getType() != HitResult.Type.BLOCK || ground.getDirection() != net.minecraft.core.Direction.UP)
            return InteractionResultHolder.pass(shield);
        if (!level.isClientSide) {
            PlantedShield.stand(level, ground.getLocation(), player.getYRot(), shield.copy());
            player.setItemInHand(hand, ItemStack.EMPTY);
        }
        return InteractionResultHolder.sidedSuccess(ItemStack.EMPTY, level.isClientSide);
    }

    private static boolean tall(ItemStack shield, Params params) {
        ModularDesign design = ModularStacks.design(shield);
        if (design == null)
            return false;
        for (ModularDesign.Part p : design.parts())
            if (p.measures().axes().containsKey("face_size"))
                return p.axis("face_size", 0f) >= params.get("min_size", 0f);
        return false;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Skate blades (spec 9.6, exo boots addon): a runner under the sole. On a slippery block (friction above
 * {@code slip_friction}, the same figure the hobnails read) a wearer who is pushing gains {@code ice_boost} of their
 * horizontal speed each tick up to {@code max_glide} blocks a tick; on any firm block the blade skids and the wearer
 * loses {@code dry_drag} of horizontal speed each tick. The opposite of {@link Hobnails}. Worn: counts once.
 */
public final class SkateBlades implements ModularTrait {

    @Override
    public void onWornTick(Player wearer, ItemStack piece, Params params) {
        if (!wearer.onGround() || wearer.isInWater())
            return;
        Vec3 v = wearer.getDeltaMovement();
        double speed = Math.hypot(v.x, v.z);
        if (speed < 1.0e-3)
            return;
        BlockPos below = wearer.getBlockPosBelowThatAffectsMyMovement();
        boolean slick = wearer.level().getBlockState(below).getFriction(wearer.level(), below, wearer) > params.get("slip_friction", 0.9f);
        double scale;
        if (slick) {
            if (wearer.zza == 0f && wearer.xxa == 0f)
                return;
            double max = params.get("max_glide", 0.45f);
            if (speed >= max)
                return;
            scale = Math.min(1.0 + params.get("ice_boost", 0.06f), max / speed);
        } else {
            scale = 1.0 - params.get("dry_drag", 0.05f);
        }
        wearer.setDeltaMovement(v.x * scale, v.y, v.z * scale);
        wearer.hurtMarked = true;
    }
}

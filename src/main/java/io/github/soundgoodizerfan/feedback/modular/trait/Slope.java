// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The kite shield's slope: a projectile that meets the raised face at a slant (more than {@code glance} degrees off
 * square) skids off it, mirrored about the face with {@code keep} of its speed, to strike whoever is that way.
 */
public final class Slope implements ModularTrait {

    @Override
    public boolean onProjectileOnShield(Projectile projectile, LivingEntity blocker, ItemStack shield, Params params) {
        Vec3 face = blocker.getViewVector(1f).multiply(1, 0, 1).normalize();
        Vec3 velocity = projectile.getDeltaMovement();
        double into = -velocity.normalize().dot(face);
        // From behind it is no hit on the face; square on it is an ordinary block.
        if (into <= 0 || into > Math.cos(Math.toRadians(params.get("glance", 25f))))
            return false;
        Vec3 off = velocity.subtract(face.scale(2 * velocity.dot(face))).scale(params.get("keep", 0.7f));
        projectile.setDeltaMovement(off);
        projectile.setPos(projectile.position().add(face.scale(0.4)));
        projectile.hurtMarked = true;
        blocker.level().playSound(null, blocker.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8f, 1.4f);
        shield.hurtAndBreak(ModularStacks.cap(shield, 1), blocker, LivingEntity.getSlotForHand(blocker.getUsedItemHand()));
        return true;
    }
}

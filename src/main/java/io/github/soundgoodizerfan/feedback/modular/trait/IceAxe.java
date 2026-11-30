// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The bearded axe: hold use against a wall in the air and the beard catches it, the fall slowed to a slide of
 * {@code slide} blocks a tick; where the wall ends at head height it hauls the wielder over the ledge. The edge pays,
 * {@code wear_per_mu} points a half second for each hundred Mu hanging off it.
 *
 * <p>A player's movement belongs to their own client, which runs this tick too; the server only forgives the fall and
 * charges the wear.
 */
public final class IceAxe implements ModularTrait {

    private static final int HOLD = 72000;

    /** The horizontal way into a wall just ahead of {@code user} at {@code up} blocks over the feet, or null. */
    private static Vec3 wall(LivingEntity user, double up) {
        Vec3 look = Vec3.directionFromRotation(0, user.getYRot());
        var probe = user.getBoundingBox().move(look.x * 0.35, 0, look.z * 0.35);
        probe = probe.setMinY(user.getY() + up).setMaxY(user.getY() + up + 0.4);
        return user.level().noCollision(user, probe) ? null : look;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack axe, Params params) {
        return !player.onGround() && wall(player, 1.0) != null ? InteractionResultHolder.consume(axe) : InteractionResultHolder.pass(axe);
    }

    @Override
    public int useDuration(ItemStack weapon, Params params) {
        return HOLD;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack axe, int remaining, Params params) {
        Vec3 into = wall(user, 1.0);
        if (user.onGround() || into == null && wall(user, 0.1) == null)
            return;
        Vec3 v = user.getDeltaMovement();
        if (into == null) { // the wall ends below the chest: over the top
            user.setDeltaMovement(Vec3.directionFromRotation(0, user.getYRot()).scale(0.2).add(0, 0.42, 0));
            return;
        }
        double slide = -params.get("slide", 0.08f);
        if (v.y < slide) {
            user.setDeltaMovement(v.x * 0.5, slide, v.z * 0.5);
            user.fallDistance = 0;
            if (!level.isClientSide && user.tickCount % 10 == 0) {
                level.playSound(null, user.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.4f, 1.6f);
                int wear = Math.max(1, Math.round((BodyMass.of(user) + BodyMass.armour(user)) / 100f * params.get("wear_per_mu", 1f)));
                axe.hurtAndBreak(ModularStacks.cap(axe, wear), user,
                        user.getUsedItemHand() == InteractionHand.OFF_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
            }
        }
    }
}

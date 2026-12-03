// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.compat.irons.IronsGear;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** The one Iron's Spells relic ability that is not a spell: the thrown spear of its twilight gale, thrown as Iron's own entity. */
public final class IronsPerks {

    private IronsPerks() {
    }

    /** Hold use, let go: Iron's thrown spear flies with the build's attack damage; one wear, and a rest before the next. */
    public static final class Gale implements ModularTrait {

        private static final int HELD_TICKS = 8, REST_TICKS = 200, DURATION = 72000;

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack weapon, Params params) {
            if (!IronsGear.present() || player.getCooldowns().isOnCooldown(weapon.getItem()))
                return InteractionResultHolder.pass(weapon);
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(weapon);
        }

        @Override
        public int useDuration(ItemStack weapon, Params params) {
            return DURATION;
        }

        @Override
        public UseAnim useAnimation(ItemStack weapon, Params params) {
            return UseAnim.SPEAR;
        }

        @Override
        public void releaseUsing(ItemStack weapon, Level level, LivingEntity user, int remaining, Params params) {
            if (!(user instanceof ServerPlayer player) || DURATION - remaining < HELD_TICKS || !IronsGear.throwSpear(player, weapon))
                return;
            player.getCooldowns().addCooldown(weapon.getItem(), REST_TICKS);
            weapon.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
        }
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.potion.PotionItem;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Share Dose: the potion in either hand, whole, for the ally at arm's length; with none there, for the fighter, in one gulp. Main hand first. */
final class ShareDose {

    private ShareDose() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity friend = Casts.friend(p, RallyTuning.DOSE_REACH, e -> Allies.tends(p, e));
        LivingEntity who = friend == null ? p : friend;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack bottle = p.getItemInHand(hand);
            if (!(bottle.getItem() instanceof PotionItem) || !PotionItem.dose(who, bottle, 1f))
                continue;
            if (!p.getAbilities().instabuild) {
                bottle.shrink(1);
                ItemStack empty = new ItemStack(Items.GLASS_BOTTLE);
                if (bottle.isEmpty())
                    p.setItemInHand(hand, empty);
                else if (!p.getInventory().add(empty))
                    p.drop(empty, false);
            }
            p.swing(hand, true);
            Vec3 at = who.position().add(0, who.getBbHeight() * 0.8, 0);
            CastFx.sound(p.serverLevel(), at, SoundEvents.GENERIC_DRINK, 0.8f, 1.2f);
            CastFx.sound(p.serverLevel(), at, FSounds.CAST_MEND.get(), 0.6f, 1.3f);
            CastFx.gather(p.serverLevel(), at, 0x6BE06B, 0.8f, 6);
            return true;
        }
        return Casts.refuse(p, "share_dose");
    }
}

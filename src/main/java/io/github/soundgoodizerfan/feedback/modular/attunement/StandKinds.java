// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Stand (Loam: keeping form under stress) and Roll (Plastos: taking the deformation). Worn, {@code worn_stand} takes the knock off a
 * blow and leaves the damage whole; {@code worn_roll} gives with the blow: it is knocked further and hurts less. Teleports and pulls are not
 * knockback and are not touched. Nothing wears.
 *
 * <p>{@code bore} and {@code mould} (Bore / Mould) are the mining reading: a held head digs hard blocks faster and soft ones slower, or the
 * reverse, by how far the block's hardness lies from a pivot.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class StandKinds {

    /** Share of knockback a level of stand takes off (all of it at 3), and the extra a level of roll gives. [OPEN] until played */
    private static final float STAND_PER_LEVEL = 0.34f, ROLL_KNOCK_PER_LEVEL = 0.5f;
    /** Share of damage a level of roll takes off, and the most. [OPEN] until played */
    private static final float ROLL_CUT_PER_LEVEL = 0.1f, ROLL_CUT_MOST = 0.6f;
    /** Block hardness at which bore and mould dig at the plain rate (stone), and the share of speed a level moves per point of hardness away from it, and the bounds on the whole. [OPEN] until played */
    private static final float PIVOT = 1.5f, SPEED_PER_LEVEL_POINT = 0.2f, SPEED_LEAST = 0.25f, SPEED_MOST = 3f;

    private StandKinds() {
    }

    private static int worn(LivingEntity wearer, String kind) {
        int n = 0;
        for (ItemStack piece : GearKinds.worn(wearer))
            n += TideKinds.level(piece, kind);
        return n;
    }

    @SubscribeEvent
    public static void onKnock(LivingKnockBackEvent event) {
        LivingEntity wearer = event.getEntity();
        int stand = worn(wearer, "worn_stand"), roll = worn(wearer, "worn_roll");
        if (stand == 0 && roll == 0)
            return;
        float factor = Math.max(0f, 1f - stand * STAND_PER_LEVEL) * (1f + roll * ROLL_KNOCK_PER_LEVEL);
        event.setStrength(event.getStrength() * factor);
    }

    @SubscribeEvent
    public static void onHit(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide)
            return;
        int roll = worn(event.getEntity(), "worn_roll");
        if (roll > 0)
            event.setAmount(event.getAmount() * (1f - Math.min(ROLL_CUT_MOST, roll * ROLL_CUT_PER_LEVEL)));
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack held = event.getEntity().getMainHandItem();
        int bore = TideKinds.level(held, "bore") - TideKinds.level(held, "mould");
        if (bore == 0)
            return;
        float hardness = event.getState().getDestroySpeed(event.getEntity().level(), event.getPosition().orElse(net.minecraft.core.BlockPos.ZERO));
        if (hardness < 0f)
            return;
        float factor = 1f + bore * SPEED_PER_LEVEL_POINT * (hardness - PIVOT);
        event.setNewSpeed(event.getNewSpeed() * Math.max(SPEED_LEAST, Math.min(SPEED_MOST, factor)));
    }
}

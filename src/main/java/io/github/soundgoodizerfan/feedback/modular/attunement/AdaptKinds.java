// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Adapt (Brine: taking the shape of what meets it) and Aloof (Oleum: refusing to). The wearer, or the one who raises a shield, remembers the
 * type of the last hit it took for a short while. {@code worn_adapt}: a hit of that same type hurts less, a new type hurts more.
 * {@code worn_aloof}: a new type is cut, a repeat hurts more. The memory is two values on the entity ({@link #TYPE}, {@link #WHEN}) and is
 * only kept for an entity that wears or holds one of the two. Nothing wears.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class AdaptKinds {

    private static final String TYPE = "feedback_adapt_type", WHEN = "feedback_adapt_when";
    /** Ticks a hit's type is remembered. [OPEN] until played */
    private static final long MEMORY_TICKS = 600;
    /** Share of a hit a level moves it up or down, and how far the whole outfit can move it either way. [OPEN] until played */
    private static final float PER_LEVEL = 0.1f, LEAST = 0.4f, MOST = 1.6f;

    private AdaptKinds() {
    }

    private static int level(LivingEntity wearer, String kind) {
        int n = 0;
        for (ItemStack piece : GearKinds.worn(wearer))
            n += TideKinds.level(piece, kind);
        if (wearer.isBlocking())
            n += TideKinds.level(wearer.getUseItem(), kind);
        return n;
    }

    @SubscribeEvent
    public static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        int adapt = level(wearer, "worn_adapt"), aloof = level(wearer, "worn_aloof");
        if (adapt == 0 && aloof == 0)
            return;
        String type = event.getSource().typeHolder().getRegisteredName();
        CompoundTag memory = wearer.getPersistentData();
        long now = wearer.level().getGameTime();
        boolean repeat = memory.getString(TYPE).equals(type) && now - memory.getLong(WHEN) <= MEMORY_TICKS;
        float shift = (adapt - aloof) * PER_LEVEL;
        // Adapt cheapens a repeat and dearens a new type; aloof is the exact flip. The first hit has no memory and counts as new.
        float factor = 1f + (repeat ? -shift : shift);
        event.setAmount(event.getAmount() * Math.max(LEAST, Math.min(MOST, factor)));
        memory.putString(TYPE, type);
        memory.putLong(WHEN, now);
    }
}

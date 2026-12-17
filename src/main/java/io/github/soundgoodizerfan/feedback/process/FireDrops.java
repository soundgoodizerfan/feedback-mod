// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * A mob killed while burning drops its meat cooked, as vanilla's loot does by swapping in the cooked item. That swap carries no food state, and
 * a food with no state is raw by definition, so the drop would read "cooked chicken (raw)". It is stamped cooked through here. Not realistic, and kept
 * on purpose: the fire is a free oven for the kill.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class FireDrops {

    private FireDrops() {
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        Level level = event.getEntity().level();
        if (level.isClientSide || !event.getEntity().isOnFire())
            return;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.has(FDataComponents.FOOD_STATE.get()))
                continue;
            var entry = Cooking.find(level, stack);
            // Only the cooked form: the raw meat of a mob that dropped it on fire anyway stays raw.
            if (entry.isEmpty() || entry.get().cooked().isEmpty() || stack.getItem() != entry.get().cooked().get())
                continue;
            FoodState fresh = Cooking.fresh(entry.get(), level);
            FoodState done = new FoodState(1f, fresh.moisture(), 0f, fresh.toxin(), 0f, 0f, fresh.stamp(), fresh.tempTu(), 0f, 0f);
            stack.set(FDataComponents.FOOD_STATE.get(), done);
            Cooking.apply(stack, entry.get(), done);
        }
    }
}

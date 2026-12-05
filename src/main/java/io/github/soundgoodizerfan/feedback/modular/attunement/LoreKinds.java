// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * {@code lore} (Knowledge of the Ages, whose Apothic enchantment turned experience up): what the held part's work shows it is kept as experience.
 * A kill made with it and an ore broken with it drop more experience, a share per level up to a cap. It only scales what the world already
 * drops, so a block that gives no experience gives none, and the cap keeps the experience economy from running away. No wear.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class LoreKinds {

    /** Share of the dropped experience added per level, and the most that can be added (placeholders, invented). */
    private static final float PER_LEVEL = 0.2f, CAP = 1.0f, FORGET_CAP = 0.8f;

    private LoreKinds() {
    }

    public static void register() {
    }

    private static float share(Player player) {
        ItemStack held = player.getMainHandItem();
        // Lore adds to the experience a kill or an ore gives; forget, its flip, takes from it.
        int level = held.isEmpty() ? 0 : TideKinds.level(held, "lore") - TideKinds.level(held, "forget");
        return Math.max(-FORGET_CAP, Math.min(CAP, level * PER_LEVEL));
    }

    @SubscribeEvent
    public static void onKill(LivingExperienceDropEvent event) {
        Player killer = event.getAttackingPlayer();
        if (killer != null && event.getDroppedExperience() > 0)
            event.setDroppedExperience(Math.round(event.getDroppedExperience() * (1f + share(killer))));
    }

    @SubscribeEvent
    public static void onBreak(BlockDropsEvent event) {
        if (event.getDroppedExperience() > 0)
            event.setDroppedExperience(Math.round(event.getDroppedExperience() * (1f + (event.getBreaker() instanceof Player p ? share(p) : 0f))));
    }
}

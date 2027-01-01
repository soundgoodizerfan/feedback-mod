// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * A fighter's weapon that a cast has out of their pack (thrown on a line, set down as an emplacement). It rides on the player's own saved data, so a
 * crash cannot lose it, and is back in the pack on logout, death (where the death rules then have it), a change of dimension and the next login.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Stowed {

    static final String HARPOON = "feedback_stowed_harpoon", GUN = "feedback_stowed_gun";

    private Stowed() {
    }

    static void put(ServerPlayer p, String key, ItemStack stack) {
        take(p, key);
        if (!stack.isEmpty())
            p.getPersistentData().put(key, stack.save(p.registryAccess()));
    }

    /** What is stowed under {@code key} is now {@code stack}: a gun that has fired. */
    static void update(ServerPlayer p, String key, ItemStack stack) {
        if (!stack.isEmpty() && p.getPersistentData().contains(key))
            p.getPersistentData().put(key, stack.save(p.registryAccess()));
    }

    static ItemStack peek(ServerPlayer p, String key) {
        CompoundTag data = p.getPersistentData();
        return data.contains(key) ? ItemStack.parseOptional(p.registryAccess(), data.getCompound(key)) : ItemStack.EMPTY;
    }

    /** Gives it back: to the main hand if that is empty, else the pack, else at their feet, claimed. */
    static void take(ServerPlayer p, String key) {
        ItemStack stack = peek(p, key);
        p.getPersistentData().remove(key);
        if (stack.isEmpty())
            return;
        if (p.getMainHandItem().isEmpty())
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        else if (!p.getInventory().add(stack))
            Claim.drop(p.level(), p.position(), stack, p.getUUID());
    }

    private static void all(ServerPlayer p) {
        take(p, HARPOON);
        take(p, GUN);
    }

    /** Before the inventory drops, so the death's own rules cover it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            all(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            all(p);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            all(p);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            all(p);
    }
}

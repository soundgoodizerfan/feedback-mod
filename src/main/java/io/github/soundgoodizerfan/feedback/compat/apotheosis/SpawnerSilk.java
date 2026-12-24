// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.apotheosis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;

import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;

/**
 * A spawner can be lifted whole (Apothic Spawners, MIT, read at {@code 1.21}, commit {@code fa52d69}: {@code ApothSpawnerBlock} asks the tool's Silk
 * Touch level through {@code ItemStack.getEnchantmentLevel}). Modular tools carry no enchantments, so a tool with the {@code intact}
 * reading (yield's mirror, which a Silk Touch book converts to) answers that question with level 1 for Silk Touch. Taken: the
 * question and the config threshold it is compared with. Rejected: their spawner stats, runes and capturing code.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SpawnerSilk {

    private SpawnerSilk() {
    }

    /** Chance per level of a {@code mark} reading that a kill leaves the creature's spawn egg (placeholder, invented). */
    public static final float CAPTURE_CHANCE_PER_LEVEL = 0.02f;

    /**
     * Capturing: a kill made with a tool attuned {@code mark} (the head that picks its quarry out) may leave a spawn egg of what it killed, at a low
     * chance. Apothic Spawners' own capturing enchantment is an attunement-less enchantment; this is its place in Feedback. Only with the mod loaded.
     */
    @SubscribeEvent
    public static void onDrops(net.neoforged.neoforge.event.entity.living.LivingDropsEvent event) {
        if (!net.neoforged.fml.ModList.get().isLoaded("apothic_spawners") || event.getEntity().level().isClientSide)
            return;
        net.minecraft.world.item.ItemStack weapon = event.getSource().getWeaponItem();
        if (weapon == null || weapon.isEmpty())
            return;
        int level = 0;
        for (MaterialPerks.Attunement a : event.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity killer
                ? MaterialPerks.attunements(weapon, killer) : MaterialPerks.attunements(weapon))
            if (a.kind().equals("mark"))
                level += a.level();
        var egg = net.minecraft.world.item.SpawnEggItem.byId(event.getEntity().getType());
        if (level <= 0 || egg == null || event.getEntity().getRandom().nextFloat() >= level * CAPTURE_CHANCE_PER_LEVEL)
            return;
        var at = event.getEntity();
        event.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(at.level(), at.getX(), at.getY(), at.getZ(), new net.minecraft.world.item.ItemStack(egg)));
    }

    @SubscribeEvent
    public static void onLevel(GetEnchantmentLevelEvent event) {
        if (!ApothicCarry.loaded() && !net.neoforged.fml.ModList.get().isLoaded("apothic_spawners"))
            return;
        var target = event.getTargetEnchant();
        if (target == null || !target.is(Enchantments.SILK_TOUCH))
            return;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(event.getStack()))
            if (a.kind().equals("intact") && a.level() > 0) {
                event.getEnchantments().upgrade(target, 1);
                return;
            }
    }
}

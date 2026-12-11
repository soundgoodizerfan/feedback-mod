// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.item.BloomItem;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A purifier additive (a material with a {@code purify} figure, {@link Material.Additive}) held in one hand while a bloom is held in the other
 * and used takes slag out of the bloom: as many grades as the figure rounds to, the piece spent. A bloom with no slag, or no purifier, does
 * nothing. The mechanic is the contaminant it names (slag); nothing here names an item.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Purifying {

    private Purifying() {
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide)
            return;
        ItemStack held = event.getItemStack();
        ItemStack other = event.getEntity().getItemInHand(event.getHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (held.isEmpty() || !(other.getItem() instanceof BloomItem) || BloomItem.slag(other) <= 0)
            return;
        int grades = Math.round(Material.find(MaterialTable.get().materials(), held.getItem()).map(l -> l.material().additiveOrNone().purify()).orElse(0f));
        if (grades <= 0)
            return;
        GearBuild.Fill made = other.get(FModular.FILL.get());
        other.set(FModular.FILL.get(), made.withFlaw(Math.max(0, made.flaw() - grades)));
        held.shrink(1);
        event.getLevel().playSound(null, event.getEntity().blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
        event.setCanceled(true);
    }
}

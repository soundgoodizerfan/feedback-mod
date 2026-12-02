// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.List;
import java.util.Optional;

import com.hollingsworth.arsnouveau.common.block.tile.PotionJarTile;

import io.github.soundgoodizerfan.feedback.potion.PotionState;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The Potion Jar's input bridge. A jar takes only a vanilla potion bottle with potion contents, and a Feedback bottle holds a {@code PotionState}
 * instead, so right-clicking a jar with one pours the bottle in as the vanilla potion of the same single effect (the reverse of
 * {@code VanillaPotions.convert}: effect, amplifier and duration; the made-with solvent, taste and freshness do not go into the jar) and hands back a
 * glass bottle. A bottle with no effect is left alone.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): {@code PotionJarTile.canAccept/add} and the
 * 100-unit bottle measure its jar block uses. Rejected: its code, and any way to take a Feedback bottle's make out of a jar.
 */
final class ArsPotions {

    private static final int BOTTLE = 100;

    private ArsPotions() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(ArsPotions::pour);
    }

    private static void pour(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (event.getLevel().isClientSide || !stack.is(FItems.POTION.get()))
            return;
        PotionState state = stack.get(FDataComponents.POTION_STATE.get());
        if (state == null || state.effect().isEmpty() || !(event.getLevel().getBlockEntity(event.getPos()) instanceof PotionJarTile jar))
            return;
        Optional<net.minecraft.core.Holder.Reference<net.minecraft.world.effect.MobEffect>> effect = BuiltInRegistries.MOB_EFFECT.getHolder(state.effect().get());
        if (effect.isEmpty())
            return;
        PotionContents contents = new PotionContents(Optional.empty(), Optional.empty(),
                List.of(new MobEffectInstance(effect.get(), state.duration(), state.amplifier())));
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (!jar.canAccept(contents, BOTTLE))
            return;
        jar.add(contents, BOTTLE);
        if (!event.getEntity().hasInfiniteMaterials()) {
            stack.shrink(1);
            event.getEntity().addItem(new ItemStack(Items.GLASS_BOTTLE));
        }
    }
}

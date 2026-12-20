// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.village;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Takes the right-click on a villager or wandering trader away from vanilla's trade screen and opens ours. */
public final class VillageEvents {

    private VillageEvents() {
    }

    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide) // offers exist only on the server; it decides, the client predicts nothing
            return;
        if (!(event.getTarget() instanceof AbstractVillager m) || event.getItemStack().getItem() instanceof SpawnEggItem
                || !m.isAlive() || m.isSleeping())
            return;
        // A child, an unemployed villager, a nitwit and any profession with no goods table (another mod's guard or outlaw) have nothing to deal in;
        // vanilla's own reaction, or the mod that owns the villager, stands. So does an MCA tool in hand (villager editor and the like).
        if (VillageEconomy.noCounter(m) || io.github.soundgoodizerfan.feedback.compat.mca.McaCompat.ownsItemUse(m, event.getItemStack()))
            return;
        event.setCanceled(true);
        if (m.isTrading() && m.getTradingPlayer() != event.getEntity()) { // someone else is at the counter
            event.setCancellationResult(InteractionResult.sidedSuccess(false));
            return;
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(false));
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer sp)
            VillageEconomy.open(sp, m);
    }
}

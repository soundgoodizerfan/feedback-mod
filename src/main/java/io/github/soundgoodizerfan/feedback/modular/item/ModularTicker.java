// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;

/**
 * The one hook that bakes every modular item a player carries ({@link ModularStacks#tick}): a stack with no build becomes its type's starter,
 * and a stack whose figures are missing or stale is baked. It walks the pack, the armour slots and the off hand every tick (an
 * {@code instanceof} per slot; {@link ModularStacks#tick} itself skips a stack nothing changed on), and the Curios slots every
 * {@link #CURIO_PERIOD} ticks, since Curios does not call {@code inventoryTick} on what it holds. No item class carries its own copy, so a
 * new modular type is baked by implementing {@link Modular} and nothing else. Server side only. Stacks in a chest or a backpack are not
 * visited: they are baked the moment a pack takes them.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ModularTicker {
    private ModularTicker() {
    }

    /** Ticks between looks at the Curios slots; a curio is worn, so a second's delay is not seen. */
    private static final int CURIO_PERIOD = 10;

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        var level = player.level();
        Inventory inv = player.getInventory();
        for (List<ItemStack> list : List.of(inv.items, inv.armor, inv.offhand))
            for (ItemStack stack : list)
                if (stack.getItem() instanceof Modular)
                    ModularStacks.tick(stack, level);
        if (player.tickCount % CURIO_PERIOD == 0)
            CuriosApi.getCuriosInventory(player).ifPresent(curios ->
                    curios.findCurios(s -> s.getItem() instanceof Modular).forEach(r -> ModularStacks.tick(r.stack(), level)));
    }
}

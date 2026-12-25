// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import io.github.soundgoodizerfan.feedback.registry.FMenus;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * The Prep Table's menu: {@link PartBenchMenu} for food. The board ({@link PrepCounter}) cuts and kneads, the centre shapes a dough or
 * holds a dish a recipe card is written from. A knife takes the hammer's slot and loses a point per cut, shape and card.
 */
public class PrepTableMenu extends PartBenchMenu {

    /** Client-side open: the position comes in the open packet and the slots start empty. */
    public PrepTableMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(FMenus.PREP_TABLE.get(), ModularAssembly.Kind.DISH, id, inventory, new SimpleContainer(PrepTableBlockEntity.COUNTER_SIZE), buf.readBlockPos());
    }

    /** Server-side open. */
    public PrepTableMenu(int id, Inventory inventory, PrepTableBlockEntity table) {
        super(FMenus.PREP_TABLE.get(), ModularAssembly.Kind.DISH, id, inventory, table, table.getBlockPos());
    }
}

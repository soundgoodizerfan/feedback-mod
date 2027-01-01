// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.block.BellBlock;
import top.theillusivec4.curios.api.CuriosApi;

/** What can be sounded: a horn, an instrument or a bell. */
public final class Horns {

    private Horns() {
    }

    static boolean is(ItemStack stack) {
        if (stack.isEmpty())
            return false;
        return stack.getItem() instanceof InstrumentItem || stack.getUseAnimation() == UseAnim.TOOT_HORN
                || stack.getItem() instanceof BlockItem block && block.getBlock() instanceof BellBlock;
    }

    /** The first such thing {@code p} holds or wears, or empty. */
    public static ItemStack of(Player p) {
        for (EquipmentSlot slot : EquipmentSlot.values())
            if (is(p.getItemBySlot(slot)))
                return p.getItemBySlot(slot);
        return CuriosApi.getCuriosInventory(p).flatMap(inv -> inv.findFirstCurio(Horns::is))
                .map(top.theillusivec4.curios.api.SlotResult::stack).orElse(ItemStack.EMPTY);
    }
}

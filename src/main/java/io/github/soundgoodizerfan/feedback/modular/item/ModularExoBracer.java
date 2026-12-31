// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import java.util.List;

import io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack;
import io.github.soundgoodizerfan.feedback.suit.ExoSuit;
import io.github.soundgoodizerfan.feedback.suit.Wrist;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * The exo bracer: a modular curio that holds a battery. The battery is loaded and taken out in the inventory the way a bundle takes items
 * (click the bracer with a battery on the cursor to load it, click it with an empty cursor to take it out), worn or not. Its modules are
 * run by {@code suit/Wrist}.
 */
public class ModularExoBracer extends ModularCurio {

    public ModularExoBracer(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        ItemStack battery = ExoSuit.battery(stack);
        var state = BatteryStack.state(battery);
        tooltip.add((state == null ? Component.translatable("item.feedback.exo_bracer.no_battery")
                : Component.translatable("item.feedback.exo_bracer.battery", battery.getHoverName(), Math.round(BatteryStack.stateOfCharge(state) * 100f)))
                .withStyle(ChatFormatting.GRAY));
    }

    /** What the bracer owes its battery is written before the battery is handled. */
    private static void settle(Player player, ItemStack bracer) {
        if (player instanceof ServerPlayer p)
            Wrist.flush(p, bracer);
    }

    /** A battery on the cursor is loaded into the bracer in the slot (or swapped for the one in it); an empty cursor takes it out. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack bracer, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player) || !other.isEmpty() && !BatteryStack.is(other))
            return false;
        settle(player, bracer);
        ItemStack held = ExoSuit.battery(bracer).copy();
        if (other.isEmpty()) {
            if (held.isEmpty())
                return false;
            ExoSuit.setBattery(bracer, ItemStack.EMPTY);
            access.set(held);
            return true;
        }
        // one battery at a time: a stack of them keeps its rest, which only an empty bay allows
        if (other.getCount() > 1 && !held.isEmpty())
            return true;
        ExoSuit.setBattery(bracer, other.copyWithCount(1));
        if (other.getCount() > 1)
            other.shrink(1);
        else
            access.set(held);
        return true;
    }

    /** The bracer on the cursor takes a battery from the slot it is clicked on, or puts its own into an empty slot. */
    @Override
    public boolean overrideStackedOnOther(ItemStack bracer, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player))
            return false;
        ItemStack other = slot.getItem();
        if (!other.isEmpty() && !BatteryStack.is(other))
            return false;
        settle(player, bracer);
        ItemStack held = ExoSuit.battery(bracer).copy();
        if (other.isEmpty()) {
            if (held.isEmpty())
                return false;
            // a slot that takes no battery leaves it in the bracer
            if (!slot.mayPlace(held))
                return true;
            ExoSuit.setBattery(bracer, ItemStack.EMPTY);
            slot.safeInsert(held);
            return true;
        }
        if (other.getCount() > 1 && !held.isEmpty() || !slot.mayPickup(player))
            return true;
        ExoSuit.setBattery(bracer, other.copyWithCount(1));
        if (other.getCount() > 1)
            slot.remove(1);
        else
            slot.set(held);
        return true;
    }
}

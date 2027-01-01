// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack;
import io.github.soundgoodizerfan.feedback.modular.part.Quiver;
import io.github.soundgoodizerfan.feedback.suit.ExoSuit;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/** What the gear of {@code TeamCasts} has to have. {@link Features} asks here for what it does not know itself. */
final class TeamGear {

    private TeamGear() {
    }

    /** {@link Features#has}, on either side. */
    static boolean has(LivingEntity who, String feature) {
        if (!(who instanceof Player p))
            return false;
        return switch (feature) {
            case "suit_battery" -> suitBattery(p.getItemBySlot(EquipmentSlot.CHEST));
            case "bandolier_quiver" -> bandolier(ModularBackpack.wornStack(p))
                    || CuriosApi.getCuriosInventory(p).flatMap(inv -> inv.findFirstCurio(TeamGear::quiver)).isPresent();
            case "horn" -> !Horns.of(p).isEmpty();
            default -> false;
        };
    }

    /** {@link Features#carries}. */
    static boolean carries(ItemStack stack, String feature) {
        return switch (feature) {
            case "suit_battery" -> suitBattery(stack);
            case "bandolier_quiver" -> bandolier(stack) || quiver(stack);
            case "horn" -> Horns.is(stack);
            default -> false;
        };
    }

    /** A suit's chest with a battery in its bay. */
    private static boolean suitBattery(ItemStack chest) {
        return !chest.isEmpty() && ExoSuit.hasBay(chest) && !ModularStacks.broken(chest) && !ExoSuit.battery(chest).isEmpty();
    }

    private static boolean bandolier(ItemStack pack) {
        return !pack.isEmpty() && !ModularStacks.broken(pack) && ModularBackpack.fitted(pack, ModularBackpack.BANDOLIER);
    }

    private static boolean quiver(ItemStack stack) {
        return Quiver.is(stack) && !ModularStacks.broken(stack);
    }
}

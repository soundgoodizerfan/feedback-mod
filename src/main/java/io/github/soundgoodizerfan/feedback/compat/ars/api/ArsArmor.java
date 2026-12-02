// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.hollingsworth.arsnouveau.api.perk.ITickablePerk;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.perk.PerkInstance;
import com.hollingsworth.arsnouveau.api.util.PerkUtil;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.HostMaterials;
import io.github.soundgoodizerfan.feedback.modular.item.ModularArmor;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Mage armour converted: a Feedback armour piece counts as Ars Nouveau's own when a part of it is made of a material that names an Ars item
 * ({@link HostMaterials}: magebloom thread) or when it carries the {@code ars_nouveau:armor_perks} component, which conversion keeps from a
 * found piece (a converted piece's component patch is carried over whole). For such a piece Feedback gives what Ars's own armour class does
 * and a converted item loses: the max mana and mana regeneration attributes of its tier (30 and 1 a tier, a piece's own, the numbers Ars's
 * {@code AnimatedMagicArmor} adds), every attribute its perks grant, and the tick of its tickable perks while worn. Modifier ids are
 * Feedback's own.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): the armour perk component and holder, the perk
 * interfaces, the two mana attributes, and the figures of {@code AnimatedMagicArmor.getDefaultAttributeModifiers} (30 a tier, 1 a tier) as
 * interoperating numbers. Rejected: its armour class and models, set bonuses by item identity, and the repair perk's own ticking.
 */
final class ArsArmor {

    private static final String ARS = "ars_nouveau";

    private ArsArmor() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(ArsArmor::attributes);
        NeoForge.EVENT_BUS.addListener(ArsArmor::tick);
    }

    private static boolean ours(ItemStack stack) {
        return stack.getItem() instanceof ModularArmor && (PerkUtil.getPerkHolder(stack) != null || HostMaterials.any(stack, ARS));
    }

    private static void attributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ModularArmor armor) || !ours(stack))
            return;
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(armor.getType().getSlot());
        ArmorPerkHolder holder = PerkUtil.getPerkHolder(stack);
        int tier = holder == null ? 0 : holder.getTier();
        String piece = armor.getType().getName();
        event.addModifier(PerkAttributes.MAX_MANA, new AttributeModifier(Feedback.id("ars_max_mana_" + piece), 30 * (tier + 1), Operation.ADD_VALUE), group);
        event.addModifier(PerkAttributes.MANA_REGEN_BONUS, new AttributeModifier(Feedback.id("ars_mana_regen_" + piece), tier + 1, Operation.ADD_VALUE), group);
        if (holder == null)
            return;
        for (PerkInstance instance : holder.getPerkInstances(stack)) {
            ItemAttributeModifiers granted = instance.getPerk().applyAttributeModifiers(ItemAttributeModifiers.EMPTY, stack, instance.getSlot().value(), group);
            for (ItemAttributeModifiers.Entry entry : granted.modifiers())
                event.addModifier(entry.attribute(), entry.modifier(), entry.slot());
        }
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        for (ItemStack stack : player.getArmorSlots()) {
            if (!(stack.getItem() instanceof ModularArmor) || !ours(stack))
                continue;
            ArmorPerkHolder holder = PerkUtil.getPerkHolder(stack);
            if (holder == null)
                continue;
            for (PerkInstance instance : holder.getPerkInstances(stack))
                if (instance.getPerk() instanceof ITickablePerk tickable)
                    tickable.tick(stack, player.level(), player, instance);
        }
    }
}

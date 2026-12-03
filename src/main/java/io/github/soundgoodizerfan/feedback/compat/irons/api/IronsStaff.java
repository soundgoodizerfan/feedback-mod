// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;

import io.redspace.ironsspellbooks.item.weapons.StaffItem;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/**
 * Feedback's modular staff as an Iron's casting staff: a rod, a focus on its head and a grip. The rod's neutron absorption is what
 * "controls" it (cooldowns shorten), rod and focus lend school power by their capacity for each element, and the whole weighs in a blow.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons that use it as a dependency are permitted by its licence): its
 * {@code StaffItem} class as the item's base. Rejected: its staves' figures and art.
 */
public final class IronsStaff extends StaffItem implements Modular {

    private static final double COOLDOWN_PER_ABSORPTION = 0.25, COOLDOWN_MAX = 0.3, ROD_SCHOOL_SHARE = 0.5;
    private static final double DAMAGE_BASE = 2, DAMAGE_PER_MU = 0.8, DAMAGE_MAX = 8, SWING = -3.0;

    public IronsStaff(Item.Properties properties) {
        super(properties);
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(IronsStaff::attributes);
    }

    private static void attributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof IronsStaff))
            return;
        ModularDesign design = ModularStacks.design(stack);
        if (design == null || ModularStacks.broken(stack))
            return;
        Map<Holder<Attribute>, Double> shares = new LinkedHashMap<>();
        double mass = 0;
        var rod = IronsFigures.role(design, "rod");
        if (rod != null) {
            IronsFigures.schools(rod.material(), ROD_SCHOOL_SHARE, shares);
            IronsFigures.add(shares, "irons_spellbooks", "cooldown_reduction", Math.min(COOLDOWN_MAX,
                    rod.material().neutron().map(n -> n.absorption()).orElse(0f) * COOLDOWN_PER_ABSORPTION));
        }
        var focus = IronsFigures.role(design, "focus");
        if (focus != null)
            IronsFigures.schools(focus.material(), 1, shares);
        var figures = ModularStacks.figures(stack);
        if (figures != null)
            mass = figures.get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.MASS);
        IronsFigures.each(shares, (attribute, amount) -> event.addModifier(attribute, new AttributeModifier(Feedback.id("staff"), amount,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND));
        event.addModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                Math.min(DAMAGE_MAX, DAMAGE_BASE + DAMAGE_PER_MU * mass), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        event.addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, SWING,
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
    }

    /** A staff wears by what it strikes, as any carried weapon. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, java.util.function.Consumer<Item> onBroken) {
        return ModularStacks.cap(stack, amount);
    }

    @Override
    public Component getName(ItemStack stack) {
        return ModularStacks.name(stack, super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ModularTooltip.add(stack, lines);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        ModularStacks.tick(stack, level);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return 1;
    }
}

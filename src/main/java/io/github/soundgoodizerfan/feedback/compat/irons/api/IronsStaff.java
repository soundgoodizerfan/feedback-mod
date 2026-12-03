// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.MagicGear;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;

import io.redspace.ironsspellbooks.item.weapons.StaffItem;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
 * Feedback's modular staff as an Iron's casting staff: a rod, a focus head on it, a grip and an optional butt. What it is worth is
 * {@link MagicGear#staff}: the rod's neutron absorption shortens cooldowns and its length trades casting speed for school power and reach,
 * rod and focus lend school power by their capacity for each element, and the whole weighs in a blow.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons that use it as a dependency are permitted by its licence): its
 * {@code StaffItem} class as the item's base. Rejected: its staves' figures.
 */
public final class IronsStaff extends StaffItem implements Modular {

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
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (type == null || ModularStacks.broken(stack))
            return;
        var figures = ModularStacks.figures(stack);
        MagicGear.Stats stats = MagicGear.staff(design, type, ClientMaterials.known(), figures == null ? 0 : figures.get(ModularFigures.Fig.MASS));
        IronsFigures.each(stats.shares(), (attribute, amount) -> add(event, attribute, Feedback.id("staff"), amount,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        if (stats.mana() != 0)
            IronsFigures.attribute(MagicGear.MAX_MANA).ifPresent(a -> add(event, a, Feedback.id("staff"), stats.mana(), AttributeModifier.Operation.ADD_VALUE));
        if (stats.reach() != 0)
            add(event, Attributes.ENTITY_INTERACTION_RANGE, Feedback.id("staff_reach"), stats.reach(), AttributeModifier.Operation.ADD_VALUE);
        add(event, Attributes.ATTACK_DAMAGE, Item.BASE_ATTACK_DAMAGE_ID, stats.damage(), AttributeModifier.Operation.ADD_VALUE);
        add(event, Attributes.ATTACK_SPEED, Item.BASE_ATTACK_SPEED_ID, stats.swing(), AttributeModifier.Operation.ADD_VALUE);
    }

    private static void add(ItemAttributeModifierEvent event, Holder<Attribute> attribute, ResourceLocation id, double amount,
                            AttributeModifier.Operation operation) {
        event.addModifier(attribute, new AttributeModifier(id, amount, operation), EquipmentSlotGroup.MAINHAND);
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

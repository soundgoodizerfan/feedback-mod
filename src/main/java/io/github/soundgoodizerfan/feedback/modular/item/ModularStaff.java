// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.MagicGear;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/**
 * A modular staff as a weapon: what it is where no mod makes it a casting implement. The melee figures here are every staff's,
 * whichever item class it is ({@code compat/irons/api/IronsStaff} adds only the casting ones).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ModularStaff extends ModularItem {

    public ModularStaff(Item.Properties properties) {
        super(properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : GearData.known().types().get(design.type());
        if (type == null || !type.behaviour().equals("staff") || ModularStacks.broken(stack))
            return;
        var figures = ModularStacks.figures(stack);
        MagicGear.Stats stats = MagicGear.staff(design, GearData.known(), ClientMaterials.known(), figures == null ? 0 : figures.get(ModularFigures.Fig.MASS));
        if (stats.reach() != 0)
            add(event, Attributes.ENTITY_INTERACTION_RANGE, Feedback.id("staff_reach"), stats.reach());
        add(event, Attributes.ATTACK_DAMAGE, Item.BASE_ATTACK_DAMAGE_ID, stats.damage());
        add(event, Attributes.ATTACK_SPEED, Item.BASE_ATTACK_SPEED_ID, stats.swing());
    }

    private static void add(ItemAttributeModifierEvent event, Holder<Attribute> attribute, ResourceLocation id, double amount) {
        event.addModifier(attribute, new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
    }
}

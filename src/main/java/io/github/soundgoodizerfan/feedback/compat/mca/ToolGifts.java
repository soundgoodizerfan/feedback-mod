// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.mca;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularHafted;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * What MCA's gift code (reached by name, nothing linked) is told a hafted tool is worth. Every hafted tool is the one item, so MCA's class tests
 * ({@code SwordItem}, {@code TieredItem}) never match and its flat table could only give one value; this prices the stack by what it does, on MCA's
 * own formula {@code pow(figure, 1.25) * 2}: a digging tool by its baked dig speed (the vanilla tier speed's scale: {@code DIG_K} is fitted to an
 * iron pickaxe) as a tier's, any other by its damage as a sword's. The gift type comes from the tool's abilities, never an id. A broken tool is worth 0.
 *
 * <p>Taken from MCA: {@code BreedableRelationship.handleDynamicGift}'s formulas and gift type ids ({@code swords}, {@code hoes}, {@code shovels},
 * {@code pickaxes}) and {@code GiftType}'s {@code (Item, int, ResourceLocation)} constructor. Rejected: its item-class tests.
 */
public final class ToolGifts {

    private static Constructor<?> giftType;
    private static Field entity;

    private ToolGifts() {
    }

    /**
     * The {@code Optional<GiftType>} MCA should use for {@code stack} given by a player to {@code relationship} (its {@code BreedableRelationship}),
     * or null when the stack is not a hafted tool (MCA's own code runs) or the reflection failed.
     */
    public static Optional<Object> gift(Object relationship, ItemStack stack) {
        if (!(stack.getItem() instanceof ModularHafted) || ModularStacks.build(stack) == null)
            return null;
        try {
            if (giftType == null) {
                giftType = Class.forName("net.conczin.mca.entity.interaction.gifts.GiftType").getConstructor(Item.class, int.class, ResourceLocation.class);
                entity = Class.forName("net.conczin.mca.entity.ai.Relationship").getDeclaredField("entity");
                entity.setAccessible(true);
            }
            String type;
            double worth;
            if (ModularStacks.broken(stack)) {
                type = "swords";
                worth = 0;
            } else if ((type = digType(stack)) != null) {
                var f = ModularStacks.figures(stack);
                worth = f == null ? 0 : Math.max(f.get(Fig.DIG_SPEED), Math.max(f.get(Fig.DIG_SPEED_OFF), f.get(Fig.DIG_SPEED_THIRD)));
            } else {
                type = "swords";
                // as MCA's approximateDamage: the villager's own base plus what the stack adds in the main hand
                double base = ((LivingEntity) entity.get(relationship)).getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
                ItemAttributeModifiers mods = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
                worth = mods == null ? base : mods.compute(base, EquipmentSlot.MAINHAND);
            }
            int satisfaction = worth <= 0 ? 0 : (int) (Math.pow(worth, 1.25) * 2);
            McaCompat.applied("a hafted tool gift is priced by its damage or dig speed");
            return Optional.of(giftType.newInstance(stack.getItem(), satisfaction, ResourceLocation.parse("mca:" + type)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Feedback.LOGGER.warn("mca compat: could not price a hafted tool gift, MCA's own rules apply", e);
            return null;
        }
    }

    /** The MCA gift type a digging tool is given as, by its abilities (an axe counts with the swords, as in MCA); null when it digs nothing. */
    private static String digType(ItemStack stack) {
        ItemAbility[] order = {ItemAbilities.AXE_DIG, ItemAbilities.HOE_DIG, ItemAbilities.SHOVEL_DIG, ItemAbilities.PICKAXE_DIG};
        String[] types = {"swords", "hoes", "shovels", "pickaxes"};
        for (int i = 0; i < order.length; i++)
            if (stack.canPerformAction(order[i]))
                return types[i];
        return null;
    }
}

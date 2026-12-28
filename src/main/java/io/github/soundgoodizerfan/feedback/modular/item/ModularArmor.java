// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import net.minecraft.world.item.ArmorItem;

/** A piece of armour; what it gives is on the stack, not in the material vanilla wants it constructed with. */
public class ModularArmor extends net.minecraft.world.item.ArmorItem implements Modular, io.github.soundgoodizerfan.feedback.space.BreathingGear {

    /** The texture a worn piece draws a layer from, or null for the layer's own; the client's armour drawing sets it. */
    public static BiFunction<ItemStack, String, ResourceLocation> wornTexture = (stack, layer) -> null;

    public ModularArmor(ArmorItem.Type type, Item.Properties properties) {
        super(FModular.ARMOUR_MATERIAL, type, properties);
    }

    @Override
    @Nullable
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer,
            boolean innerModel) {
        return wornTexture.apply(stack, layer.texture(innerModel).getPath());
    }

    /** A filter bed or an air cylinder carried on a frame (an exosuit's) gives its wearer air as a respirator does; armour without one gives none. */
    @Override
    public boolean supply(ItemStack worn, net.minecraft.server.level.ServerPlayer wearer, float breathable) {
        return ModularRespirator.give(worn, wearer, breathable);
    }

    /** A helmet with hidden eyes (the {@code ender_mask} trait) is no stare to an enderman, as with a pumpkin. */
    @Override
    public boolean isEnderMask(ItemStack stack, net.minecraft.world.entity.player.Player player, net.minecraft.world.entity.monster.EnderMan enderMan) {
        return io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits.actives(stack).stream()
                .anyMatch(a -> a.trait() instanceof io.github.soundgoodizerfan.feedback.modular.trait.EnderMask);
    }

    /** Snow plates on boots spread the weight: powder snow bears the wearer, as it does for leather boots. */
    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits.actives(stack).stream()
                .anyMatch(a -> a.trait() instanceof io.github.soundgoodizerfan.feedback.modular.trait.SnowPlates || a.id().equals("snow_tread"));
    }

    @Override
    public Component getName(ItemStack stack) {
        return ModularStacks.name(stack, super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ModularTooltip.add(stack, tooltip);
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return 1;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return false;
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        if (entity != null && entity.hasInfiniteMaterials())
            return 0;
        if (entity != null && !entity.level().isClientSide)
            ModularStacks.struck(stack, amount * ModularTuning.COAT_ARMOUR_STRAIN);
        return ModularStacks.cap(stack, amount + ModularStacks.shatter(stack, amount) + (entity == null ? 0 : ModularStacks.rust(stack, entity)));
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        boolean result = super.mineBlock(stack, level, state, pos, miner);
        ModularStacks.mined(stack, level, state, pos, miner);
        return result;
    }
}

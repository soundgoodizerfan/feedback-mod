// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.modular.combat.RangedDispatch;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;

import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;

/** A bow whose draw and arrow speed are its limbs and string: stiffer limbs shoot faster and draw slower, until the string is the limit. */
public class ModularBow extends net.minecraft.world.item.BowItem implements Modular {

    public ModularBow(Item.Properties properties) {
        super(properties);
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
        return ModularStacks.cap(stack, amount);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        boolean result = super.mineBlock(stack, level, state, pos, miner);
        ModularStacks.mined(stack, level, state, pos, miner);
        return result;
    }

    @Override
    protected void shoot(ServerLevel level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, List<ItemStack> ammo,
                         float velocity, float inaccuracy, boolean crit, @Nullable LivingEntity target) {
        RangedDispatch.split(weapon, shooter, ammo, shot -> super.shoot(level, shooter, hand, weapon, shot,
                RangedDispatch.launch(weapon, ModularStacks.launch(weapon, velocity)), RangedDispatch.spread(weapon, inaccuracy), crit, target));
        ModularStacks.strain(weapon, shooter, hand);
    }

    @Override
    protected void shootProjectile(LivingEntity shooter, net.minecraft.world.entity.projectile.Projectile projectile, int index, float velocity,
                                   float inaccuracy, float angle, @Nullable LivingEntity target) {
        super.shootProjectile(shooter, projectile, index, velocity, inaccuracy, angle + RangedDispatch.splitAngle(), target);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int timeLeft) {
        int used = getUseDuration(stack, shooter) - timeLeft;
        float ticks = ModularStacks.drawTicks(stack) * RangedDispatch.drawScale(stack);
        RangedDispatch.release(stack, () -> super.releaseUsing(stack, level, shooter, getUseDuration(stack, shooter) - Math.round(used * 20f / ticks)));
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        ModularTraits.onUseTick(level, user, stack, remaining);
    }

    @Override
    public net.minecraft.world.entity.projectile.AbstractArrow customArrow(net.minecraft.world.entity.projectile.AbstractArrow arrow,
                                                                           ItemStack ammo, ItemStack weapon) {
        return RangedDispatch.arrow(super.customArrow(arrow, ammo, weapon), weapon);
    }
}

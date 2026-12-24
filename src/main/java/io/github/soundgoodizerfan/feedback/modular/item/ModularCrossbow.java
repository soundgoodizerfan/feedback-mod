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
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.component.ChargedProjectiles;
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

/** A crossbow whose bolt speed and load time both come from its prod and string. */
public class ModularCrossbow extends net.minecraft.world.item.CrossbowItem implements Modular {

    public ModularCrossbow(Item.Properties properties) {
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

    /** Ticks held for a full load: the baked draw of the prod and string (as the bow's), times the archetype's load multiple. */
    public static float loadTicks(ItemStack stack) {
        return ModularStacks.drawTicks(stack) * RangedDispatch.drawScale(stack);
    }

    /**
     * The charge is the player's time held over this crossbow's own load time, which a stiffer prod lengthens. Vanilla divides by its
     * constant charge duration, so the held time is rescaled to what vanilla would need.
     */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int timeLeft) {
        int used = getUseDuration(stack, shooter) - timeLeft;
        boolean was = isCharged(stack);
        float vanilla = getChargeDuration(stack, shooter);
        super.releaseUsing(stack, level, shooter, getUseDuration(stack, shooter) - Math.round(used * vanilla / loadTicks(stack)));
        if (!was && isCharged(stack) && shooter instanceof ServerPlayer player)
            RangedDispatch.loaded(player, stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        super.onUseTick(level, user, stack, remaining);
        ModularTraits.onUseTick(level, user, stack, remaining);
    }

    @Override
    public net.minecraft.world.entity.projectile.AbstractArrow customArrow(net.minecraft.world.entity.projectile.AbstractArrow arrow,
                                                                           ItemStack ammo, ItemStack weapon) {
        return RangedDispatch.arrow(super.customArrow(arrow, ammo, weapon), weapon);
    }

    /** Draws {@code extra} more rounds out of the shooter's quiver into the loaded crossbow (a repeater's magazine). */
    public static void chamber(ItemStack weapon, ServerPlayer shooter, int extra) {
        List<ItemStack> loaded = new java.util.ArrayList<>(weapon.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).getItems());
        for (int i = 0; i < extra; i++)
            loaded.addAll(draw(weapon, shooter.getProjectile(weapon), shooter));
        weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(loaded));
    }
}

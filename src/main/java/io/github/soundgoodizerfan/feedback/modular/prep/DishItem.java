// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.List;
import java.util.function.Consumer;

import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.DishFigures;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularItem;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * A dish: a modular item that is eaten. Its hunger, saturation and
 * hazards are the vanilla {@code food} component and its compounds the {@code meal} component, both written by
 * {@link ModularStacks#assemble}. It has no durability and is no tool or weapon, so every hook that would spend a
 * point of a modular item does nothing here.
 */
public class DishItem extends ModularItem implements io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat.Cooling {

    public DishItem(Properties properties) {
        super(properties);
    }

    /** Named from structure, never an id: up to three foods, the most of it first, then the container's class. */
    @Override
    public Component getName(ItemStack stack) {
        // A dish rule's name (FoodNames#stamp, written on the server) replaces the structural one.
        if (stack.has(net.minecraft.core.component.DataComponents.ITEM_NAME))
            return super.getName(stack);
        GearBuild design = DishBake.buildOf(stack);
        GearData data = GearData.known();
        GearType type = design == null ? null : data.dishes().get(design.type());
        if (type == null)
            return super.getName(stack);
        GearBuild.Fill holder = design.fill(type.primary());
        Component container = Component.translatable("modular.feedback.container." + (holder == null ? "default" : DishBake.containerKind(holder, data)));
        List<GearBuild.Fill> foods = DishBake.leading(design, data, ClientMaterials.known());
        // A pot serving is named for the broth or stew it is, not for a material.
        List<Component> lead = foods.stream().limit(3).map(f -> (Component) (f.state(DishBake.SERVING, -1f) < 0f ? Material.name(f.material())
                : Component.translatable("item.feedback.meal." + DishBake.SERVINGS.get(Math.round(f.state(DishBake.SERVING, 0f)))))).toList();
        // A soup alone in its bowl is a bowl of it.
        if (lead.size() == 1 && DishBake.liquid(ClientMaterials.known().get(foods.get(0).material())))
            return Component.translatable("item.feedback.soup_name", lead.get(0));
        return switch (lead.size()) {
            case 0 -> container;
            case 1 -> Component.translatable("item.feedback.dish_name", lead.get(0), container);
            case 2 -> Component.translatable("item.feedback.dish_name", Component.translatable("item.feedback.dish_name.pair", lead.toArray()), container);
            default -> Component.translatable("item.feedback.dish_name", Component.translatable("item.feedback.dish_name.three", lead.toArray()), container);
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        // The spoilage and the live-organism lines are the food tooltip's.
        DishFigures figures = stack.get(FDataComponents.DISH_FIGURES.get());
        if (figures == null)
            return;
        if (figures.seal() > 0)
            tooltip.add(Component.translatable("modular.feedback.dish.seal." + figures.seal()).withStyle(ChatFormatting.GRAY));
        if (figures.spilling())
            tooltip.add(Component.translatable("modular.feedback.dish.spilling").withStyle(ChatFormatting.RED));
        if (figures.spilled() > 0)
            tooltip.add(Component.translatable("modular.feedback.dish.spilled", Math.round(figures.spilled() * 100)).withStyle(ChatFormatting.GRAY));
    }

    /** Eaten whole, the dish leaves its container in the hand, or in the inventory (dropped if full), as a stew leaves its bowl. */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack container = level.isClientSide ? ItemStack.EMPTY : Plating.leftBehind(stack, level); // read before the dish is consumed
        io.github.soundgoodizerfan.feedback.process.HostDish host = stack.get(FDataComponents.HOST_DISH.get());
        ItemStack left = super.finishUsingItem(stack, level, entity);
        // Another mod's advancement asks for its own item to be eaten (Twilight Forest opens its fire swamp on one), and this dish is that item.
        if (host != null && entity instanceof net.minecraft.server.level.ServerPlayer eater)
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(host.item())
                    .ifPresent(item -> net.minecraft.advancements.CriteriaTriggers.CONSUME_ITEM.trigger(eater, new ItemStack(item)));
        if (container.isEmpty() || entity instanceof Player p && p.getAbilities().instabuild)
            return left;
        if (left.isEmpty())
            return container;
        if (!(entity instanceof Player player) || !player.getInventory().add(container))
            entity.spawnAtLocation(container);
        return left;
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        return 0;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        return false;
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.TuRate coolingRate(ItemStack stack) {
        return ThermalTuning.ITEM_COOLING_TU_PER_TICK;
    }

    /** A container with a warming perk (blaze rod) holds what is on it warm, wherever it is, with nothing ticked. */
    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Tu holdsAt(ItemStack stack) {
        return MaterialPerks.of(stack).containsKey(io.github.soundgoodizerfan.feedback.process.Material.Perk.WARMING) ? ModularTuning.WARMING_HOLD_TU : null;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        // A dish is not a weapon: hitting with it costs it nothing.
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import io.github.soundgoodizerfan.feedback.process.DishFigures;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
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

    /** Named from structure, never an id: the main and base foods, then the container's class, then the finish. */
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
        String finishSocket = DishBake.finish(type);
        Component container = Component.translatable("modular.feedback.container.default");
        Component main = null, base = null, other = null, finish = null, soup = null;
        for (Map.Entry<String, List<GearBuild.Fill>> socket : design.sockets().entrySet())
        for (GearBuild.Fill p : socket.getValue()) {
            String role = socket.getKey().equals(type.primary()) ? "container" : socket.getKey().equals(finishSocket) ? "finish" : socket.getKey();
            Component material = io.github.soundgoodizerfan.feedback.process.Material.name(p.material());
            switch (role) {
                case "container" -> container = Component.translatable("modular.feedback.container." + DishBake.containerKind(type, p, data));
                case "finish" -> finish = material;
                case "main" -> main = material;
                case "base" -> {
                    // A soup is its serving: named for the broth or stew poured in, not for a material.
                    float serving = p.state(DishBake.SERVING, -1f);
                    if (serving >= 0f)
                        soup = Component.translatable("item.feedback.meal." + DishBake.SERVINGS.get(Math.round(serving)));
                    base = material;
                }
                default -> other = material;
            }
        }
        if (soup != null) {
            Component bowl = Component.translatable("item.feedback.soup_name", soup);
            return finish == null ? bowl : Component.translatable("item.feedback.dish_name.finish", bowl, finish);
        }
        Component dominant = main != null && base != null ? Component.translatable("item.feedback.dish_name.pair", main, base)
                : main != null ? main : base != null ? base : other;
        Component name = dominant == null ? container : Component.translatable("item.feedback.dish_name", dominant, container);
        return finish == null ? name : Component.translatable("item.feedback.dish_name.finish", name, finish);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        // How the finish was poured; the spoilage and the live-organism lines are the food tooltip's.
        GearBuild design = DishBake.buildOf(stack);
        GearType type = design == null ? null : GearData.known().dishes().get(design.type());
        String finishSocket = type == null ? null : DishBake.finish(type);
        GearBuild.Fill finish = finishSocket == null ? null : design.fill(finishSocket);
        if (finish != null)
        {
            io.github.soundgoodizerfan.feedback.process.Material what = io.github.soundgoodizerfan.feedback.process.ClientMaterials.known().get(finish.material());
            tooltip.add(PartBenchMenu.finishName(what == null ? PrepWork.POUR : PrepWork.mode(what), finish.state("pour", ModularTuning.POUR_AUTOMATION)).withStyle(ChatFormatting.GRAY));
        }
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

    /**
     * The shaped container (bowl, plate, skewer) the dish was built on, as the part item it was made from with its material and state, or empty
     * for a dough container (a loaf is both container and food). The same stack the part bench makes ({@code ToolDesigns.items}).
     */
    private static ItemStack container(ItemStack stack, Level level) {
        GearBuild design = DishBake.buildOf(stack);
        GearData data = GearData.on(level);
        GearType type = design == null ? null : data.dishes().get(design.type());
        GearBuild.Fill fill = type == null ? null : design.fill(type.primary());
        if (fill == null || !DishBake.shell(type, type.primary(), fill, data))
            return ItemStack.EMPTY;
        var back = io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.items(fill, io.github.soundgoodizerfan.feedback.process.ClientMaterials.on(level), fill.count());
        return back.isEmpty() ? ItemStack.EMPTY : back.get(0);
    }

    /** Eaten whole, the dish leaves its container in the hand, or in the inventory (dropped if full), as a stew leaves its bowl. */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack container = level.isClientSide ? ItemStack.EMPTY : container(stack, level); // read before the dish is consumed
        ItemStack left = super.finishUsingItem(stack, level, entity);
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

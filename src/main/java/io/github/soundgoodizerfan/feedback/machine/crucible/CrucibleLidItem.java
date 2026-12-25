// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.crucible;

import io.github.soundgoodizerfan.feedback.fitting.Fittable;
import io.github.soundgoodizerfan.feedback.fitting.upgrade.CrucibleLidFitting;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** A lid of one material for a placed crucible: used on it, it is fitted (one a crucible; the crucible decides whether it takes one). */
public class CrucibleLidItem extends Item {

    public static final String FORM = "crucible_lid";

    public CrucibleLidItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(ResourceLocation material) {
        ItemStack stack = new ItemStack(FItems.CRUCIBLE_LID.get());
        stack.set(FModular.FILL.get(), GearBuild.Fill.stock(material, FORM, 1));
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        return made == null ? super.getName(stack) : io.github.soundgoodizerfan.feedback.item.FormBlock.name(made.material(), FORM);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Float condition = stack.get(FDataComponents.TOOL_CONDITION.get());
        if (condition != null)
            tooltip.add(Component.translatable("tooltip.feedback.crucible_lid", Math.round(condition * 100f)));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockEntity be = level.getBlockEntity(context.getClickedPos());
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (made == null || !(be instanceof Fittable fittable))
            return InteractionResult.PASS;
        CrucibleLidFitting fitting = new CrucibleLidFitting(made.material());
        fitting.setCondition(stack.getOrDefault(FDataComponents.TOOL_CONDITION.get(), 1f));
        if (!fittable.canAdd(fitting))
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            fittable.addUpgrade(fitting);
            fitting.onAttached();
            Player player = context.getPlayer();
            if (player != null && !player.getAbilities().instabuild)
                stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

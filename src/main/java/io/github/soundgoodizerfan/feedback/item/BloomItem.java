// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A bloom: spongy iron full of slag, the intermediate of the bloomery and the puddling furnace. The slag it still holds is the
 * {@link GearBuild.Fill#flaw()} on the stack (0 clean to 3 packed, how many pockets the anvil has to herd out); an unstamped one is clean.
 */
public class BloomItem extends Item {

    public BloomItem(Properties properties) {
        super(properties);
    }

    /** How slaggy the bloom is, 0 (clean) to 3 (packed). */
    public static int slag(ItemStack stack) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        return made == null ? 0 : Math.max(0, Math.min(3, made.flaw()));
    }

    /** Nuggets of its iron a bloom has already lost to scale in reheating. */
    public static int scale(ItemStack stack) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        return made == null ? 0 : Math.round(made.state("scale", 0f));
    }

    /** A bloom of the given slag grade, as the furnaces make it. */
    public static ItemStack of(Item bloom, int slag) {
        ItemStack stack = new ItemStack(bloom);
        stack.set(FModular.FILL.get(), GearBuild.Fill.stock(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("feedback", "iron_bloom"), "bloom", 1, "", slag));
        return stack;
    }

    public static ItemStack of(Item bloom, int slag, int scale) {
        ItemStack stack = of(bloom, slag);
        if (scale > 0)
            stack.set(FModular.FILL.get(), stack.get(FModular.FILL.get()).withState("scale", scale));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.feedback.bloom.slag." + slag(stack)));
    }
}

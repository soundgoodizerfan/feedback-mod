// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatTier;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.LooseCooking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Field;

/**
 * Goety's cooking servants work at a fire the way a smelter spirit does: they watch the item, so any plain row or food the fire's own
 * temperature reaches. Which blocks they stand at is the block tag {@code feedback:servant_fires}; the servant never lights or douses one.
 */
public final class ServantHeat {

    private static final TagKey<Block> FIRES = TagKey.create(Registries.BLOCK, Feedback.id("servant_fires"));
    /** No fire is hotter: asks whether any fire at all could work an item. */
    private static final Tu ANY = new Tu(Float.MAX_VALUE);
    private static Field furnace;

    private ServantHeat() {
    }

    public static boolean fire(BlockState state) {
        return state.is(FIRES);
    }

    /** What some fire could make of one of {@code stack}; empty when none could. Answers what a servant bothers to carry over. */
    public static ItemStack could(Level level, ItemStack stack) {
        return LooseCooking.minded(level, stack, ANY);
    }

    /** What the fire {@code goal} stands at makes of {@code stack}; the stack as it was when that fire is out of reach. */
    public static ItemStack work(Object goal, Level level, ItemStack stack) {
        BlockPos at = at(goal);
        if (at == null || stack.isEmpty())
            return stack;
        ForeignHeat.took("Goety cooking servant");
        Tu heat;
        if (level.getBlockEntity(at) instanceof HeatSource source)
            heat = source.getFireTu();
        else {
            HeatTier tier = HeatTier.of(level.getBlockState(at), level.getFluidState(at));
            if (tier == null)
                return stack;
            heat = tier.tu();
        }
        ItemStack out = LooseCooking.minded(level, stack, heat);
        if (out.isEmpty())
            return stack;
        out.setCount(Math.min(out.getMaxStackSize(), out.getCount() * stack.getCount()));
        return out;
    }

    private static BlockPos at(Object goal) {
        try {
            if (furnace == null) {
                Class<?> type = goal.getClass();
                while (!type.getSimpleName().equals("MobFurnaceGoal"))
                    type = type.getSuperclass();
                furnace = type.getField("furnace");
            }
            return (BlockPos) furnace.get(goal);
        } catch (ReflectiveOperationException e) {
            ForeignHeat.took("cooking servant's fire unreadable: " + e);
            return null;
        }
    }
}

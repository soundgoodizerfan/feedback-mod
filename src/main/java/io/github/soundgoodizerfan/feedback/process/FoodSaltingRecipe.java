// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * One food and one salt, in any arrangement, make that food salted (food spec 8): its salt goes to 1 and the
 * salt draws water out of it. A food is whatever {@link Cooking#find} indexes and a salt is any material with
 * the {@code saline} trait, so no item is named. A container of a pickling fluid ({@code feedback:pickling}, vinegar) does the same: an acid
 * on food keeps it as salt does.
 */
public class FoodSaltingRecipe extends CustomRecipe {

    public FoodSaltingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return foodSlot(input, level) >= 0;
    }

    /** The slot of the food if the grid is exactly one food and one salt, else -1. */
    private static int foodSlot(CraftingInput input, Level level) {
        int food = -1, salt = 0, seen = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty())
                continue;
            seen++;
            if (Material.find(ClientMaterials.on(level), stack).filter(l -> l.material().traits().contains(Material.Trait.SALINE)).isPresent() || pickle(stack))
                salt++;
            else if (Cooking.find(level, stack).isPresent() && food < 0)
                food = i;
        }
        return seen == 2 && salt == 1 ? food : -1;
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> PICKLING =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.FLUID, io.github.soundgoodizerfan.feedback.Feedback.id("pickling"));

    /** mB of the pickling fluid one food takes. */
    public static final int PICKLE_MB = 100;

    /**
     * Whether a stack is a container holding a pickling fluid (the fluid tag {@code feedback:pickling}: vinegar, acetic acid) that it can give up
     * exactly {@link #PICKLE_MB} of: a vanilla bucket holds and gives only a whole 1000 mB, so it is no pickling container (it would come back full, a free pour);
     * the copper and brick buckets, which hold any amount, are.
     */
    private static boolean pickle(ItemStack stack) {
        return net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(stack.copyWithCount(1))
                .map(h -> h.drain(PICKLE_MB, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE))
                .filter(f -> f.getAmount() == PICKLE_MB && f.getFluid().builtInRegistryHolder().is(PICKLING)).isPresent();
    }

    /** The container comes back with the pickling fluid it spent drawn off. */
    @Override
    public net.minecraft.core.NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        var out = super.getRemainingItems(input);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (pickle(stack)) {
                ItemStack left = stack.copyWithCount(1);
                var handler = net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(left);
                if (handler.isPresent()) {
                    handler.get().drain(PICKLE_MB, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                    out.set(i, handler.get().getContainer());
                }
            }
        }
        return out;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        // No level reaches assemble, so the server's overworld settles the spoilage first: salting must not shield the rot already earned.
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null)
            return ItemStack.EMPTY;
        // shortcut: CraftingInput carries no level or player, so the overworld clock and ambient stand in; fix if a dimension's ambient ever matters here.
        Level level = server.overworld();
        int slot = foodSlot(input, level);
        if (slot < 0)
            return ItemStack.EMPTY;
        ItemStack out = input.getItem(slot).copyWithCount(1);
        Cooking.find(level, out).ifPresent(entry -> {
            FoodState salted = Cooking.salted(Cooking.current(out, entry, level, AmbientTable.at(level).value()));
            out.set(FDataComponents.FOOD_STATE.get(), salted);
            Cooking.apply(out, entry, salted);
        });
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FRecipes.FOOD_SALTING.get();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.rack;

import io.github.soundgoodizerfan.feedback.core.FTuning;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A rack that dries food (food spec 8): moisture leaves slowly, faster in warmer air. A fire under it
 * warms the air up to {@link MachineTuning#RACK_MAX_AIR_TU}, the edge of cooking, never past: it dries, it
 * does not cook. Rain on an open rack stops the drying. Dry food keeps (rot runs with moisture), so a
 * rack is the patient answer to the ice box.
 *
 * <p>shortcut: no renderer, so the food on it is not drawn; the block says what it holds when used.
 */
public class DryingRackBlockEntity extends BlockEntity {

    private final NonNullList<ItemStack> items = NonNullList.withSize(MachineTuning.RACK_SLOTS, ItemStack.EMPTY);

    public DryingRackBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.DRYING_RACK.get(), pos, state);
    }

    public int count() {
        int n = 0;
        for (ItemStack s : items)
            if (!s.isEmpty())
                n++;
        return n;
    }

    /** Hang one of this food; false if the rack is full. */
    public boolean add(ItemStack one) {
        for (int i = 0; i < items.size(); i++)
            if (items.get(i).isEmpty()) {
                items.set(i, one);
                setChanged();
                return true;
            }
        return false;
    }

    /** Take the last food hung, or empty. */
    public ItemStack take() {
        for (int i = items.size() - 1; i >= 0; i--)
            if (!items.get(i).isEmpty()) {
                ItemStack out = items.get(i);
                items.set(i, ItemStack.EMPTY);
                setChanged();
                return out;
            }
        return ItemStack.EMPTY;
    }

    public void tickServer() {
        if (level == null || level.getGameTime() % 20 != 0 || count() == 0)
            return;
        float room = AmbientTable.at(level, worldPosition).value();
        float air = Math.max(room, Math.min(HeatSource.at(level, worldPosition).value(), MachineTuning.RACK_MAX_AIR_TU.value()));
        boolean rain = level.isRainingAt(worldPosition.above());
        float dry = rain ? 0f : MachineTuning.RACK_DRY_PER_TICK * FTuning.TICKS_PER_SECOND * Mth.clamp(air / ThermalTuning.AMBIENT_TU.value(), 0f, 4f);
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty())
                continue;
            int slot = i;
            Cooking.findPerishable(level, stack).ifPresent(entry -> {
                FoodState s = Cooking.current(stack, entry, level, air);
                FoodState now = new FoodState(s.cook(), Math.max(0f, s.moisture() - dry * Cooking.cutHeat(stack, entry)), s.pathogen(), s.toxin(), s.charred(),
                        s.rot(), s.stamp(), s.tempTu(), s.smoke(), s.salt());
                stack.set(FDataComponents.FOOD_STATE.get(), now);
                Cooking.apply(stack, entry, now);
                if (Cooking.doneness(entry, now) == Cooking.Doneness.DRIED)
                    io.github.soundgoodizerfan.feedback.core.Awards.near(level, worldPosition, "progress/food/dried");
                // Left on the rack past dried, a food whose file names a dried form is that thing now (rotten flesh goes to a leathery hide strip).
                // A slice is too small to be one.
                if (FoodCut.of(stack) == null && Cooking.overrun(entry, now))
                    items.set(slot, new ItemStack(entry.dried().get(), stack.getCount()));
            });
        }
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    public NonNullList<ItemStack> contents() {
        return items;
    }
}

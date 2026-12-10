// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.enchant;

import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the Enchanting Table holds: the one part on its pad. It stays when the screen closes (a part left there cools
 * on its own, as anywhere) and is dropped when the block is broken. No charge or reagent is kept: both are [OPEN]
 * in {@code docs/specs/feedback_enchanting_spec.md}.
 */
public class EnchantingTableBlockEntity extends BlockEntity implements Container {

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    /** The Enchanting Table of the Raven's three dials: Eterna, Quanta, Arcana, 0 to 100 each; unused by the plain table. */
    private final int[] dials = new int[3];

    public int dial(int i) {
        return dials[i];
    }

    public void setDials(int eterna, int quanta, int arcana) {
        dials[0] = Math.max(0, Math.min(100, eterna));
        dials[1] = Math.max(0, Math.min(100, quanta));
        dials[2] = Math.max(0, Math.min(100, arcana));
        setChanged();
    }

    public EnchantingTableBlockEntity(BlockPos pos, BlockState state) {
        super(FModular.ENCHANTING_TABLE_ENTITY.get(), pos, state);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return items.get(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack out = ContainerHelper.removeItem(items, slot, amount);
        setChanged();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putIntArray("dials", dials);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] read = tag.getIntArray("dials");
        for (int i = 0; i < 3; i++)
            dials[i] = i < read.length ? read[i] : 0;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ammunition crate's 27 slots. Every loaded crate is also listed by level in {@link #in}, so a guard looking for rounds reads a
 * short list and never scans blocks; the list is kept by load and removal, and holds positions only.
 */
public class AmmoCrateBlockEntity extends RandomizableContainerBlockEntity {

    private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new ConcurrentHashMap<>();

    private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);

    public AmmoCrateBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.AMMO_CRATE.get(), pos, state);
    }

    /** The loaded crates of {@code level}. */
    public static Set<BlockPos> in(Level level) {
        return LOADED.getOrDefault(level.dimension(), Set.of());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide)
            LOADED.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(worldPosition.immutable());
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && LOADED.get(level.dimension()) instanceof Set<BlockPos> set)
            set.remove(worldPosition);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.feedback.ammo_crate");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return 27;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return ChestMenu.threeRows(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!trySaveLootTable(tag))
            ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(27, ItemStack.EMPTY);
        if (!tryLoadLootTable(tag))
            ContainerHelper.loadAllItems(tag, items, registries);
    }
}

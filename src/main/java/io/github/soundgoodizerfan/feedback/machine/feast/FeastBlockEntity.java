// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.feast;

import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A dish set down to be eaten from: the whole dish and the helpings it has left. A helping is the dish's food at {@code 1/BITES} of its
 * hunger and saturation; its effects are the dish's own, so a helping of a risky dish is as risky as the dish. A hot dish burns the hand
 * that serves from it ({@link HotContact}), as lifting it would. Nothing ticks.
 */
public class FeastBlockEntity extends BlockEntity {

    /** Helpings a feast is eaten in. */
    public static final int BITES = 4;

    private ItemStack dish = ItemStack.EMPTY;
    private int left;

    public FeastBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.FEAST.get(), pos, state);
    }

    public ItemStack dish() {
        return dish;
    }

    public int left() {
        return left;
    }

    /** Sets the dish down whole. */
    public void set(ItemStack dish) {
        this.dish = dish.copyWithCount(1);
        left = BITES;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** One helping for {@code player}; the last one clears the block. A hot dish burns first and the helping is still served. */
    public void serve(ServerPlayer player) {
        if (dish.isEmpty() || level == null || level.isClientSide)
            return;
        FoodProperties whole = dish.get(DataComponents.FOOD);
        if (whole == null || !player.canEat(whole.canAlwaysEat()))
            return;
        HotContact.burn(player, ItemHeat.get(dish, level));
        Cooking.settle(dish, level, AmbientTable.at(level, worldPosition).value());
        ItemStack helping = dish.copyWithCount(1);
        FoodProperties part = new FoodProperties(Math.max(1, whole.nutrition() / BITES), whole.saturation() / BITES, whole.canAlwaysEat(),
                whole.eatSeconds(), whole.usingConvertsTo(), whole.effects());
        helping.set(DataComponents.FOOD, part);
        player.eat(level, helping, part);
        net.neoforged.neoforge.event.EventHooks.onItemUseFinish(player, helping, 0, helping);
        if (--left <= 0) {
            level.removeBlock(worldPosition, false);
            return;
        }
        changed();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!dish.isEmpty())
            tag.put("dish", dish.save(registries));
        tag.putInt("left", left);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        dish = tag.contains("dish") ? ItemStack.parse(registries, tag.getCompound("dish")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        left = tag.getInt("left");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

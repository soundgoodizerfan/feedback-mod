// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.part;

import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The pack a {@link PlacedPackBlock} was set down from: the whole stack, so its design, wear and contents survive. Everyone who has it open
 * shares one container, so two players never write over each other. Deliberately not a {@link Container} itself: machines get no way in.
 */
public class PlacedPackBlockEntity extends BlockEntity {

    private ItemStack pack = ItemStack.EMPTY;
    @Nullable
    private Container contents;

    public PlacedPackBlockEntity(BlockPos pos, BlockState state) {
        super(FModular.PLACED_PACK_ENTITY.get(), pos, state);
    }

    public ItemStack pack() {
        return pack;
    }

    public void setPack(ItemStack stack) {
        pack = stack.copyWithCount(1);
        contents = null;
        changed();
    }

    /** The one container over the pack's slots; a change to it is written to the stack. */
    Container contents() {
        if (contents == null)
            contents = ModularBackpack.contents(pack, this::changed, player -> Container.stillValidBlockEntity(this, player));
        return contents;
    }

    void open(ServerPlayer player) {
        ModularBackpack.openMenu(player, pack, contents());
    }

    /** Saves, sets the light by the bracket's lantern, and sends the look to watching clients. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide || isRemoved())
            return;
        BlockState state = getBlockState();
        BlockState wanted = state.setValue(PlacedPackBlock.LIT, ModularBackpack.lamp(pack));
        if (wanted != state)
            level.setBlock(worldPosition, wanted, Block.UPDATE_ALL);
        level.sendBlockUpdated(worldPosition, state, wanted, Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Pack", pack.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pack = ItemStack.parseOptional(registries, tag.getCompound("Pack"));
        contents = null;
    }

    /** Clients get the pack's look only: its contents stay on the server until it is opened. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Pack", ModularBackpack.look(pack).saveOptional(registries));
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

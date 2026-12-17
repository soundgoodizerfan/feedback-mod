// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.xp;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.core.xp.XpNetwork;
import io.github.soundgoodizerfan.feedback.core.xp.XpNetworks;
import io.github.soundgoodizerfan.feedback.core.xp.XpNode;
import io.github.soundgoodizerfan.feedback.core.xp.XpStore;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One XP container a block; banks touching join (core/multiblock join mode) and the first block of the cuboid shows the run their summed store
 * as one node, like capacitors across one line: capacitances add and the bank stands at the containers' common level. The stores live on the
 * seated stacks, so taking one takes its share; nothing ticks. Points the network adds or takes are settled back across the stacks by
 * {@link XpStore#join}. A container is seated in the first free block of the bank, whichever block is used, and the last one comes out first.
 */
public class CrystalBankBlockEntity extends BlockEntity implements XpNode, io.github.soundgoodizerfan.feedback.core.multiblock.Joinable {

    /** Containers one block seats. */
    public static final int SLOTS = 1;

    private static final io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule JOIN = io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule.all(
            io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning.JOINED_MAX_BLOCKS, io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure::new);
    @Nullable
    private io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure;

    private final NonNullList<ItemStack> seated = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    @Nullable
    private XpNetwork network;
    private boolean unloaded;

    public CrystalBankBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.CRYSTAL_BANK.get(), pos, state);
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule join() {
        return JOIN;
    }

    @Nullable
    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(@Nullable io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure) {
        if (this.structure != structure) {
            this.structure = structure;
            // Which block shows the run the bank's store changed: read it again.
            if (level != null && !level.isClientSide)
                XpNetworks.of(level).queue(worldPosition);
        }
    }

    /** The blocks of this bank, first (the one the run sees) to last; this one alone before it forms. */
    private List<CrystalBankBlockEntity> cells() {
        List<CrystalBankBlockEntity> out = new ArrayList<>();
        if (structure instanceof io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure j && !j.cells().isEmpty()) {
            for (var c : j.cells())
                if (c instanceof CrystalBankBlockEntity b && !b.isRemoved())
                    out.add(b);
        }
        if (out.isEmpty())
            out.add(this);
        return out;
    }

    private boolean leads() {
        return cells().get(0) == this;
    }

    public boolean anySeated() {
        return holders().size() > 0;
    }

    public NonNullList<ItemStack> seated() {
        return seated;
    }

    /** Seats {@code stack} (one item) in the first free place of the bank if it stores XP. True if it went in. */
    public boolean seat(ItemStack stack) {
        if (XpItems.store(stack) == null)
            return false;
        for (CrystalBankBlockEntity c : cells())
            for (int i = 0; i < SLOTS; i++)
                if (c.seated.get(i).isEmpty()) {
                    c.seated.set(i, stack.copyWithCount(1));
                    settle(stores());
                    c.changed();
                    return true;
                }
        return false;
    }

    /** Lets the seated containers settle to one level, conserving their points (the wire between them). */
    private void settle(List<XpStore> filled) {
        List<ItemStack> held = holders();
        List<XpStore> settled = XpStore.join(filled).stores();
        for (int i = 0; i < held.size(); i++)
            XpItems.set(held.get(i), settled.get(i));
    }

    /** Takes the last seated container of the bank out, or empty if it holds none. */
    public ItemStack take() {
        settle(stores());
        List<CrystalBankBlockEntity> all = cells();
        for (int k = all.size() - 1; k >= 0; k--)
            for (int i = SLOTS - 1; i >= 0; i--)
                if (!all.get(k).seated.get(i).isEmpty()) {
                    ItemStack out = all.get(k).seated.get(i);
                    all.get(k).seated.set(i, ItemStack.EMPTY);
                    all.get(k).changed();
                    return out;
                }
        return ItemStack.EMPTY;
    }

    /** Takes this block's own container out (a broken block drops its own, not the bank's last). */
    public ItemStack takeOwn() {
        for (int i = SLOTS - 1; i >= 0; i--)
            if (!seated.get(i).isEmpty()) {
                ItemStack out = seated.get(i);
                seated.set(i, ItemStack.EMPTY);
                changed();
                return out;
            }
        return ItemStack.EMPTY;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            XpNetworks.of(level).queue(worldPosition);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** The bank's containers' stores, in order; the stacks they belong to are {@link #holders}. */
    private List<XpStore> stores() {
        List<XpStore> out = new ArrayList<>();
        for (ItemStack s : holders())
            out.add(XpItems.store(s));
        return out;
    }

    private List<ItemStack> holders() {
        List<ItemStack> out = new ArrayList<>();
        for (CrystalBankBlockEntity c : cells())
            for (ItemStack s : c.seated)
                if (!s.isEmpty())
                    out.add(s);
        return out;
    }

    /** The summed store, shown by the first block only; the rest are part of it and show the run nothing. */
    @Nullable
    @Override
    public XpStore xpStore() {
        if (!leads())
            return null;
        List<XpStore> stores = stores();
        if (stores.isEmpty())
            return null;
        int points = 0, max = 0;
        float per = 0f;
        for (XpStore s : stores) {
            points += s.points();
            max += s.maxPoints();
            per += s.perLevel();
        }
        return new XpStore(points, per, max);
    }

    @Override
    public void xpSet(XpStore store) {
        if (!leads())
            return;
        // Put the new total in order, then let the containers settle to one level.
        int left = store.points();
        List<XpStore> filled = new ArrayList<>();
        for (XpStore s : stores()) {
            int put = Math.min(left, s.maxPoints());
            filled.add(s.with(put));
            left -= put;
        }
        settle(filled);
        for (CrystalBankBlockEntity c : cells()) {
            c.setChanged();
            if (level != null && !level.isClientSide)
                level.sendBlockUpdated(c.worldPosition, c.getBlockState(), c.getBlockState(), 3);
        }
    }

    @Nullable
    @Override
    public XpNetwork network() {
        return network;
    }

    @Override
    public void network(@Nullable XpNetwork network) {
        this.network = network;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, seated, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        seated.clear();
        ContainerHelper.loadAllItems(tag, seated, registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            XpNetworks.of(level).queue(worldPosition);
            io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.load(this);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        unloaded = true;
    }

    @Override
    public void setRemoved() {
        io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.remove(this);
        if (level != null && !level.isClientSide) {
            if (unloaded)
                XpNetworks.of(level).unloaded(this);
            else
                XpNetworks.of(level).removed(this);
        }
        super.setRemoved();
    }
}

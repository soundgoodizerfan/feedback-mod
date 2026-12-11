// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.programmer;

import io.github.soundgoodizerfan.feedback.registry.FTags;

import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/**
 * Where a medium's Feedtape program is written. Holds the medium being worked on plus a separate {@link #working} text; printing
 * is the one moment they become the same thing.
 * <p>
 * A printed medium (its {@code PROGRAM} component set) refuses every further commit: the hard-rewrite tier is enforced here, not by
 * the item; a soft medium can be erased first. A program with errors may still be printed (Feedtape spec §12: the host refuses to
 * run it and shows the first error); one larger than a fully racked Controller holds may not. The Programmer cannot know which
 * host the medium will end up in, so the host refuses one too big for its own Card Racks.
 */
public class ProgrammerBlockEntity extends BlockEntity implements Container, MenuProvider {

    private static final String CARD = "Card";
    private static final String WORKING = "Working";
    private static final String LAYOUT = "Layout";

    private ItemStack card = ItemStack.EMPTY;
    private String working = "";
    /** The node view's card positions and unlinked cards; never part of the program. */
    private String layout = "";

    public ProgrammerBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.PROGRAMMER.get(), pos, state);
    }

    /** Whether this Programmer is the electric kind, which takes the Memory Board and the Floppy Disk; the mechanical one takes the Punch Card alone. */
    protected boolean electric() {
        return getBlockState().getBlock() instanceof ProgrammerBlock block && block.electric();
    }

    /** Whether the medium may sit in this Programmer's slot. */
    public boolean takes(ItemStack stack) {
        return stack.is(electric() ? FTags.ELECTRIC_CARDS : FTags.MECHANICAL_CARDS)
                && !io.github.soundgoodizerfan.feedback.control.computer.ComputerApps.isApp(stack);
    }

    /** The Programmer at {@code pos}: the block entity itself, or the one a Computer carries. */
    @Nullable
    public static ProgrammerBlockEntity at(net.minecraft.world.level.Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ProgrammerBlockEntity programmer)
            return programmer;
        return be instanceof ProgrammerProvider provider ? provider.programmer() : null;
    }

    public void saveEmbedded(CompoundTag tag, HolderLookup.Provider registries) {
        saveAdditional(tag, registries);
    }

    public void loadEmbedded(CompoundTag tag, HolderLookup.Provider registries) {
        loadAdditional(tag, registries);
    }

    /** Forgets the working copy: the next medium opened here starts from what it holds. */
    public void resetWorking() {
        working = "";
        layout = "";
    }

    public String layout() {
        return layout;
    }

    public boolean isPrinted() {
        return card.has(FDataComponents.PROGRAM.get());
    }

    /** What a screen should show: the printed program if there is one, else the working copy. */
    public String getDisplayedSource() {
        return card.getOrDefault(FDataComponents.PROGRAM.get(), working);
    }

    /** Replaces the working copy with what a Programmer screen edited, then prints if asked. Last commit wins if two players edit at once. */
    public void commit(String source, String cards, boolean print, Player player) {
        if (level == null || level.isClientSide || !stillValid(player))
            return;
        if (isPrinted()) {
            io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.already_printed"));
            return;
        }
        working = source.length() > io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX
                ? source.substring(0, io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX) : source;
        if (cards.length() <= io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX * 2)
            layout = cards;
        if (print)
            print(player);
        sync();
    }

    /**
     * A soft medium (Floppy Disk, USB Drive) wiped: its printed program comes back as the working copy, the card is blank again, and
     * the usual edit-then-print flow writes over it. A hard medium cannot be erased.
     */
    public void erase(Player player) {
        if (level == null || level.isClientSide || !stillValid(player) || card.isEmpty())
            return;
        if (!card.is(io.github.soundgoodizerfan.feedback.registry.FTags.SOFT_CARDS)) {
            io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.already_printed"));
            return;
        }
        String printed = card.get(FDataComponents.PROGRAM.get());
        if (printed == null)
            return;
        working = printed;
        card.remove(FDataComponents.PROGRAM.get());
        card.remove(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE);
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.erased"));
    }

    private void print(Player player) {
        if (card.isEmpty()) {
            // card is ItemStack.EMPTY here -- the shared vanilla singleton. card.set(...) below
            // mutates whatever stack `card` refers to, so skipping this check would corrupt that
            // singleton's component map for every empty stack in the game, not just this one.
            io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.no_card"));
            return;
        }
        if (working.isBlank()) {
            io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.error.empty"));
            return;
        }
        var program = io.github.soundgoodizerfan.feedback.control.feedtape.Compiler.compile(working,
                new io.github.soundgoodizerfan.feedback.control.feedtape.Compiler.Limits(io.github.soundgoodizerfan.feedback.control.controller.ControllerCore.MAX_PROGRAM_SIZE));
        if (program.size > io.github.soundgoodizerfan.feedback.control.controller.ControllerCore.MAX_PROGRAM_SIZE) {
            io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.error.program_too_big_any"));
            return;
        }
        card.set(FDataComponents.PROGRAM.get(), working);
        // Blank cards stack; a card holding a program is one of a kind (author, 2026-10-11).
        card.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
        io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.printed"));
    }

    // --- Container (one Punch Card slot) ---------------------------------------------------

    /**
     * One card at a time, now blank cards stack: printing writes onto the stack in the slot, so a
     * stack of sixteen would come out as sixteen copies.
     */
    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return card.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return card;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = card.split(count);
        if (card.isEmpty())
            resetWorking();
        if (!result.isEmpty())
            sync(); // an open screen follows the block entity, so the reset has to reach it
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack result = card;
        card = ItemStack.EMPTY;
        resetWorking();
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        // No resetWorking: a program drafted before the card went in is kept for it.
        card = stack;
        card.limitSize(getMaxStackSize(card));
        sync();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return card.isEmpty() && takes(stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        card = ItemStack.EMPTY;
        resetWorking();
    }

    // --- MenuProvider ---------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("feedback.container.programmer");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new ProgrammerMenu(id, playerInventory, this);
    }

    // --- client sync ------------------------------------------------------------------------

    /** Also called from {@link ProgrammerBlock} right before opening the menu -- the screen reads {@link #working} straight off this block entity, not through a synced menu slot, so the opening player needs a fresh push rather than relying on whatever sync happened to fire during the last edit. */
    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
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

    // --- persistence --------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!card.isEmpty())
            tag.put(CARD, card.save(registries, new CompoundTag()));
        tag.putString(WORKING, working);
        tag.putString(LAYOUT, layout);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        card = tag.contains(CARD)
                ? ItemStack.parse(registries, tag.getCompound(CARD)).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
        working = tag.getString(WORKING);
        layout = tag.getString(LAYOUT);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.casttable;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Incandescence;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.item.MoldItem;
import io.github.soundgoodizerfan.feedback.process.CastingTable;
import io.github.soundgoodizerfan.feedback.process.Impression;

import io.github.soundgoodizerfan.feedback.process.MeltReceiver;
import io.github.soundgoodizerfan.feedback.process.MoltenVessel;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A casting table: one thing on it, worked by hand and poured into like the basin.
 *
 * <ul>
 *   <li>A <b>clay blank</b> on it, pressed with a pattern (any part, or any form of a material), becomes a clay {@link MoldItem} holding that
 *       shape; the pattern is not spent.</li>
 *   <li>A <b>pattern</b> on it, poured over with a metal melt, is spent: the metal sets round it and the result is a metal mold holding the
 *       same shape, as much melt as the pattern's own volume.</li>
 *   <li>A <b>mold</b> on it takes a pour as in the basin and is turned out by an empty hand once set.</li>
 * </ul>
 * It ticks only to glow while something on it is molten.
 */
public class CastingTableBlockEntity extends BlockEntity implements MeltReceiver {

    private ItemStack slot = ItemStack.EMPTY;

    public CastingTableBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.CASTING_TABLE.get(), pos, state);
    }

    public ItemStack slot() {
        return slot;
    }

    // --- the hand ----------------------------------------------------------------------------

    /** A click with {@code held}; returns whether it did anything. */
    public boolean use(Player player, net.minecraft.world.InteractionHand hand, ItemStack held, boolean sneaking) {
        if (level == null)
            return false;
        if (slot.isEmpty())
            return place(player, held);
        if (slot.is(FItems.CLAY_BLANK.get()) && !held.isEmpty() && press(held))
            return true;
        if (held.is(net.minecraft.world.item.Items.WATER_BUCKET))
            return quench(player, hand);
        if (!held.isEmpty())
            return false;
        // Empty hand: a set mold is turned out; anything else is taken off (a molten one only by a sneaking hand, which pays no price here).
        if (slot.getItem() instanceof MoldItem && !sneaking && MoldItem.isSet(slot, level)) {
            give(player, MoldItem.turnOut(slot));
            if (slot.isEmpty())
                slot = ItemStack.EMPTY;
            changed();
            return true;
        }
        if (slot.getItem() instanceof MoldItem && !MoldItem.contentOf(slot).isEmpty() && !sneaking)
            return false;
        give(player, slot);
        slot = ItemStack.EMPTY;
        changed();
        return true;
    }

    private boolean place(Player player, ItemStack held) {
        if (held.isEmpty())
            return false;
        if (!held.is(FItems.CLAY_BLANK.get()) && !(held.getItem() instanceof MoldItem) && Impression.of(held).isEmpty())
            return false;
        slot = held.copyWithCount(1);
        if (!player.getAbilities().instabuild)
            held.shrink(1);
        level.playSound(null, worldPosition, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.6f, 1.2f);
        changed();
        return true;
    }

    /** Presses {@code pattern} into the blank on the table: the blank becomes a clay mold of that shape, the pattern stays with the player. */
    private boolean press(ItemStack pattern) {
        Optional<Impression> impression = Impression.of(pattern);
        if (impression.isEmpty())
            return false;
        ItemStack mold = new ItemStack(FItems.PRESSED_MOLD.get());
        mold.set(FDataComponents.MOLD_IMPRESSION.get(), impression.get());
        slot = mold;
        level.playSound(null, worldPosition, SoundEvents.GRAVEL_PLACE, SoundSource.BLOCKS, 0.8f, 0.7f);
        changed();
        return true;
    }

    private boolean quench(Player player, net.minecraft.world.InteractionHand hand) {
        if (!(slot.getItem() instanceof MoldItem) || MoldItem.contentOf(slot).isEmpty())
            return false;
        if (ItemHeat.get(slot, level).value() <= AmbientTable.at(level, worldPosition).value())
            return false;
        ItemHeat.set(slot, AmbientTable.at(level, worldPosition), level);
        level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 2.0f);
        if (level instanceof ServerLevel server)
            server.sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5, 12, 0.25, 0.1, 0.25, 0.01);
        if (!player.getAbilities().instabuild)
            player.setItemInHand(hand, new ItemStack(net.minecraft.world.item.Items.BUCKET));
        changed();
        return true;
    }

    private static void give(Player player, ItemStack stack) {
        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    // --- the pour ----------------------------------------------------------------------------

    @Override
    public int pourIn(FluidStack offered, Tu pourTu) {
        if (level == null || offered.isEmpty() || slot.isEmpty())
            return 0;
        if (slot.getItem() instanceof MoldItem) {
            MoldItem.Fill fill = MoldItem.fill(slot, offered, pourTu, level);
            if (fill.fused()) {
                slot = ItemStack.EMPTY;
                level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 0.8f);
            }
            if (fill.added() > 0)
                changed();
            return fill.added();
        }
        if (slot.is(FItems.CLAY_BLANK.get()))
            return 0;
        // A pattern with metal poured over it: the metal sets round it, and the pattern is spent in the mold.
        Optional<Impression> impression = Impression.of(slot);
        Optional<CastingTable.Melt> melt = CastingTable.get().melt(offered);
        if (impression.isEmpty() || melt.isEmpty() || !melt.get().material().items(melt.get().id()).containsKey("ingot")
                || melt.get().material().kind().filter(k -> k == io.github.soundgoodizerfan.feedback.process.Material.Kind.METAL).isEmpty())
            return 0;
        ItemStack mold = new ItemStack(FItems.METAL_MOLD.get());
        mold.set(FModular.FILL.get(), GearBuild.Fill.stock(melt.get().id(), "ingot", 1));
        mold.set(FDataComponents.MOLD_IMPRESSION.get(), impression.get().forming(true));
        MoldItem.Fill fill = MoldItem.fill(mold, offered, pourTu, level);
        if (fill.added() <= 0)
            return 0;
        slot = mold;
        changed();
        return fill.added();
    }

    /** A vessel set above the table pours into it as it would into a basin. */
    public void tickServer() {
        if (level == null)
            return;
        if (level.getBlockEntity(worldPosition.above()) instanceof MoltenVessel source) {
            var tank = source.getTank();
            FluidStack offered = tank.drain(io.github.soundgoodizerfan.feedback.machine.MachineTuning.BASIN_POUR_MB_PER_TICK, IFluidHandler.FluidAction.SIMULATE);
            if (!offered.isEmpty()) {
                int took = pourIn(offered, source.getTemperature());
                if (took > 0)
                    source.onDrained(tank.drain(took, IFluidHandler.FluidAction.EXECUTE));
            }
        }
        // A molten mold glows as hot metal does; a set one, or none, is dark.
        boolean molten = slot.getItem() instanceof MoldItem && !MoldItem.contentOf(slot).isEmpty();
        Incandescence.apply(level, worldPosition, molten ? Incandescence.light(ItemHeat.get(slot, level).value()) : 0);
    }

    private void changed() {
        setChanged();
        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    // --- save and sync -----------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // always written: an empty update tag is skipped by the client (IBlockEntityExtension.onDataPacket), leaving the taken item drawn
        tag.put("Slot", slot.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        slot = ItemStack.parseOptional(registries, tag.getCompound("Slot"));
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

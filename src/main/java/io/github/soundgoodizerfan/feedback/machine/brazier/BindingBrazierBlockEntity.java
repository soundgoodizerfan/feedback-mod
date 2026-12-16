// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.brazier;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Feeds a bound fire spirit its essence while the vessel it faces is under the flame: a {@link HeatSource} at {@link #FIRE}. The essence
 * decays only as heat is drawn from it, never with idle time, so a vessel already at heat costs nothing. It never wears.
 * Shortcut: no catch-up across unloaded time.
 */
public class BindingBrazierBlockEntity extends BlockEntity implements HeatSource {

    /** What a bound fire spirit eats ({@code occultism:afrit_essence}). */
    public static final TagKey<Item> ESSENCE = TagKey.create(Registries.ITEM, Feedback.id("bound_fire"));

    /** An afrit's flame: past steel's melting point, short of a star's. Invented. */
    public static final Tu FIRE = new Tu(1850f);

    /** Ticks of drawn heat one essence gives before it has decayed (2 minutes). Invented. */
    private static final int TICKS_PER_ESSENCE = 2400;
    private static final int MAX_ESSENCE = 16;
    private static final float MARGIN_TU = 5f;

    private final ItemStackHandler essence = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(ESSENCE);
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_ESSENCE;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    /** Ticks of heat left in the essence already opened. */
    private int left;

    public BindingBrazierBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.BINDING_BRAZIER.get(), pos, state);
    }

    public ItemStackHandler handler() {
        return essence;
    }

    ItemStack takeAll() {
        ItemStack out = essence.getStackInSlot(0);
        essence.setStackInSlot(0, ItemStack.EMPTY);
        return out;
    }

    public void tickServer() {
        if (level == null)
            return;
        boolean wanted = wantsHeat();
        if (wanted && left <= 0 && !essence.getStackInSlot(0).isEmpty()) {
            essence.extractItem(0, 1, false);
            left = TICKS_PER_ESSENCE;
            Feedback.LOGGER.debug("Binding brazier at {} opened an essence, {} left", worldPosition, essence.getStackInSlot(0).getCount());
        }
        boolean burning = wanted && left > 0;
        if (burning) {
            left--;
            setChanged();
            HeatSource.radiate(this);
        }
        if (burning != getBlockState().getValue(BlockStateProperties.LIT))
            level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.LIT, burning), 3);
    }

    /** Whether the thing on the heated face is a body still under the flame. */
    private boolean wantsHeat() {
        return io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(level.getBlockEntity(worldPosition.relative(heatFacing()))) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body
                && body.getTemperature().value() < FIRE.value() - MARGIN_TU;
    }

    @Override
    public Tu getFireTu() {
        return getBlockState().getValue(BlockStateProperties.LIT) || left > 0 && wantsHeat() ? FIRE : AmbientTable.at(level, worldPosition);
    }

    @Override
    public Direction heatFacing() {
        return HeatSource.facingOf(getBlockState());
    }

    /** A spirit's flame wraps the face it is turned to. */
    @Override
    public float sideShare() {
        return 1f;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Essence", essence.serializeNBT(registries));
        tag.putInt("Left", left);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        essence.deserializeNBT(registries, tag.getCompound("Essence"));
        left = tag.getInt("Left");
    }
}

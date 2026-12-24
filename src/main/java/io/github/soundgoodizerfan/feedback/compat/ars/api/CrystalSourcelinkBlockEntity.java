// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.hollingsworth.arsnouveau.common.block.tile.SourcelinkTile;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An Ars sourcelink that makes Source through a crystal set in by hand; what drives the crystal is the subclass's. A crystal driven past
 * what it bears loses condition, gives less, nothing from half, and crumbles if taken out.
 *
 * <p>Extends Ars Nouveau's {@code SourcelinkTile} (All Rights Reserved; its owner allows compatibility work): storage, the push to jars and its
 * particles are Ars's. Rejected: its event queue and fuel pedestals.
 */
abstract class CrystalSourcelinkBlockEntity extends SourcelinkTile {

    /** The most Source a tick one driven block makes; a Source Hearth burns 0.2. */
    static final float MOST = 0.1f;
    /** A source gem's mana flow: a crystal of this much is a whole crystal. */
    private static final float WHOLE_FLOW = 24f;

    private ItemStack crystal = ItemStack.EMPTY;
    private float condition = 1f;
    private float owed;

    CrystalSourcelinkBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** One server tick of whatever drives the crystal. */
    abstract void drive();

    /** A material that passes mana and has a temperature it can be run at. */
    static Material asCrystal(ItemStack stack) {
        var all = MaterialTable.get().materials();
        Material m = Material.find(all, stack).map(Material.Located::material).orElse(null);
        return m != null && m.thermal().serviceTemperature().isPresent() && AttunementField.manaFlow(m, all) > 0f ? m : null;
    }

    ItemStack crystal() {
        return crystal;
    }

    Material material() {
        return crystal.isEmpty() ? null : asCrystal(crystal);
    }

    boolean cracked() {
        return condition < 1f;
    }

    void setCrystal(ItemStack stack) {
        crystal = stack;
        condition = 1f;
        show(false);
        updateBlock();
        setChanged();
    }

    /** How much of a whole crystal is working here, its cracks taken off. */
    float share() {
        Material made = material();
        return made == null ? 0f
                : AttunementField.manaFlow(made, MaterialTable.get().materials()) / WHOLE_FLOW * Math.max(0f, condition * 2f - 1f);
    }

    void wear(float amount) {
        if (condition <= 0.5f)
            return;
        condition = Math.max(0.5f, condition - amount);
        setChanged();
    }

    /** Banks {@code source}, which is a fraction of a unit a tick. */
    void give(float source) {
        owed += source;
        if (owed >= 1f && canAcceptSource()) {
            addSource((int) owed);
            owed -= (int) owed;
        }
        owed = Math.min(owed, 1f);
    }

    void show(boolean lit) {
        BlockState state = getBlockState();
        BlockState next = state.setValue(CrystalSourcelinkBlock.LIT, lit && !crystal.isEmpty())
                .setValue(CrystalSourcelinkBlock.CRYSTAL, crystal.isEmpty() ? CrystalSourcelinkBlock.Crystal.NONE
                        : cracked() ? CrystalSourcelinkBlock.Crystal.CRACKED : CrystalSourcelinkBlock.Crystal.WHOLE);
        if (next != state && level != null)
            level.setBlock(worldPosition, next, 3);
    }

    @Override
    public boolean usesEventQueue() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && !level.isClientSide)
            drive();
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Condition", condition);
        if (!crystal.isEmpty())
            tag.put("Crystal", crystal.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
        crystal = ItemStack.parseOptional(registries, tag.getCompound("Crystal"));
    }
}

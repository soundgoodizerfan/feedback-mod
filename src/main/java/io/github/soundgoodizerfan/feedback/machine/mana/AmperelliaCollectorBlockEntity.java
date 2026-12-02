// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.mana;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricRules;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Turns the sparks of an adjacent Amperellia into current: a source with a buffer. A spark is mana the flower already took from a pool;
 * it becomes {@link ManaTuning#EU_PER_MANA} Eu a point, less what wear costs. Lossy by design: a spark that arrives while the buffer is
 * full is lost, and each one that does adds a little wear (the collector's coil burns), which lowers every later conversion. Wear comes
 * only from sparks into a full buffer, never from running, and a collector with its load connected keeps its buffer low and stays sound.
 */
public class AmperelliaCollectorBlockEntity extends ElectricNode {

    private static final String BUFFER = "Buffer", WEAR = "Wear";

    private float buffer, wear;

    public AmperelliaCollectorBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.AMPERELLIA_COLLECTOR.get(), pos, state);
    }

    @Override
    public Role role() {
        return Role.SOURCE;
    }

    @Override
    public VoltageBand sourceBand() {
        return buffer >= ElectricRules.packetEu(ManaTuning.BAND) ? ManaTuning.BAND : null;
    }

    @Override
    public float sourceAmps() {
        return Math.min(ManaTuning.AMPS, buffer / ElectricRules.packetEu(ManaTuning.BAND));
    }

    /** Wear from 0 (new) to 1; readable so a Jade line can word it. */
    public float wear() {
        return wear;
    }

    /** A spark of {@code mana} reaches the collector; true if it was caught. */
    public boolean receiveSpark(int mana) {
        float eu = mana * ManaTuning.EU_PER_MANA * Math.max(0.2f, 1f - wear * ManaTuning.WEAR_LOSS);
        if (buffer + eu > ManaTuning.CAPACITY_EU) {
            wear = Math.min(1f, wear + ManaTuning.OVERLOAD_WEAR);
            setChanged();
            return false;
        }
        buffer += eu;
        setChanged();
        return true;
    }

    public void tickServer() {
        float drawn = getAmps() * ElectricRules.packetEu(ManaTuning.BAND);
        if (drawn > 0f) {
            buffer = Math.max(0f, buffer - drawn);
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat(BUFFER, buffer);
        tag.putFloat(WEAR, wear);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        buffer = tag.getFloat(BUFFER);
        wear = tag.getFloat(WEAR);
    }
}

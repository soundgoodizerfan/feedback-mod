// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.source;

import io.github.soundgoodizerfan.feedback.control.ChannelSource;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Takes the spell that strikes it and gives a controller what it was made of, never what it was: channel 0 is 1 for {@link #PULSE_TICKS}
 * after a spell lands, channel 1 the number of glyphs the spell held, channel 2 how many times it was amplified, channel 3 a reading a Glyph of
 * Gauge wrote into it (0 until one does). The counts hold until the next spell, so a controller can read them after the pulse. The block
 * signals; it does not decide. The listener that feeds it lives in {@code compat/ars/api} and reaches it only through {@link #receive}.
 */
public class SpellReceiverBlockEntity extends BlockEntity implements DataNode, ChannelSource {

    /** How long a landed spell reads as a pulse on channel 0. */
    public static final int PULSE_TICKS = 10;

    private int pulse;
    private int glyphs;
    private int amplified;
    private float gauge;

    public SpellReceiverBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SPELL_RECEIVER.get(), pos, state);
    }

    /** A spell resolved here: its glyph count and Amplify count (structure only). */
    public void receive(int glyphCount, int amplifyCount) {
        glyphs = glyphCount;
        amplified = amplifyCount;
        pulse = PULSE_TICKS;
        setChanged();
    }

    /** A Glyph of Gauge resolved here: the figure it read, as the caster's instrument shows it. */
    public void writeGauge(float reading) {
        gauge = reading;
        pulse = PULSE_TICKS;
        setChanged();
    }

    public void tickServer() {
        if (pulse > 0)
            pulse--;
    }

    @Override
    public float read(int channel) {
        return switch (channel) {
            case 0 -> pulse > 0 ? 1f : 0f;
            case 1 -> glyphs;
            case 2 -> amplified;
            case 3 -> gauge;
            default -> 0f;
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Pulse", pulse);
        tag.putInt("Glyphs", glyphs);
        tag.putInt("Amplified", amplified);
        tag.putFloat("Gauge", gauge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pulse = tag.getInt("Pulse");
        glyphs = tag.getInt("Glyphs");
        amplified = tag.getInt("Amplified");
        gauge = tag.getFloat("Gauge");
    }

    // --- DataNode -----------------------------------------------------------------------------

    @Override
    public BlockPos getNodePos() {
        return worldPosition;
    }

    @Override
    public Direction getNodeSide() {
        return null;
    }

    @Override
    public Level getNodeLevel() {
        return level;
    }

    @Override
    public BlockEntity getNodeOwner() {
        return this;
    }
}

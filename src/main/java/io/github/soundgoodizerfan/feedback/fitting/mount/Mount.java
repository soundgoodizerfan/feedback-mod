// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.mount;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.control.ChannelSource;
import io.github.soundgoodizerfan.feedback.control.data.DataSpec;
import io.github.soundgoodizerfan.feedback.control.data.Signals;
import io.github.soundgoodizerfan.feedback.fitting.SensorFitting;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.process.Circuit;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One instrument on one block face, and the data node a program links to. It is kept by {@link InstrumentStore}, not by the block:
 * any block can carry one, a crop or a plain stone as much as a machine. A mount made by {@link #probe} is never stored; it is the
 * view a carried reading and a Pivot Mast's sensing head are taken through.
 */
public final class Mount implements SensorFitting, ChannelSource {

    private final BlockPos pos;
    private final Direction face;
    private final ItemStack stack;
    /** The horizontal way the player faced when mounting: a flight or bearing sensor's front. */
    private final Direction front;
    @Nullable
    private final BlockPos aim;
    Level level;
    /** The block it was mounted on; another block there means the mount came off. */
    ResourceLocation host;
    boolean stored;
    /** Whatever the instrument keeps between samples; not saved. */
    private Object memory;

    Mount(Level level, BlockPos pos, Direction face, ItemStack stack, Direction front, @Nullable BlockPos aim) {
        this.level = level;
        this.pos = pos.immutable();
        this.face = face;
        this.stack = stack;
        this.front = front;
        this.aim = aim;
    }

    /** An unstored view of {@code stack} held to {@code face} of {@code pos}. */
    public static Mount probe(Level level, BlockPos pos, Direction face, ItemStack stack, Direction front) {
        return new Mount(level, pos, face, stack, front, null);
    }

    /** An unstored view of {@code stack} reading the cell {@code pos} itself: what is under a Pivot Mast's arm. */
    public static Mount at(Level level, BlockPos pos, ItemStack stack) {
        return new Mount(level, pos, Direction.UP, stack, Direction.NORTH, pos.immutable());
    }

    public Mountable instrument() {
        return (Mountable) stack.getItem();
    }

    public ItemStack stack() {
        return stack;
    }

    public Level level() {
        return level;
    }

    public BlockPos pos() {
        return pos;
    }

    public Direction face() {
        return face;
    }

    public Direction front() {
        return front;
    }

    /** The cell in front of the face. */
    public BlockPos ahead() {
        return aim != null ? aim : pos.relative(face);
    }

    /** Whether the block under it is a bare carrier, so that what it reads is the cell in front. */
    public boolean onCarrier() {
        return aim == null && level.getBlockState(pos).is(FTags.INSTRUMENT_CARRIERS);
    }

    /** The cell a reading of a block's own state is taken from: the block under it, or the cell in front of a carrier. */
    public BlockPos subject() {
        return aim != null ? aim : onCarrier() ? ahead() : pos;
    }

    public BlockState subjectState() {
        return level.getBlockState(subject());
    }

    /**
     * The block entity of this type the instrument is on: the host's if it is one, or for a carrier (or a bare probe) the one in the
     * cell it looks at. Null when there is none, and the instrument reads its surroundings or nothing.
     */
    @Nullable
    public <T> T find(Class<T> type) {
        if (aim == null) {
            BlockEntity own = level.getBlockEntity(pos);
            if (type.isInstance(own))
                return type.cast(own);
            if (!onCarrier())
                return null;
        }
        BlockEntity other = level.getBlockEntity(ahead());
        return type.isInstance(other) ? type.cast(other) : null;
    }

    /** As {@link #find(Class)}, for a thing a block entity exposes through a lookup (a port) rather than is: the first non-null answer, the host's then the one ahead. */
    @Nullable
    public <T> T find(java.util.function.Function<BlockEntity, T> lookup) {
        if (aim == null) {
            T own = lookup.apply(level.getBlockEntity(pos));
            if (own != null)
                return own;
            if (!onCarrier())
                return null;
        }
        return lookup.apply(level.getBlockEntity(ahead()));
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public <T> T memory(Class<T> type) {
        return type.isInstance(memory) ? (T) memory : null;
    }

    public void remember(Object value) {
        memory = value;
    }

    /** The instrument as fitted: a built-in circuit narrows its step. */
    public Instrument self() {
        return Instruments.fitted(stack, instrument(), level);
    }

    /** The figure as this instrument sends it: NaN where there is nothing to read or it is too faint for it. */
    public float value(Quantity quantity, int channel) {
        float truth = instrument().truth(this, quantity, channel);
        if (Float.isNaN(truth))
            return Float.NaN;
        Instrument self = self();
        if (!Instruments.readable(self, quantity, truth, Circuit.of(stack, level).gain()))
            return Float.NaN;
        return self.shown(quantity, truth);
    }

    // --- Instrument -------------------------------------------------------------------------------

    @Override
    public boolean canRead(Quantity quantity) {
        return instrument().offers(this).contains(quantity);
    }

    @Override
    public float resolution(Quantity quantity) {
        return self().resolution(quantity);
    }

    @Override
    public float floor(Quantity quantity) {
        return instrument().floor(quantity);
    }

    @Override
    public Component label() {
        return self().label();
    }

    @Override
    public Component readValue() {
        return instrument().report(this);
    }

    @Override
    public float readRaw() {
        if (instrument().channelled())
            return instrument().channel(this, 0);
        List<Quantity> offered = instrument().offers(this);
        return offered.isEmpty() ? Float.NaN : value(offered.getFirst(), 0);
    }

    @Override
    public float read(int channel) {
        return instrument().channelled() ? instrument().channel(this, channel) : readRaw();
    }

    @Override
    public boolean offersChannels() {
        return instrument().channelled();
    }

    // --- Fitting ----------------------------------------------------------------------------------

    @Override
    public ItemStack getPickItem() {
        return stack.copy();
    }

    @Override
    public void onRemoved() {
        unlinkAll();
    }

    // --- DataNode ---------------------------------------------------------------------------------

    @Override
    public BlockPos getNodePos() {
        return pos;
    }

    @Override
    public Direction getNodeSide() {
        return face;
    }

    @Override
    public Level getNodeLevel() {
        return level;
    }

    /** The host's block entity, or null for a block with none: nothing may count on it. */
    @Override
    public BlockEntity getNodeOwner() {
        return level.getBlockEntity(pos);
    }

    @Override
    public boolean isNodeValid() {
        return stored;
    }

    @Override
    public DataSpec dataSpec() {
        Set<ResourceLocation> reads = new HashSet<>();
        if (instrument().channelled())
            reads.add(Signals.CONTROL);
        for (Quantity quantity : instrument().offers(this))
            reads.add(Signals.of(quantity));
        return new DataSpec(DataSpec.kindsOf(level.getBlockState(pos).getBlock()), reads, false);
    }

    @Override
    public float readSignal(ResourceLocation signal, int channel) {
        if (Signals.CONTROL.equals(signal) && instrument().channelled())
            return instrument().channel(this, channel);
        Quantity quantity = Signals.quantity(signal);
        return quantity != null && instrument().offers(this).contains(quantity) ? value(quantity, channel) : Float.NaN;
    }
}

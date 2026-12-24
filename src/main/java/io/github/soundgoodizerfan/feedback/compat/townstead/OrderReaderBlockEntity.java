// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead;

import java.util.List;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.control.data.DataSpec;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reads the order sheet beside it and gives a controller its lines: how many there are ({@code lines}), and for line n counting from 1 its
 * {@code target}, how many are {@code stored} in the village's storage, whether it is {@code paused}, and its name as text ({@code item(n)}).
 * Read-only. It asks {@link #source} once a second, and only while it is linked to something; the api package fills the source when
 * Townstead is present, so without it, or without a sheet beside it, there are no lines.
 */
public class OrderReaderBlockEntity extends BlockEntity implements DataNode {

    /** One line of a sheet. */
    public record Line(String name, int target, int stored, boolean paused) {
    }

    /** Where the lines come from: the order sheets touching {@code pos}, in order. */
    public interface Source {
        List<Line> lines(ServerLevel level, BlockPos pos);
    }

    /** Filled from {@code compat/townstead/api} when Townstead is loaded. */
    public static volatile Source source = (level, pos) -> List.of();

    public static final ResourceLocation LINES = ResourceLocation.fromNamespaceAndPath("feedback", "lines");
    public static final ResourceLocation TARGET = ResourceLocation.fromNamespaceAndPath("feedback", "target");
    public static final ResourceLocation STORED = ResourceLocation.fromNamespaceAndPath("feedback", "stored");
    public static final ResourceLocation PAUSED = ResourceLocation.fromNamespaceAndPath("feedback", "paused");

    private static final int REFRESH_TICKS = 20;

    private List<Line> lines = List.of();
    private int countdown;

    public OrderReaderBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.ORDER_READER.get(), pos, state);
    }

    public void tickServer() {
        if (--countdown > 0 || !(level instanceof ServerLevel server))
            return;
        countdown = REFRESH_TICKS;
        if (getNodeLinks().isEmpty()) {
            lines = List.of();
            return;
        }
        lines = source.lines(server, worldPosition);
        TownsteadCompat.applied("computers read order sheets");
    }

    @Nullable
    private Line line(int channel) {
        return channel >= 1 && channel <= lines.size() ? lines.get(channel - 1) : null;
    }

    @Override
    public DataSpec dataSpec() {
        return new DataSpec(DataSpec.kindsOf(getBlockState().getBlock()), Set.of(LINES, TARGET, STORED, PAUSED), false);
    }

    @Override
    public float readSignal(ResourceLocation signal, int channel) {
        if (LINES.equals(signal))
            return lines.size();
        Line line = line(channel);
        if (line == null)
            return Float.NaN;
        if (TARGET.equals(signal))
            return line.target();
        if (STORED.equals(signal))
            return line.stored();
        return PAUSED.equals(signal) ? (line.paused() ? 1f : 0f) : Float.NaN;
    }

    @Nullable
    @Override
    public String readText(String method, int channel) {
        if (!"item".equals(method))
            return null;
        // Empty, not null, past the last line: null would fall through to the number path and fault with no_method.
        Line line = line(channel);
        return line == null ? "" : line.name();
    }

    @Override
    public BlockPos getNodePos() {
        return worldPosition;
    }

    @Nullable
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

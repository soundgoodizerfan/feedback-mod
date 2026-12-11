// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.display;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One tile of a Phosphor Display. Tiles facing the same way in a flat rectangle join into one screen of up to
 * {@link #MAX_TILES} x {@link #MAX_TILES} tiles, {@link #COLS} x {@link #ROWS} characters each (Feedtape spec §7, §12). The
 * screen's text and colour live on its origin tile (bottom left, as the viewer sees it); a program links to any tile and
 * writes through it. Glass and glowstone: the phosphor lights where it is told, nothing here decides what to show.
 *
 * <p>Cost: a write changes the origin's rows and marks it; the origin's tick sends at most one block update a tick, and only
 * after a change. The screen's shape is found by walking at most {@link #MAX_TILES} tiles each way, on demand.
 */
public class PhosphorDisplayBlockEntity extends BlockEntity implements DataNode {

    public static final int COLS = 16, ROWS = 8, MAX_TILES = 8;
    /** Glowstone's own warm amber, until a dye tints the screen. */
    public static final int AMBER = 0xFFB000;

    private final List<String> rows = new ArrayList<>();
    private int color = AMBER;
    private boolean dirty;

    public PhosphorDisplayBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.PHOSPHOR_DISPLAY.get(), pos, state);
    }

    /** A joined screen: its origin tile, size in tiles, and which way it faces. */
    public record Screen(BlockPos origin, int width, int height, Direction facing) {
        public int cols() {
            return width * COLS;
        }

        public int rows() {
            return height * ROWS;
        }

        /** The viewer's right along the screen. */
        public Direction right() {
            return facing.getCounterClockWise();
        }
    }

    private static boolean tile(Level level, BlockPos pos, Direction facing) {
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof PhosphorDisplayBlock && s.getValue(PhosphorDisplayBlock.FACING) == facing;
    }

    /** The screen the tile at {@code pos} belongs to; a tile outside a clean rectangle is a screen of its own. */
    public static Screen screenAt(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        // A just-broken display can still be drawn for a frame, with air already in its place.
        if (!(state.getBlock() instanceof PhosphorDisplayBlock))
            return new Screen(pos, 1, 1, Direction.NORTH);
        Direction facing = state.getValue(PhosphorDisplayBlock.FACING);
        Direction right = facing.getCounterClockWise(), left = right.getOpposite();
        BlockPos bottom = pos;
        for (int i = 0; i < MAX_TILES - 1 && tile(level, bottom.below(), facing); i++)
            bottom = bottom.below();
        BlockPos origin = bottom;
        for (int i = 0; i < MAX_TILES - 1 && tile(level, origin.relative(left), facing); i++)
            origin = origin.relative(left);
        int w = 1, h = 1;
        while (w < MAX_TILES && tile(level, origin.relative(right, w), facing))
            w++;
        while (h < MAX_TILES && tile(level, origin.above(h), facing))
            h++;
        int dx = (pos.getX() - origin.getX()) * right.getStepX() + (pos.getZ() - origin.getZ()) * right.getStepZ();
        int dy = pos.getY() - origin.getY();
        boolean inside = dx >= 0 && dx < w && dy >= 0 && dy < h;
        for (int x = 0; inside && x < w; x++)
            for (int y = 0; inside && y < h; y++)
                inside = tile(level, origin.relative(right, x).above(y), facing);
        return inside ? new Screen(origin, w, h, facing) : new Screen(pos, 1, 1, facing);
    }

    public Screen screen() {
        return screenAt(level, worldPosition);
    }

    /** The origin tile of this tile's screen, where the text lives. */
    @Nullable
    public PhosphorDisplayBlockEntity origin() {
        return level == null ? null : level.getBlockEntity(screen().origin()) instanceof PhosphorDisplayBlockEntity o ? o : null;
    }

    // --- what a program does (FeedtapeHost) -------------------------------------------------

    /** Writes a line below the last, scrolling the screen up when it is full. */
    public void print(String text) {
        PhosphorDisplayBlockEntity o = origin();
        if (o == null)
            return;
        Screen s = screen();
        for (String line : text.split("\n", -1)) {
            o.rows.add(cut(line, s.cols()));
            while (o.rows.size() > s.rows())
                o.rows.remove(0);
        }
        o.mark();
    }

    /** Sets row {@code row} (1 at the top) to {@code text}; a row past the bottom is ignored. */
    public void write(int row, String text) {
        PhosphorDisplayBlockEntity o = origin();
        Screen s = screen();
        if (o == null || row < 1 || row > s.rows())
            return;
        while (o.rows.size() < row)
            o.rows.add("");
        o.rows.set(row - 1, cut(text, s.cols()));
        o.mark();
    }

    public void clear() {
        PhosphorDisplayBlockEntity o = origin();
        if (o == null || o.rows.isEmpty())
            return;
        o.rows.clear();
        o.mark();
    }

    /** A dye on any tile tints the whole screen. */
    public void tint(int rgb) {
        PhosphorDisplayBlockEntity o = origin();
        if (o == null || o.color == rgb)
            return;
        o.color = rgb;
        o.mark();
    }

    private static String cut(String s, int cols) {
        return s.length() > cols ? s.substring(0, cols) : s;
    }

    private void mark() {
        dirty = true;
        setChanged();
    }

    /** Server tick: sends one update after a change, however many writes made it. */
    public void tickServer() {
        if (dirty && level != null) {
            dirty = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public List<String> rows() {
        return rows;
    }

    public int color() {
        return color;
    }

    // --- DataNode ---------------------------------------------------------------------------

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

    // --- sync and save ----------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (String r : rows)
            list.add(StringTag.valueOf(r));
        tag.put("Rows", list);
        tag.putInt("Color", color);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        rows.clear();
        for (Tag t : tag.getList("Rows", Tag.TAG_STRING))
            rows.add(t.getAsString());
        color = tag.contains("Color") ? tag.getInt("Color") : AMBER;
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
}

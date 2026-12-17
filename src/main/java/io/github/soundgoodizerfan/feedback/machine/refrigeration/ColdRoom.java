// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.refrigeration;

import io.github.soundgoodizerfan.feedback.core.multiblock.RoomAssembler;
import io.github.soundgoodizerfan.feedback.machine.column.PetrochemTuning;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.core.thermal.Refrigerable;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The room a Refrigeration Unit faces: a bounded flood fill out from the unit through everything
 * that is not a wall, found by shape and never by block. Each wall face the fill meets leaks its
 * material's thermal conductivity; an opening (a cell that sees the sky, or the edge of the box)
 * leaks {@link PetrochemTuning#ROOM_OPENING_LEAK}. A gap never un-forms the room, it only raises the leak.
 * The fill is recomputed, never stored.
 *
 * <p>Taken from Firmalife's Climate Station (MIT, design only, no code): a bounded 6-direction flood
 * fill against a wall predicate, an interior set the owner keeps, a block count shown to the player.
 * Not taken: its wall block tag, its fixed decay multipliers and its biome-set cold; here the walls
 * are physical and the room is a temperature.
 */
final class ColdRoom {

    /** What a fill found. {@code interior} is block positions as longs; {@code min}/{@code max} bound them. */
    record Scan(LongOpenHashSet interior, int openings, float leak, List<RefrigerationUnitBlockEntity> units,
                List<Refrigerable> boxes, List<BlockPos> openingAt, BlockPos min, BlockPos max) {

        int volume() {
            return interior.size();
        }
    }

    private ColdRoom() {}

    /** A full block, or a closed door, trapdoor or gate: what holds air. */
    static boolean wall(Level level, BlockPos pos, BlockState state) {
        if (state.isAir())
            return false;
        if (state.isCollisionShapeFullBlock(level, pos))
            return true;
        return (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES))
                && state.hasProperty(BlockStateProperties.OPEN) && !state.getValue(BlockStateProperties.OPEN);
    }

    static Scan scan(Level level, BlockPos origin) {
        int r = PetrochemTuning.ROOM_RADIUS;
        var materials = MaterialTable.get().materials();
        Map<Block, Float> leaks = new HashMap<>();
        List<RefrigerationUnitBlockEntity> units = new ArrayList<>();
        List<Refrigerable> boxes = new ArrayList<>();
        List<BlockPos> openingAt = new ArrayList<>();
        float[] leak = {0f};
        int[] openings = {0};
        LongOpenHashSet interior = RoomAssembler.flood(level, origin, (lv, from, n) -> {
            if (Math.abs(n.getX() - origin.getX()) > r || Math.abs(n.getY() - origin.getY()) > r || Math.abs(n.getZ() - origin.getZ()) > r
                    || !lv.isLoaded(n))
                return RoomAssembler.Face.OUT;
            if (wall(lv, n, lv.getBlockState(n)))
                return RoomAssembler.Face.WALL;
            return lv.canSeeSky(n) ? RoomAssembler.Face.HOLE : RoomAssembler.Face.ROOM;
        }, (from, n, kind) -> {
            switch (kind) {
                case OUT, HOLE -> {
                    openings[0]++;
                    leak[0] += PetrochemTuning.ROOM_OPENING_LEAK;
                    // An unloaded neighbour is unknown air: counted as a gap, never as a seal.
                    if ((kind == RoomAssembler.Face.HOLE || level.isLoaded(n)) && openingAt.size() < 64)
                        openingAt.add(n.immutable());
                }
                case WALL -> {
                    BlockState state = level.getBlockState(n);
                    // A wall beside the unit itself is not a wall of the room.
                    if (!from.equals(origin))
                        leak[0] += leaks.computeIfAbsent(state.getBlock(), b -> Material.find(materials, b.asItem())
                                .flatMap(l -> l.material().thermal().conductivity()).map(Conductance::workPerTickPerTu)
                                .orElse(PetrochemTuning.ROOM_WALL_DEFAULT_LEAK));
                    if (state.hasBlockEntity()) {
                        BlockEntity be = level.getBlockEntity(n);
                        if (be instanceof RefrigerationUnitBlockEntity u && !units.contains(u))
                            units.add(u);
                        else if (be instanceof Refrigerable box && !boxes.contains(box))
                            boxes.add(box);
                    }
                }
                default -> {
                }
            }
        });
        int[] lo = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE}, hi = {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (long l : interior) {
            BlockPos n = BlockPos.of(l);
            lo[0] = Math.min(lo[0], n.getX());
            lo[1] = Math.min(lo[1], n.getY());
            lo[2] = Math.min(lo[2], n.getZ());
            hi[0] = Math.max(hi[0], n.getX());
            hi[1] = Math.max(hi[1], n.getY());
            hi[2] = Math.max(hi[2], n.getZ());
        }
        if (interior.isEmpty())
            return new Scan(interior, openings[0], leak[0], units, boxes, openingAt, origin, origin);
        return new Scan(interior, openings[0], leak[0], units, boxes, openingAt, new BlockPos(lo[0], lo[1], lo[2]), new BlockPos(hi[0], hi[1], hi[2]));
    }
}

/*
 * Feedback -- a Minecraft technology mod.
 * Copyright (C) 2026 soundgoodizerfan
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * Assets under src/main/resources/assets are NOT covered by this licence.
 * See LICENSE-ASSETS.
 */
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A full-size rotation block standing at any quarter step: the voxels its shape reaches into hold its state and share one
 * negative id in the cells' weld slot (never a weld group, see {@link Welds}); the rest of its block stays free for motes.
 * Saving, collision and moving with a body are then the voxels' own. The min corner is found from the voxels holding the id
 * and where the shape starts, so a part turned by a put-back needs no stored offset.
 *
 * <p>All positions here are voxel coordinates.
 */
public final class BigParts {

    private static final int N = MicroCellBlockEntity.N;

    private BigParts() {
    }

    public static BlockPos voxel(BlockPos cell, int index) {
        return new BlockPos(cell.getX() * N + (index & 3), cell.getY() * N + (index >> 2 & 3), cell.getZ() * N + (index >> 4));
    }

    public static int index(BlockPos v) {
        return MicroCellBlockEntity.index(Math.floorMod(v.getX(), N), Math.floorMod(v.getY(), N), Math.floorMod(v.getZ(), N));
    }

    @Nullable
    public static MicroCellBlockEntity cell(Level level, BlockPos v) {
        return level.getBlockEntity(MicroPlacer.cellOf(v.getX(), v.getY(), v.getZ())) instanceof MicroCellBlockEntity c ? c : null;
    }

    /** The part id of the voxel at {@code v}: negative, or 0 if it is not of a part. */
    public static int id(Level level, BlockPos v) {
        MicroCellBlockEntity c = cell(level, v);
        return c == null ? 0 : Math.min(0, c.weld(index(v)));
    }

    /**
     * The voxels of its block a part of {@code state} stands in, one bit per voxel index: those its shape reaches into. The rest of
     * the block is free for motes.
     */
    public static long cells(BlockState state) {
        long out = 0;
        for (AABB b : state.getShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs())
            for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++)
                if (b.intersects((i & 3) / 4.0, (i >> 2 & 3) / 4.0, (i >> 4) / 4.0,
                        ((i & 3) + 1) / 4.0, ((i >> 2 & 3) + 1) / 4.0, ((i >> 4) + 1) / 4.0))
                    out |= 1L << i;
        return out == 0 ? -1L : out;
    }

    /** The min corner of the block the part at voxel {@code v} draws: found from the part's own voxels and where its shape starts. */
    public static BlockPos min(Level level, BlockPos v) {
        int id = id(level, v);
        MicroCellBlockEntity c = cell(level, v);
        if (id == 0 || c == null || c.get(index(v)) == null)
            return v;
        long mask = cells(c.get(index(v)));
        java.util.Set<BlockPos> seen = new java.util.HashSet<>(java.util.Set.of(v));
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>(seen);
        int x = v.getX(), y = v.getY(), z = v.getZ();
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            x = Math.min(x, at.getX());
            y = Math.min(y, at.getY());
            z = Math.min(z, at.getZ());
            for (Direction d : Direction.values()) {
                BlockPos next = at.relative(d);
                if (id(level, next) == id && seen.add(next))
                    queue.add(next);
            }
        }
        return new BlockPos(x - first(mask, 0), y - first(mask, 1), z - first(mask, 2));
    }

    /** The lowest layer of {@code mask} along axis {@code a} (0 x, 1 y, 2 z). */
    private static int first(long mask, int a) {
        int out = N - 1;
        for (long m = mask; m != 0; m &= m - 1)
            out = Math.min(out, Long.numberOfTrailingZeros(m) >> 2 * a & 3);
        return out;
    }

    private static int last(long mask, int a) {
        int out = 0;
        for (long m = mask; m != 0; m &= m - 1)
            out = Math.max(out, Long.numberOfTrailingZeros(m) >> 2 * a & 3);
        return out;
    }

    /** The one voxel that holds the part's joint: the nearest it has to the layer away from its facing, at 1, 1 across. */
    public static BlockPos core(BlockPos min, BlockState state) {
        Direction facing = facing(state);
        int a = facing.getAxis().ordinal();
        boolean positive = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        int best = 0, score = Integer.MAX_VALUE;
        for (long m = cells(state); m != 0; m &= m - 1) {
            int i = Long.numberOfTrailingZeros(m);
            int s = 0;
            for (int axis = 0; axis < 3; axis++) {
                int p = i >> 2 * axis & 3;
                s += axis == a ? 100 * (positive ? p : N - 1 - p) : (p - 1) * (p - 1);
            }
            if (s < score) {
                score = s;
                best = i;
            }
        }
        return min.offset(best & 3, best >> 2 & 3, best >> 4);
    }

    /** The way a part's state faces; one with only an axle is taken as facing its positive end. */
    public static Direction facing(BlockState state) {
        if (state.hasProperty(BlockStateProperties.FACING))
            return state.getValue(BlockStateProperties.FACING);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return state.hasProperty(BlockStateProperties.AXIS)
                ? Direction.fromAxisAndDirection(state.getValue(BlockStateProperties.AXIS), Direction.AxisDirection.POSITIVE) : Direction.UP;
    }

    /** The voxel positions a part of {@code state} with its block's min corner at {@code min} stands in. */
    public static List<BlockPos> all(BlockPos min, BlockState state) {
        List<BlockPos> out = new ArrayList<>(MicroCellBlockEntity.VOXELS);
        for (long m = cells(state); m != 0; m &= m - 1) {
            int i = Long.numberOfTrailingZeros(m);
            out.add(min.offset(i & 3, i >> 2 & 3, i >> 4));
        }
        return out;
    }

    /**
     * Places {@code held}, a rotation block, at the quarter step the click names: out from the clicked face, centred on the
     * hit point across it. False if anything stands where its shape would.
     */
    public static boolean place(Player player, ItemStack held, BlockHitResult hit) {
        Level level = player.level();
        Direction face = hit.getDirection();
        BlockPos front = MicroPlacer.voxelInFront(hit.getLocation(), face);
        var block = ((net.minecraft.world.item.BlockItem) held.getItem()).getBlock();
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.FACING))
            state = state.setValue(BlockStateProperties.FACING, face);
        else if (state.hasProperty(BlockStateProperties.AXIS))
            state = state.setValue(BlockStateProperties.AXIS, face.getAxis());
        else
            state = block.getStateForPlacement(new net.minecraft.world.item.context.BlockPlaceContext(player,
                    net.minecraft.world.InteractionHand.MAIN_HAND, held, hit));
        if (state == null)
            return false;
        long mask = cells(state);
        int[] at = {front.getX(), front.getY(), front.getZ()};
        double[] point = {hit.getLocation().x, hit.getLocation().y, hit.getLocation().z};
        // Along the clicked face's axis the shape, not the block, starts against the face.
        for (int a = 0; a < 3; a++)
            if (a != face.getAxis().ordinal())
                at[a] = (int) Math.round(point[a] * N) - N / 2;
            else
                at[a] -= face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? first(mask, a) : last(mask, a);
        BlockPos min = new BlockPos(at[0], at[1], at[2]);
        List<BlockPos> voxels = all(min, state);
        for (BlockPos v : voxels) {
            BlockPos c = MicroPlacer.cellOf(v.getX(), v.getY(), v.getZ());
            BlockState there = level.getBlockState(c);
            MicroCellBlockEntity cell = cell(level, v);
            if (level.isOutsideBuildHeight(c) || !level.mayInteract(player, c)
                    || (cell != null ? cell.get(index(v)) != null : !(there.isAir() || there.canBeReplaced() && there.getFluidState().isEmpty())))
                return false;
        }
        AABB box = state.getShape(level, BlockPos.ZERO).bounds().move(min.getX() / (double) N, min.getY() / (double) N, min.getZ() / (double) N);
        if (!level.getEntitiesOfClass(LivingEntity.class, box).isEmpty())
            return false;
        int id = -1 - ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE - 1);
        for (BlockPos v : voxels) {
            MicroPlacer.put(level, v.getX(), v.getY(), v.getZ(), state);
            MicroCellBlockEntity cell = cell(level, v);
            if (cell != null) {
                cell.setWeld(index(v), id);
                cell.commit();
            }
        }
        var sound = state.getSoundType();
        level.playSound(null, MicroPlacer.cellOf(front.getX(), front.getY(), front.getZ()), sound.getPlaceSound(),
                net.minecraft.sounds.SoundSource.BLOCKS, (sound.getVolume() + 1f) / 2f, sound.getPitch() * 0.8f);
        if (!player.isCreative())
            held.shrink(1);
        return true;
    }

    /** Takes out the whole part the voxel at {@code v} is of and gives one bearing back. False if its joint cannot let go. */
    public static boolean remove(net.minecraft.server.level.ServerPlayer player, BlockPos v) {
        var level = player.serverLevel();
        BlockPos min = min(level, v);
        MicroCellBlockEntity c = cell(level, v);
        BlockState part = c.get(index(v));
        BlockPos core = core(min, part);
        MicroCellBlockEntity home = cell(level, core);
        // A fitted tire comes back with its hub.
        if (home != null && home.get(index(core)) != null && home.get(index(core)).getBlock() instanceof TireHubBlock)
            TireHubBlock.giveBack(player, home.get(index(core)));
        if (home != null && home.bearing(index(core)) != null) {
            String said = MicroBearings.toggle(level, home.getBlockPos(), index(core));
            if (!said.equals("disassembled")) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.rotary_bearing." + said), true);
                return false;
            }
        }
        BlockState was = null;
        for (BlockPos p : all(min, part)) {
            BlockState taken = MicroPlacer.take(level, p.getX(), p.getY(), p.getZ());
            was = taken != null ? taken : was;
        }
        if (was == null)
            return false;
        var sound = was.getSoundType();
        level.playSound(null, MicroPlacer.cellOf(v.getX(), v.getY(), v.getZ()), sound.getBreakSound(),
                net.minecraft.sounds.SoundSource.BLOCKS, (sound.getVolume() + 1f) / 2f, sound.getPitch() * 0.8f);
        if (!player.isCreative()) {
            ItemStack back = new ItemStack(was.getBlock());
            if (!player.getInventory().add(back))
                player.drop(back, false);
        }
        return true;
    }
}

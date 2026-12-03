// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import io.github.soundgoodizerfan.feedback.machine.bearing.Joint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The weld tool ({@link Welds}): use one corner, then the other, to weld the box between; sneak-use something welded to
 * cut its whole group, or anything unwelded to forget a first corner. A corner is a voxel on a cell, else a whole block.
 * Welded things near the aim are marked while it is held.
 */
public class WeldToolItem extends Item {

    private static final String CORNER = "WeldCorner";

    public WeldToolItem(Properties properties) {
        super(properties);
    }

    /** Before the block's own use, so a bearing or a machine does not take the click. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || context.getPlayer() == null)
            return InteractionResult.SUCCESS;
        var player = context.getPlayer();
        BlockPos pos = context.getClickedPos(), lo, hi;
        int group, n = MicroCellBlockEntity.N;
        if (level.getBlockEntity(pos) instanceof MicroCellBlockEntity cell) {
            int i = cell.pick(context.getClickLocation(), context.getClickedFace());
            if (i < 0 || cell.get(i) == null)
                return InteractionResult.FAIL;
            lo = hi = voxelPos(pos, i);
            group = Welds.voxel(level, lo);
        } else {
            lo = new BlockPos(pos.getX() * n, pos.getY() * n, pos.getZ() * n);
            hi = lo.offset(n - 1, n - 1, n - 1);
            group = Welds.block(level, pos);
        }
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int[] first = tag.getIntArray(CORNER);
        Component said;
        if (player.isShiftKeyDown()) {
            Welds.cut(level, group);
            tag.remove(CORNER);
            said = Component.translatable(group != 0 ? "feedback.weld.cut" : "feedback.weld.cleared");
        } else if (!level.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        } else if (first.length != 6) {
            tag.putIntArray(CORNER, new int[] {lo.getX(), lo.getY(), lo.getZ(), hi.getX(), hi.getY(), hi.getZ()});
            said = Component.translatable("feedback.weld.corner");
        } else if (Joint.parentOf(level, firstBlock(first, n)) != Joint.parentOf(level, pos)) {
            // Two bodies (or a body and the world): they become one body.
            String joined = Glue.merge(level, firstBlock(first, n), pos);
            tag.remove(CORNER);
            said = Component.translatable("feedback.weld." + joined);
        } else {
            int count = Welds.weld(level, BlockPos.min(lo, new BlockPos(first[0], first[1], first[2])),
                    BlockPos.max(hi, new BlockPos(first[3], first[4], first[5])));
            tag.remove(CORNER);
            said = count < 0 ? Component.translatable("feedback.weld.too_far") : Component.translatable("feedback.weld.welded", count);
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        player.displayClientMessage(said, true);
        return InteractionResult.SUCCESS;
    }

    private static BlockPos firstBlock(int[] corner, int n) {
        return new BlockPos(Math.floorDiv(corner[0], n), Math.floorDiv(corner[1], n), Math.floorDiv(corner[2], n));
    }

    private static BlockPos voxelPos(BlockPos cell, int index) {
        int n = MicroCellBlockEntity.N;
        for (int x = 0; x < n; x++)
            for (int y = 0; y < n; y++)
                for (int z = 0; z < n; z++)
                    if (MicroCellBlockEntity.index(x, y, z) == index)
                        return new BlockPos(cell.getX() * n + x, cell.getY() * n + y, cell.getZ() * n + z);
        throw new IllegalArgumentException("voxel " + index);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (entity instanceof ServerPlayer player && level.getGameTime() % 10 == 0
                && (selected || player.getOffhandItem() == stack))
            Welds.show(player);
    }
}

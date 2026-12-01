// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.tube;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

/** A tube station; {@link #FACING} points at the tube it loads into and unloads from. */
public class TubeStationBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /** Mirrors models/block/tube_station.json drawn facing north: the plate body and the tube mouth on the front. */
    private static final int[][] BOXES = {{2, 2, 2, 14, 14, 14}, {5, 5, 0, 11, 11, 2}};

    /** BOXES turned to each facing like the blockstate's rotations (north none, y 90 east, y 180 south, y 270 west, x 270 up, x 90 down). */
    private static final net.minecraft.world.phys.shapes.VoxelShape[] SHAPES = new net.minecraft.world.phys.shapes.VoxelShape[6];

    static {
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            net.minecraft.world.phys.shapes.VoxelShape s = net.minecraft.world.phys.shapes.Shapes.empty();
            for (int[] b : BOXES) {
                double[] p = turn(d, b[0], b[1], b[2]), q = turn(d, b[3], b[4], b[5]);
                s = net.minecraft.world.phys.shapes.Shapes.or(s, Block.box(Math.min(p[0], q[0]), Math.min(p[1], q[1]), Math.min(p[2], q[2]),
                        Math.max(p[0], q[0]), Math.max(p[1], q[1]), Math.max(p[2], q[2])));
            }
            SHAPES[d.get3DDataValue()] = s;
        }
    }

    private static double[] turn(net.minecraft.core.Direction d, int x, int y, int z) {
        return switch (d) {
            case SOUTH -> new double[]{16 - x, y, 16 - z};
            case EAST -> new double[]{16 - z, y, x};
            case WEST -> new double[]{z, y, 16 - x};
            case UP -> new double[]{x, 16 - z, y};
            case DOWN -> new double[]{x, z, 16 - y};
            default -> new double[]{x, y, z};
        };
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
            net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return multiStage ? super.getShape(state, level, pos, ctx) : SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    private final boolean multiStage;

    public TubeStationBlock(Properties properties, boolean multiStage) {
        super(properties);
        this.multiStage = multiStage;
        registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    public boolean multiStage() {
        return multiStage;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TubeStationBlockEntity st))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (stack.getItem() instanceof DyeItem dye) {
            if (!level.isClientSide) {
                // Plain: where unsorted units go. Sneaking: where units in every band go. From the off hand, with the
                // main hand empty, on a multi-stage station: where rejects go.
                if (player.isShiftKeyDown() && !st.rules().isEmpty())
                    st.setMatchAddress(dye.getDyeColor());
                else if (hand == InteractionHand.OFF_HAND && st.multiStage())
                    st.setRejectAddress(dye.getDyeColor());
                else
                    st.setAddress(dye.getDyeColor());
                report(player, st);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(io.github.soundgoodizerfan.feedback.registry.FItems.SORT_GAUGE.get())) {
            if (!level.isClientSide) {
                st.cycleRule(player.isShiftKeyDown());
                report(player, st);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof CarrierItem i) {
            if (!level.isClientSide) {
                int slot = i.kind() == CarrierItem.Kind.POD ? TubeStationBlockEntity.PODS : TubeStationBlockEntity.CARRIERS;
                ItemStack rest = st.getHandler().insertItem(slot, stack.copy(), false);
                if (!player.isCreative())
                    stack.setCount(rest.getCount());
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        // An empty main hand would end the click at the station's board; step aside so the off hand's dye gets its turn.
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && st.multiStage()
                && player.getOffhandItem().getItem() instanceof DyeItem)
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof TubeStationBlockEntity st) {
            if (!level.isClientSide) {
                if (player.isShiftKeyDown()) {
                    st.setAddress(null);
                    report(player, st);
                } else if (!(player instanceof ServerPlayer sp && st.board(sp)))
                    report(player, st);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    private static void report(Player player, TubeStationBlockEntity st) {
        var none = Component.translatable("message.feedback.junction.none");
        var rules = Component.empty();
        for (var b : st.rules())
            rules.append(Component.translatable("tube.feedback.band." + b.key())).append(" ");
        io.github.soundgoodizerfan.feedback.net.AimPayloads.report(player, st.getBlockPos(), Component.translatable("message.feedback.station",
                st.address().map(c -> Component.translatable("color.minecraft." + c.getName())).orElse(none),
                st.stock(TubeStationBlockEntity.CARRIERS), st.stock(TubeStationBlockEntity.PODS),
                st.rules().isEmpty() ? none : rules,
                st.matchAddress().map(c -> Component.translatable("color.minecraft." + c.getName())).orElse(none),
                st.rejectAddress().map(c -> Component.translatable("color.minecraft." + c.getName())).orElse(none)));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TubeStationBlockEntity st)
            st.dropAll();
        super.onRemove(state, level, pos, newState, moved);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TubeStationBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((TubeStationBlockEntity) be).tickServer();
    }
}

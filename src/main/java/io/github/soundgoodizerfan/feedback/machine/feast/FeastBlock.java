// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.feast;

import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;

import io.github.soundgoodizerfan.feedback.core.FacingShapes;
import io.github.soundgoodizerfan.feedback.item.SauceBottleItem;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchBlockEntity;
import io.github.soundgoodizerfan.feedback.process.Canning;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.prep.Plating;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A dish set down on a block ({@link FeastBlockEntity}; {@link FeastClicks} sets it there). Use a food on it to lay one, a knife to take the
 * top piece off, an empty hand to pick it up, held and swept across to roll a flatbread, and an empty sneaking hand to eat a helping. It is drawn
 * by its block entity alone. Breaking it drops the dish, or the container of one somebody has eaten from.
 */
public class FeastBlock extends BaseEntityBlock {

    public static final MapCodec<FeastBlock> CODEC = simpleCodec(FeastBlock::new);
    /** The side the dish's front is on: toward whoever set it down. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 3, 14);
    /** The containers' boxes, which mirror {@code scripts/feast_models.py}; a skewer's take in the food on it. */
    private static final VoxelShape BOWL = FacingShapes.boxes(pot(6)), PLATE = FacingShapes.boxes(new int[][] {{4, 0, 4, 12, 1, 12}, {2, 1, 2, 14, 2, 14}});
    private static final VoxelShape[] SKEWER = FacingShapes.horizontal(new int[][] {{0, 0, 6, 16, 3, 9}});
    private static final VoxelShape[] CROCK = FacingShapes.horizontal(new int[][] {pot(10)[0], pot(10)[1], pot(10)[2], pot(10)[3], pot(10)[4],
            {0, 6, 6, 2, 8, 10}, {14, 6, 6, 16, 8, 10}});

    /** The dishes eaten with their container, by quarters left (from 1) and facing; a sandwich's is about three foods high. */
    private static final VoxelShape[][] PIE = quarters(new int[][] {{2, 0, 2, 14, 4, 14}, {3, 4, 3, 13, 5, 13}}), FLATBREAD = quarters(new int[][] {{2, 0, 2, 14, 1, 14}}),
            SANDWICH = quarters(new int[][] {{3, 0, 3, 13, 6, 13}}), LOAF = lengths(new int[][] {{2, 0, 4, 14, 5, 12}, {2, 5, 5, 14, 6, 11}}),
            ROLL = lengths(new int[][] {{2, 0, 5, 14, 4, 11}, {2, 4, 5, 14, 5, 9}});

    /** Eaten a quarter at a time from the front, the west one first. */
    private static VoxelShape[][] quarters(int[][] boxes) {
        int[][] back = within(boxes, 0, 8, 16), west = within(boxes, 0, 8, 8), east = within(boxes, 8, 0, 16);
        int[][] three = Stream.of(back, east).flatMap(Stream::of).toArray(int[][]::new);
        return new VoxelShape[][] {FacingShapes.horizontal(west), FacingShapes.horizontal(back), FacingShapes.horizontal(three), FacingShapes.horizontal(boxes)};
    }

    /** Eaten a quarter of its length at a time from the east end. */
    private static VoxelShape[][] lengths(int[][] boxes) {
        VoxelShape[][] out = new VoxelShape[4][];
        for (int left = 1; left <= 4; left++)
            out[left - 1] = FacingShapes.horizontal(within(boxes, 0, 0, 2 + 3 * left));
        return out;
    }

    /** What of each box lies between {@code x0} and {@code x1}, and south of {@code z0}. */
    private static int[][] within(int[][] boxes, int x0, int z0, int x1) {
        int[][] out = new int[boxes.length][];
        for (int i = 0; i < boxes.length; i++) {
            int[] b = boxes[i];
            out[i] = new int[] {Math.max(b[0], x0), b[1], Math.max(b[2], z0), Math.min(b[3], x1), b[4], b[5]};
        }
        return out;
    }

    /** A pot {@code height} tall: a floor and four walls. */
    private static int[][] pot(int height) {
        return new int[][] {{2, 0, 2, 14, 2, 14}, {2, 2, 2, 14, height, 4}, {2, 2, 12, 14, height, 14}, {2, 2, 4, 4, height, 12}, {12, 2, 4, 14, height, 12}};
    }

    public FeastBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** The block as {@code player} sets it down, its front toward them. */
    public static BlockState facing(Player player) {
        return FBlocks.FEAST.get().defaultBlockState().setValue(FACING, player.getDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!(level.getBlockEntity(pos) instanceof FeastBlockEntity feast))
            return SHAPE;
        int facing = state.getValue(FACING).get2DDataValue(), left = feast.quarters() - 1;
        return switch (feast.vessel()) {
            case NONE -> SHAPE;
            case BOWL, SERVING -> BOWL;
            case PLATE -> PLATE;
            case SKEWER -> SKEWER[facing];
            case CROCK -> CROCK[facing];
            case PIE -> PIE[left][facing];
            case FLATBREAD -> FLATBREAD[left][facing];
            case SANDWICH -> SANDWICH[left][facing];
            case LOAF -> LOAF[left][facing];
            case ROLL -> ROLL[left][facing];
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, net.minecraft.core.Direction direction, BlockState neighbour,
                                     net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return direction == net.minecraft.core.Direction.DOWN && !state.canSurvive(level, pos)
                ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // A bottle with sauce in it pours by a held use (SauceBottleItem); an empty one draws sauce up; a jar of sauce is poured out whole.
        if (hand == InteractionHand.MAIN_HAND && stack.getItem() instanceof SauceBottleItem) {
            if (stack.has(FDataComponents.SAUCE_BOTTLE.get())) {
                // The click that drew it up is still held: the game clicks again every few ticks, so the wait lasts until it is let go.
                if (!level.isClientSide && player.getCooldowns().isOnCooldown(stack.getItem()))
                    player.getCooldowns().addCooldown(stack.getItem(), 10);
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            }
            if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof FeastBlockEntity feast)
                feast.draw(sp, hand, stack);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (hand == InteractionHand.MAIN_HAND && Canning.holdsSauce(stack)) {
            if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof FeastBlockEntity feast)
                feast.pourJar(sp, hand, stack);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        // A spoon beats by a held use (ModularSpoon); the other hand's food can still be laid while it is not mid-use.
        if (stack.is(io.github.soundgoodizerfan.feedback.registry.FTags.SPOON))
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        boolean knife = PartBenchBlockEntity.isKnife(stack);
        boolean spooned = player.getMainHandItem().is(io.github.soundgoodizerfan.feedback.registry.FTags.SPOON);
        if (hand != InteractionHand.MAIN_HAND && !(spooned && !knife) || !knife && !Plating.food(level, stack))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof FeastBlockEntity feast) {
            if (knife)
                feast.takeOff(sp);
            else
                feast.lay(sp, stack);
        }
        // A refused food is still spent on the dish: passing it on would start the player eating it.
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Called with something in the hand too, when that thing had no use here.
        if (!player.getMainHandItem().isEmpty())
            return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof FeastBlockEntity feast) {
            if (player.isSecondaryUseActive())
                feast.serve(sp);
            else
                feast.pickUp(sp);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof FeastBlockEntity feast ? feast.dish().copy() : ItemStack.EMPTY;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof FeastBlockEntity feast)
            Block.popResource(level, pos, feast.drop());
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FeastBlockEntity(pos, state);
    }
}

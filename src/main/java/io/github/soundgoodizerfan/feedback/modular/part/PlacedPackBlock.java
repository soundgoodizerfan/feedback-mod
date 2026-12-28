// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.part;

import java.util.List;

import com.mojang.serialization.MapCodec;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A {@link ModularBackpack} set down on the ground. Any player opens it by hand; a sneaking player with an empty main hand puts it on. It
 * keeps the whole stack ({@link PlacedPackBlockEntity}) and exposes no inventory to machines. A lantern in the lamp bracket lights it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public class PlacedPackBlock extends BaseEntityBlock {

    public static final MapCodec<PlacedPackBlock> CODEC = simpleCodec(PlacedPackBlock::new);
    /** The way the front pocket looks. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** Outlines by size (pouch, satchel, pack), for a pocket looking north or south, then east or west. */
    private static final VoxelShape[] WIDE = {Block.box(5, 0, 6, 11, 5, 10), Block.box(4, 0, 5.5, 12, 8, 10.5), Block.box(3, 0, 5, 13, 11, 11)};
    private static final VoxelShape[] DEEP = {Block.box(6, 0, 5, 10, 5, 11), Block.box(5.5, 0, 4, 10.5, 8, 12), Block.box(5, 0, 3, 11, 11, 13)};

    public PlacedPackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<PlacedPackBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, ModularBackpack.lamp(context.getItemInHand()));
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlacedPackBlockEntity(pos, state);
    }

    /** Drawn from its parts by {@code client/render/PlacedPackRenderer}. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int slots = level.getBlockEntity(pos) instanceof PlacedPackBlockEntity be ? ModularBackpack.slots(be.pack()) : 18;
        return (state.getValue(FACING).getAxis() == Direction.Axis.Z ? WIDE : DEEP)[slots <= 9 ? 0 : slots >= 27 ? 2 : 1];
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PlacedPackBlockEntity be))
            return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            if (player.isSecondaryUseActive())
                take(server, be);
            else
                be.open(server);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Lifts the pack off the ground onto {@code player}'s back, or into their empty main hand when the back is taken. */
    private static void take(ServerPlayer player, PlacedPackBlockEntity be) {
        if (!player.getMainHandItem().isEmpty())
            return;
        Level level = player.level();
        BlockPos pos = be.getBlockPos();
        ItemStack pack = be.pack().copy();
        if (pack.isEmpty() || !level.removeBlock(pos, false))
            return;
        if (!ModularBackpack.putOn(player, pack))
            player.setItemInHand(InteractionHand.MAIN_HAND, pack);
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1f, 1f);
    }

    /** An off-hand item would stop a sneaking player using the block at all: with the main hand empty, the pack still answers. */
    @SubscribeEvent
    public static void sneakUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getItemStack().isEmpty()
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof PlacedPackBlock)
            event.setUseBlock(TriState.TRUE);
    }

    /** The placed pack {@code player} is looking at within reach that carries the fitting {@code role}, or null. */
    static PlacedPackBlockEntity lookedAt(ServerPlayer player, String role) {
        return player.pick(player.blockInteractionRange(), 1f, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && player.level().getBlockEntity(hit.getBlockPos()) instanceof PlacedPackBlockEntity be
                && ModularBackpack.fitted(be.pack(), role) ? be : null;
    }

    /** The drop is the pack itself, contents and all, however it was broken. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PlacedPackBlockEntity be && !be.pack().isEmpty()
                ? List.of(be.pack().copy()) : List.of();
    }

    /** Creative breaking drops nothing by itself; a pack with something in it still comes out, as a shulker box does. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof PlacedPackBlockEntity be
                && ModularBackpack.holdsAnything(be.pack()))
            popResource(level, pos, be.pack().copy());
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof PlacedPackBlockEntity be && !be.pack().isEmpty()
                ? be.pack().copy() : new ItemStack(FModular.BACKPACK.get());
    }
}

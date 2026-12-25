// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.crucible;

import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import io.github.soundgoodizerfan.feedback.fitting.Fittable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Two sizes, one class. The difference is thermal mass and nothing else -- see
 * {@link CrucibleBlockEntity}, which reads its own size off the block rather than storing it.
 * <p>
 * Right click to put something in, empty-handed to take the last thing back out. What comes out
 * is at the vessel's temperature, and starts cooling the moment it does.
 */
public class CrucibleBlock extends Block implements EntityBlock, io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.Routed {

    private final ThermalMass thermalMass;
    private final int slots;
    private final int tankMb;

    public CrucibleBlock(Properties properties, ThermalMass thermalMass) {
        this(properties, thermalMass, VesselTuning.CRUCIBLE_SLOTS, VesselTuning.VESSEL_TANK_CAPACITY_MB);
    }

    /** A bigger hearth of the same vessel: more slots, a deeper tank. */
    public CrucibleBlock(Properties properties, ThermalMass thermalMass, int slots, int tankMb) {
        super(properties);
        this.thermalMass = thermalMass;
        this.slots = slots;
        this.tankMb = tankMb;
        registerDefaultState(stateDefinition.any().setValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW, 0));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, net.minecraft.world.level.block.state.BlockState> builder) {
        builder.add(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW);
    }

    /**
     * The largest pot a design can draw ({@code client/render/CrucibleShape}: one straight-walled box), as {x1, y1, z1, x2, y2, z2} in sixteenths.
     * One outline for every size, so the pot you aim at never differs from the one beside it. Mirrors {@code scripts/crucible_model.py}.
     */
    private static final int[][] BOXES = {{1, 0, 1, 15, 12, 15}};
    private static final net.minecraft.world.phys.shapes.VoxelShape POT = io.github.soundgoodizerfan.feedback.core.FacingShapes.boxes(BOXES);

    /** The arc hearth keeps its own full-block model and outline. */
    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                                                 net.minecraft.world.phys.shapes.CollisionContext context) {
        return state.is(io.github.soundgoodizerfan.feedback.registry.FBlocks.ARC_HEARTH.get()) ? net.minecraft.world.phys.shapes.Shapes.block() : POT;
    }

    public int slots() {
        return slots;
    }

    public int tankMb() {
        return tankMb;
    }

    /** The one thing that differs between sizes -- a property of the block, not its id. */
    public ThermalMass getThermalMass() {
        return thermalMass;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || player.isShiftKeyDown())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // A bucket or other fluid container is poured in (water for the clay dip, say), never loaded as an item charge.
        var probe = stack.copyWithCount(1).getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
        if (probe != null) {
            if (level.isClientSide)
                return ItemInteractionResult.SUCCESS;
            var held = stack.copyWithCount(1);
            var handler = held.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
            var offered = handler.drain(Integer.MAX_VALUE, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE);
            int room = Math.min(offered.getAmount(), crucible.freeSpace());
            if (offered.isEmpty() || room <= 0)
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            var moved = handler.drain(offered.copyWithAmount(room), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            crucible.addMolten(moved);
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
            if (!player.hasInfiniteMaterials())
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(stack, player, handler.getContainer()));
            return ItemInteractionResult.CONSUME;
        }
        // Server only: the client inserting too left ghost contents until the next sync.
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        if (!crucible.insert(stack))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible))
            return InteractionResult.PASS;
        // A sneak-click with an empty hand opens or shuts the lid; a shut lid keeps the pot closed to the hand.
        if (crucible.lid() != null && (player.isShiftKeyDown() || crucible.isClosed())) {
            if (player.isShiftKeyDown())
                crucible.toggleLid();
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide)
            player.openMenu(crucible, buf -> {
                buf.writeVarInt(crucible.getContents().size());
                buf.writeVarInt(crucible.getTank().getCapacity());
            });
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
            // removeItem stamps each piece at the vessel's temperature on the way out.
            for (int slot = 0; slot < crucible.getContents().size(); slot++) {
                ItemStack held = crucible.removeItem(slot);
                if (!held.isEmpty())
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), held);
            }
            Fittable.dropAll(crucible, level, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrucibleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((CrucibleBlockEntity) be).tickServer();
    }
}

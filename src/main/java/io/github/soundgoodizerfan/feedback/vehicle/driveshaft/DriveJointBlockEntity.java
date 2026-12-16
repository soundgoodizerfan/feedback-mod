// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.driveshaft;

import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

import javax.annotation.Nullable;

/**
 * A Drive Joint: one end of a drive shaft. A metal rod used on one joint and then another is fitted between them and
 * carries rotation across 1:1, whatever bodies the two sit on. It telescopes, so it never pulls on either body; past
 * {@link DriveShafts#LIMIT} blocks it comes off, and the two joints need only a straight line between them. The pairing is the
 * spring's ({@link SpringEnd}, which makes no hold for an item that is not a coil spring); the joint that was clicked first owns
 * the rod and publishes the link ({@link DriveShafts}). The same joint hosted in a finespace voxel is this same entity at a voxel's scale.
 */
public class DriveJointBlockEntity extends RotationNode implements SpringEnd.Host {

    private final SpringEnd end = new SpringEnd(this);
    private final DriveShafts.Published published = new DriveShafts.Published();

    public DriveJointBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.DRIVE_JOINT.get(), pos, state);
    }

    public SpringEnd end() {
        return end;
    }

    public boolean free() {
        return end.free();
    }

    /** The material of {@code stack} if it is a metal rod; else null. */
    @Nullable
    public static ResourceLocation rodMetal(ItemStack stack) {
        return Material.find(MaterialTable.get().materials(), stack.getItem()).filter(m -> m.form().equals("rod")).map(Material.Located::id).orElse(null);
    }

    @Override
    public Level level() {
        return level;
    }

    @Override
    public BlockPos pos() {
        return worldPosition;
    }

    @Override
    public boolean removed() {
        return isRemoved();
    }

    /** Where this joint is: its block, or its voxel of the cell that hosts it. */
    public io.github.soundgoodizerfan.feedback.core.port.PortAddress address() {
        return rotationPort().address();
    }

    /** Whether this joint is a voxel of a finespace cell (the cell draws its rod, not this joint's renderer). */
    public boolean isFine() {
        return inVoxel();
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Drag getDragSuPerRpm() {
        return fitDrag(io.github.soundgoodizerfan.feedback.machine.MachineTuning.SHAFT_DRAG_SU_PER_RPM);
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Inertia getInertia() {
        return fitInertia(io.github.soundgoodizerfan.feedback.core.rotation.RotationTuning.SHAFT_INERTIA);
    }

    public Direction facing() {
        return getBlockState().getValue(DriveJointBlock.FACING);
    }

    /** Where the rod ends, in this block's own space: on the yoke, near the back face (the model is 4 pixels). */
    @Override
    public Vector3d anchor() {
        Direction f = facing();
        // A voxel's yoke sits a quarter as far back from the voxel's centre.
        double back = inVoxel() ? 0.07 : 0.28;
        double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 0.5, z = worldPosition.getZ() + 0.5;
        if (inVoxel()) {
            int v = address().voxel();
            x = worldPosition.getX() + ((v & 3) + 0.5) / 4;
            y = worldPosition.getY() + ((v >> 2 & 3) + 0.5) / 4;
            z = worldPosition.getZ() + ((v >> 4) + 0.5) / 4;
        }
        return new Vector3d(x - back * f.getStepX(), y - back * f.getStepY(), z - back * f.getStepZ());
    }

    /** Registers this end on the client, as the server does, so the renderer finds the far joint. */
    @Override
    public void tickClient() {
        super.tickClient();
        end.tick();
    }

    public void tickServer() {
        end.tick();
        if (level instanceof ServerLevel server)
            DriveShafts.tick(server, end, address(), published);
    }

    /** The world no longer has this joint where its link says: the link goes, rebuilding only when the block was broken or carried off, not on an unload. */
    private void withdraw() {
        if (level != null && !level.isClientSide)
            DriveShafts.withdraw(level, address(), published, inVoxel()
                    ? !(level.getBlockEntity(worldPosition) instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell && cell.hosted(address().voxel()) == this)
                    : !level.getBlockState(worldPosition).is(getBlockState().getBlock()));
    }

    @Override
    public void onChunkUnloaded() {
        withdraw();
        end.unload();
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        withdraw();
        end.unload();
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        end.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        end.load(tag, registries);
    }
}

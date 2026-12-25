// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.solar;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.control.Switchable;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * A polished plate on a swivel that throws the sun at whatever its stored direction meets. The plate's reflectivity is the share passed on;
 * {@link SunField} adds up what every mirror throws on a block, and {@code HeatSource.at} reads it. Once a second it looks at the sky and
 * along its line, so cloud, night or a block in the way acts within that. Switched off (redstone or a controller) it turns its face away.
 * <p>
 * shortcut: an unloaded mirror throws nothing and is owed nothing, add a catch-up if a solar line across chunk borders ever matters.
 */
public class SolarMirrorBlockEntity extends BlockEntity implements Switchable, DataNode {

    /** How far the light carries, blocks. */
    public static final double RANGE = 32.0;
    private static final int LOOK_TICKS = 20;
    /** Where the plate's centre stands over the block's floor. */
    public static final double PLATE_Y = 0.9;

    private ItemStack plate = ItemStack.EMPTY;
    /** Unit direction the light is sent, null until aimed. */
    @Nullable
    private Vec3 aim;
    private boolean engaged = true;

    /** The block this lights now, and how strongly, as last written to {@link SunField}. */
    @Nullable
    private BlockPos target;
    private float share;

    public SolarMirrorBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SOLAR_MIRROR.get(), pos, state);
    }

    /** The share of the light {@code stack} would pass on as a mirror's face: a metal plate or a mirror pane; 0 when it is neither. */
    public static float reflects(ItemStack stack, Level level) {
        var found = Material.find(ClientMaterials.on(level), stack);
        if (found.isEmpty())
            return 0f;
        Material material = found.get().material();
        boolean face = found.get().form().equals("mirror")
                || found.get().form().equals("plate") && material.kind().orElse(null) == Material.Kind.METAL;
        return face ? material.separation().reflectivity().orElse(MachineTuning.LASER_DEFAULT_REFLECTIVITY) : 0f;
    }

    public ItemStack plate() {
        return plate;
    }

    @Nullable
    public Vec3 aim() {
        return aim;
    }

    /** Seats one of {@code stack} as the face; the one it replaces comes back. */
    ItemStack seat(ItemStack stack) {
        ItemStack old = plate;
        plate = stack.split(1);
        changed();
        return old;
    }

    /** Sends the light from the plate toward {@code eye} and on past it. */
    void aimAt(Vec3 eye) {
        aim = eye.subtract(centre()).normalize();
        changed();
    }

    private Vec3 centre() {
        return new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + PLATE_Y, worldPosition.getZ() + 0.5);
    }

    /** The first block along the line that light does not pass, null for none in range. */
    @Nullable
    BlockPos lookAlong() {
        if (aim == null || level == null)
            return null;
        Vec3 from = centre(), to = from.add(aim.scale(RANGE));
        if (!level.hasChunksAt(BlockPos.containing(from), BlockPos.containing(to)))
            return null;
        // From just clear of its own block, so its own mount never stands in the light.
        BlockHitResult hit = level.clip(new ClipContext(from.add(aim.scale(0.9)), to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(worldPosition) ? null : hit.getBlockPos().immutable();
    }

    void tickServer() {
        if (Math.floorMod(level.getGameTime() + worldPosition.asLong(), LOOK_TICKS) == 0)
            look();
    }

    private void look() {
        float sun = !engaged || plate.isEmpty() || aim == null ? 0f : SunField.sunAt(level, worldPosition.above());
        light(sun > 0f ? lookAlong() : null, sun <= 0f ? 0f : sun * reflects(plate, level));
    }

    /** Moves this mirror's light to {@code at} (null: nowhere) at {@code strength}. */
    private void light(@Nullable BlockPos at, float strength) {
        if (target != null && !target.equals(at))
            SunField.set(level, target, worldPosition, 0f);
        if (at != null && (strength != share || !at.equals(target)))
            SunField.set(level, at, worldPosition, strength);
        target = at;
        share = at == null ? 0f : strength;
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide)
            light(null, 0f);
        super.setRemoved();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            look();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // --- Switchable, DataNode ------------------------------------------------------------------

    @Override
    public boolean isEngaged() {
        return engaged;
    }

    @Override
    public void setEngaged(boolean on) {
        if (level == null || level.isClientSide || engaged == on)
            return;
        engaged = on;
        changed();
        level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.3f, on ? 1.4f : 1.1f);
    }

    @Override
    public BlockPos getNodePos() {
        return getBlockPos();
    }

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

    // --- persistence and sync ------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Plate", plate.saveOptional(registries));
        tag.putBoolean("Off", !engaged);
        if (aim != null) {
            tag.putDouble("AimX", aim.x);
            tag.putDouble("AimY", aim.y);
            tag.putDouble("AimZ", aim.z);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        plate = ItemStack.parseOptional(registries, tag.getCompound("Plate"));
        engaged = !tag.getBoolean("Off");
        aim = tag.contains("AimX") ? new Vec3(tag.getDouble("AimX"), tag.getDouble("AimY"), tag.getDouble("AimZ")) : null;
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

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.github.soundgoodizerfan.feedback.control.Switchable;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.BuiltCircuit;
import io.github.soundgoodizerfan.feedback.process.Circuit;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FVehicles;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunMechanism;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import org.joml.Vector3d;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * The gun a {@link GunMountBlock} holds, and the pull of its trigger. While engaged it tries a shot every tick and the gun's own mechanism gates the
 * cycle, so the rate is the gun's. The shooter is a {@link net.neoforged.neoforge.common.util.FakePlayer} on the placer's profile, so protection and
 * PvP rules judge the placer. A shot's recoil impulse goes into the Sable body the block is part of, at the muzzle. With a built-in circuit the mount
 * turns up to {@link VehicleTuning#GUN_MOUNT_AIM_CONE_DEG} off its facing to the nearest hostile in sight, wide of it by the circuit's noise.
 */
public class GunMountBlockEntity extends BlockEntity implements Switchable, DataNode {

    private static final Logger LOG = LogUtils.getLogger();

    private ItemStack gun = ItemStack.EMPTY;
    private boolean engaged;
    private ItemStack circuit = ItemStack.EMPTY;
    private UUID ownerId;
    private String ownerName = "";

    public GunMountBlockEntity(BlockPos pos, BlockState state) {
        super(FVehicles.GUN_MOUNT_ENTITY.get(), pos, state);
    }

    public ItemStack gun() {
        return gun;
    }

    public void setGun(ItemStack stack) {
        gun = stack;
        setChanged();
    }

    public ItemStack takeGun() {
        ItemStack out = gun;
        gun = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    public void setOwner(GameProfile profile) {
        ownerId = profile.getId();
        ownerName = profile.getName();
        setChanged();
    }

    @Override
    public boolean isEngaged() {
        return engaged;
    }

    @Override
    public void setEngaged(boolean on) {
        if (level != null && !level.isClientSide) {
            engaged = on;
            setChanged();
        }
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

    // --- the circuit built in by the recipe -------------------------------------------------------

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        ItemStack built = BuiltCircuit.stackOf(input.get(FDataComponents.CIRCUIT_STACK.get()));
        circuit = built == null ? ItemStack.EMPTY : built.copy();
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!circuit.isEmpty())
            components.set(FDataComponents.CIRCUIT_STACK.get(), new BuiltCircuit(circuit.copy()));
    }

    // --- firing -----------------------------------------------------------------------------------

    public void tickServer() {
        if (!(level instanceof ServerLevel server) || !engaged || gun.isEmpty())
            return;
        GunMechanism mech = gun.getItem() instanceof GunItem g ? g.mechanism() : null;
        if (mech == null)
            return;
        BlockState state = getBlockState();
        Direction facing = state.getValue(GunMountBlock.FACING);
        // supply: a firearm whose own feed is empty is loaded with loose rounds from the container behind the block
        GunSpec spec = GunSpec.of(gun).orElse(null);
        if (spec != null && GunAmmo.count(gun) == 0 && server.getBlockEntity(worldPosition.relative(facing.getOpposite())) instanceof Container behind)
            GunAmmo.loadLoose(behind, gun, spec);

        // world frame: where the muzzle is and the way it points (turned with the body the block is part of)
        Vec3 centre = Vec3.atCenterOf(worldPosition);
        Vector3d dir = new Vector3d(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        ServerSubLevel body = SableCompanion.INSTANCE.getContaining(this) instanceof ServerSubLevel b ? b : null;
        if (body != null) {
            centre = body.logicalPose().transformPosition(centre);
            body.logicalPose().transformNormal(dir);
        }
        Vec3 aim = new Vec3(dir.x, dir.y, dir.z).normalize();
        Vec3 origin = centre.add(aim.scale(VehicleTuning.GUN_MOUNT_MUZZLE_OFFSET));

        var fake = FakePlayerFactory.get(server, new GameProfile(ownerId == null ? UUID.nameUUIDFromBytes("feedback_gun_mount".getBytes()) : ownerId,
                ownerName.isEmpty() ? "[Gun mount]" : ownerName));
        Circuit built = Circuit.of(circuit);
        if (built.live()) {
            LivingEntity target = null;
            double best = VehicleTuning.GUN_MOUNT_AIM_RANGE * VehicleTuning.GUN_MOUNT_AIM_RANGE;
            double cone = Math.cos(Math.toRadians(VehicleTuning.GUN_MOUNT_AIM_CONE_DEG));
            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(origin, origin).inflate(VehicleTuning.GUN_MOUNT_AIM_RANGE),
                    e -> e instanceof Enemy && e.isAlive())) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(origin);
                double d = to.lengthSqr();
                if (d < best && to.normalize().dot(aim) >= cone && lineClear(server, origin, e)) {
                    best = d;
                    target = e;
                }
            }
            if (target != null) {
                Vec3 to = target.getBoundingBox().getCenter().subtract(origin).normalize();
                float err = (float) (VehicleTuning.GUN_MOUNT_AIM_NOISE_DEG * Mth.clamp(built.noise(), 0f, 1f));
                aim = to;
                float yaw = yawOf(aim) + (server.random.nextFloat() - 0.5f) * 2f * err;
                float pitch = pitchOf(aim) + (server.random.nextFloat() - 0.5f) * 2f * err;
                shoot(server, mech, fake, origin, yaw, pitch, aim, body);
                return;
            }
        }
        shoot(server, mech, fake, origin, yawOf(aim), pitchOf(aim), aim, body);
    }

    private void shoot(ServerLevel server, GunMechanism mech, net.neoforged.neoforge.common.util.FakePlayer fake, Vec3 origin, float yaw, float pitch, Vec3 aim,
                       ServerSubLevel body) {
        // a prototype is worked by hand only, and a mount is not a hand
        if (io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.is(gun))
            return;
        fake.moveTo(origin.x, origin.y - fake.getEyeHeight(), origin.z, yaw, pitch);
        boolean fired;
        GunShots.muzzle(origin);
        try {
            fired = mech.trigger(server, fake, gun, yaw, pitch, System.currentTimeMillis(), true, InteractionHand.MAIN_HAND);
        } finally {
            GunShots.muzzle(null);
        }
        if (!fired)
            return;
        setChanged();
        GunFigures f = GunFigures.of(ModularStacks.figures(gun));
        float impulse = f == null ? 0f : f.impulse();
        LOG.debug("gun mount at {} fired: yaw {} pitch {} impulse {} on body {}", worldPosition, yaw, pitch, impulse, body != null);
        if (body != null && impulse > 0f)
            BodyPush.impulseAt(body, new Vector3d(origin.x, origin.y, origin.z), new Vector3d(-aim.x, -aim.y, -aim.z).mul(impulse));
    }

    private static boolean lineClear(ServerLevel level, Vec3 from, LivingEntity target) {
        var hit = level.clip(new net.minecraft.world.level.ClipContext(from, target.getEyePosition(),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, target));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    private static float yawOf(Vec3 d) {
        return (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
    }

    private static float pitchOf(Vec3 d) {
        return (float) -(Mth.atan2(d.y, Math.hypot(d.x, d.z)) * Mth.RAD_TO_DEG);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Engaged", engaged);
        tag.put("Gun", gun.saveOptional(registries));
        tag.put("Circuit", circuit.saveOptional(registries));
        if (ownerId != null)
            tag.putUUID("OwnerId", ownerId);
        tag.putString("OwnerName", ownerName);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        engaged = tag.getBoolean("Engaged");
        gun = ItemStack.parseOptional(registries, tag.getCompound("Gun"));
        circuit = ItemStack.parseOptional(registries, tag.getCompound("Circuit"));
        ownerId = tag.hasUUID("OwnerId") ? tag.getUUID("OwnerId") : null;
        ownerName = tag.getString("OwnerName");
    }
}

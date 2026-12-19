// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.machine.bearing.Joint;
import io.github.soundgoodizerfan.feedback.registry.FVehicles;
import io.github.soundgoodizerfan.feedback.vehicle.Superobject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A coarsespace tire hub on a shaft: a node on the rotation network that is itself the wheel. With a tire fitted and the hub in a body,
 * the tire rolls on the road ({@link MicroWheels}) at the shaft's speed and pushes that body; the road's torque on the tire is felt by the
 * run. No bearing is needed; on a body a bearing turns it works too, and the bearing's own wheel scan leaves coarse hubs to it (so no brake or
 * tread wear on those yet).
 * shortcut: a coarse hub only (a finespace voxel hub still needs its bearing); the motor's reaction on the frame is not applied.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public class TireHubBlockEntity extends RotationNode implements io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.RodEnd {

    /** A drive shaft's rod goes straight onto the hub, as onto a Drive Joint. */
    private final io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.Ends ends =
            new io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.Ends(this);

    @Override
    public io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.Ends ends() {
        return ends;
    }

    @Override
    public net.minecraft.world.level.Level level() {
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

    @Override
    public Vector3d anchor() {
        return new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);
    }

    private void removeEnds() {
        ends.remove(level, worldPosition, level != null && !level.isClientSide && !level.getBlockState(worldPosition).is(getBlockState().getBlock()));
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ends.save(tag, registries);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ends.load(tag, registries);
    }

    /** A wheel's weight against the shaft's speed: heavier than a shaft. Placeholder. */
    private static final Inertia WHEEL_INERTIA = new Inertia(8f);
    /** How far before the tread touches the road the spring takes hold, blocks: one pixel, to make up the spring's sag. Half a block left tires hovering (playtest 2026-12-11). */
    private static final double SLACK = 0.0625;
    private static final Set<TireHubBlockEntity> LIVE = ConcurrentHashMap.newKeySet();

    private int ticks;
    private volatile MicroWheels.Shape shape;
    private volatile Set<SubLevel> vehicle = Set.of();
    private volatile double carried = 1;
    private final double[] contact = new double[7];
    /** Client only: the turn a free-rolling tire took from the road (degrees, and degrees per tick), drawn on top of the shaft's own. */
    private float rollAngle, rollRate;
    private Vector3d lastCentre;

    public TireHubBlockEntity(BlockPos pos, BlockState state) {
        super(FVehicles.TIRE_HUB_ENTITY.get(), pos, state);
    }

    @Override
    public Inertia getInertia() {
        return WHEEL_INERTIA;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel)
            LIVE.add(this);
    }

    @Override
    public void setRemoved() {
        LIVE.remove(this);
        removeEnds();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        LIVE.remove(this);
        removeEnds();
        super.onChunkUnloaded();
    }

    /**
     * An unpowered tire rolls with the road while its shaft reads 0 RPM, as Simulated's wheel mount does: the turn is worked out
     * from how far the hub moved along the ground this tick, and is only drawn. A shaft that turns draws its own speed instead.
     */
    @Override
    public void tickClient() {
        super.tickClient();
        ends.tickClient();
        rollAngle = (rollAngle + rollRate) % 360f;
        MicroWheels.Shape wheel = MicroWheels.shapeOf(getBlockState(), false);
        var body = level == null ? null : dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.getContaining(level, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition));
        if (wheel == null || body == null || Math.abs(getRpm().value()) >= 0.01f) {
            rollRate = 0;
            lastCentre = null;
            return;
        }
        Vector3d centre = body.logicalPose().transformPosition(new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5));
        Vector3d axis = body.logicalPose().transformNormal(switch (getBlockState().getValue(TireHubBlock.AXIS)) {
            case X -> new Vector3d(1, 0, 0);
            case Y -> new Vector3d(0, 1, 0);
            default -> new Vector3d(0, 0, 1);
        });
        // On the ground (a block within the spring's reach below, its own body ignored) the tire rolls with the road; in the air it coasts down.
        double reach = wheel.radius() + SLACK + 0.25;
        var from = new net.minecraft.world.phys.Vec3(centre.x, centre.y, centre.z);
        var ray = new net.minecraft.world.level.ClipContext(from, from.add(0, -reach, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty());
        ((dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension) ray).sable$setSubLevelIgnoring(s -> s == body);
        boolean grounded = level.clip(ray).getType() != net.minecraft.world.phys.HitResult.Type.MISS;
        Vector3d along = axis.cross(new Vector3d(0, -1, 0), new Vector3d());
        if (grounded && lastCentre != null && along.lengthSquared() > 0.01)
            rollRate = (float) Math.toDegrees(-centre.sub(lastCentre, new Vector3d()).dot(along.normalize()) / wheel.radius());
        else if (!grounded)
            rollRate *= 0.97f;
        lastCentre = centre;
    }

    @Override
    public float getVisualAngle(float partialTick) {
        return super.getVisualAngle(partialTick) + rollAngle + rollRate * partialTick;
    }

    /** Once a game tick: the road's push reaches the run, and the vehicle's bodies and this wheel's share of its weight are looked up now and then. */
    public void tickServer() {
        if (!(level instanceof ServerLevel server))
            return;
        ends.tickServer(server, worldPosition);
        shape = MicroWheels.shapeOf(getBlockState(), false);
        ServerSubLevel body = Joint.parentOf(server, worldPosition);
        if (body != null && shape != null && ticks++ % 20 == 0) {
            vehicle = new HashSet<SubLevel>(Superobject.of(server, body));
            // The whole vehicle rides on its wheels, whichever body (a bearing's, say) each hub is in.
            int wheels = 0;
            double mass = 0;
            for (TireHubBlockEntity h : LIVE)
                if (h.level == server && h.shape != null && vehicle.contains(Joint.parentOf(server, h.worldPosition)))
                    wheels++;
            for (SubLevel s : vehicle)
                mass += ((ServerSubLevel) s).getMassTracker().getMass();
            carried = mass / Math.max(1, wheels);
        }
        if (body != null && shape != null && ticks % 10 == 1)
            org.slf4j.LoggerFactory.getLogger("feedback.tirehub").info("[feedback] hub at {} axis={} rayDist={} radius={} rpm={} load={} share={} cap={} rollForce={} carried={} bodySpeed={} bodySpin={} wheels={} centreY={} groundBelow={}",
                    worldPosition, getBlockState().getValue(TireHubBlock.AXIS), contact[6], shape.radius(), getRpm().value(), contact[0], contact[2], contact[3], contact[4], carried,
                    dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle.of(body).getLinearVelocity(new Vector3d()).length(),
                    dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle.of(body).getAngularVelocity(new Vector3d()).length(), vehicle.size(), centreY(server, body), groundBelow(server, body));
    }

    /** Diagnostic: the hub's height in the world, and the distance down to the first block of anything outside the vehicle (-1: none within 30). */
    private double centreY(ServerLevel server, ServerSubLevel body) {
        return body.logicalPose().transformPosition(new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5)).y;
    }

    private double groundBelow(ServerLevel server, ServerSubLevel body) {
        Vector3d c = body.logicalPose().transformPosition(new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5));
        var ray = new net.minecraft.world.level.ClipContext(new net.minecraft.world.phys.Vec3(c.x, c.y, c.z), new net.minecraft.world.phys.Vec3(c.x, c.y - 30, c.z),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty());
        ((dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension) ray).sable$setSubLevelIgnoring(vehicle::contains);
        var hit = server.clip(ray);
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? -1 : c.y - hit.getLocation().y;
    }

    @SubscribeEvent
    public static void onPhysicsTick(ForgeSablePrePhysicsTickEvent event) {
        ServerLevel level = event.getPhysicsSystem().getLevel();
        for (TireHubBlockEntity hub : LIVE)
            if (hub.level == level)
                hub.drive(level, event.getTimeStep());
    }

    private void drive(ServerLevel server, double dt) {
        MicroWheels.Shape wheel = shape;
        ServerSubLevel body = Joint.parentOf(server, worldPosition);
        if (wheel == null || body == null || body.isRemoved() || getNetwork() == null)
            return;
        BlockState state = getBlockState();
        Vector3d positive = switch (state.getValue(TireHubBlock.AXIS)) {
            case X -> new Vector3d(1, 0, 0);
            case Y -> new Vector3d(0, 1, 0);
            default -> new Vector3d(0, 0, 1);
        };
        Vector3d axis = body.logicalPose().transformNormal(positive);
        Vector3d centre = body.logicalPose().transformPosition(new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5));
        double spin = getRpm().value() * 2 * Math.PI / 60;
        // shortcut: the road's torque is not fed back to the shaft, as in Simulated's wheel mount. The network takes an assisting push
        // unbounded (RotationNetwork#driveExternally), which ran a hub's shaft to a million RPM. Bring it back as a bounded load if the motor must feel the road.
        MicroWheels.step(server, body, vehicle, centre, axis, wheel, carried, 0, 1, spin, SLACK, contact, dt);
    }
}

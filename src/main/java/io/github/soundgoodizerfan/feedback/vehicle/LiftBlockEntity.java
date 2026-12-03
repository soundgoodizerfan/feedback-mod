// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlockEntity;
import io.github.soundgoodizerfan.feedback.registry.FVehicles;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import io.github.soundgoodizerfan.feedback.core.unit.Mu;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a {@link LiftBlock} is holding, and how high. The hold is Sable's {@code Fixed} joint
 * between the body and the world itself -- the same thing Sable does for Create's Sticker -- so
 * the body is a live physics object the whole time, only pinned. Raising the lift moves the
 * joint's world end; the body follows it. The joint keeps the body upright, so a vehicle put back
 * on a lift is set straight.
 */
public class LiftBlockEntity extends BlockEntity {

    /** Highest the lift goes, in blocks above its rest. Placeholder. */
    public static final int MAX_HEIGHT = 10;
    /** Biggest vehicle one lift will take. */
    public static final int MAX_BLOCKS = 4096;

    private int height;
    /** Closed joint loops in the last lift: reported, never refused. Not saved. */
    private int jointLoops;
    /** The body held, by Sable's id for it; null when the lift is bare. */
    @Nullable
    private UUID body;
    /** The point of the body that sat on the lift's top face, in the body's own plot. */
    private final Vector3d anchor = new Vector3d();
    /** Live joint; rebuilt by the tick after any change or reload, so never saved. */
    @Nullable
    private PhysicsConstraintHandle hold;

    /** Loaded lifts by the body they hold, so taking a body away can free its lift. Server thread only. */
    private static final Map<UUID, LiftBlockEntity> HOLDING = new HashMap<>();

    public LiftBlockEntity(BlockPos pos, BlockState state) {
        super(FVehicles.LIFT_ENTITY.get(), pos, state);
    }

    public int jointLoops() {
        return jointLoops;
    }

    public boolean holding() {
        return body != null;
    }

    public int height() {
        return height;
    }

    /** The held body, for tests. */
    @Nullable
    public UUID body() {
        return body;
    }

    /**
     * Turns everything resting on the lift into one body and holds it. Returns the message key:
     * {@code lifted}, {@code empty}, or {@code too_big} -- which is also what touching the ground
     * looks like, since the floodfill then runs into the world.
     */
    public String lift(ServerLevel level) {
        if (onVehicle())
            return "on_vehicle";
        BlockPos start = worldPosition.above();
        if (level.getBlockState(start).isAir())
            return "empty";
        // Everything that touches the lift, block to block: micro cells, bearings, adapters, thrusters, seats.
        var gathered = SubLevelAssemblyHelper.gatherConnectedBlocks(start, level, MAX_BLOCKS,
                (a, aState, to, toState, direction) -> !to.equals(worldPosition));
        if (gathered.assemblyState() == SubLevelAssemblyHelper.GatherResult.State.NO_BLOCKS)
            return "empty";
        if (gathered.assemblyState() != SubLevelAssemblyHelper.GatherResult.State.SUCCESS || gathered.blocks() == null)
            return "too_big";
        List<BlockPos> blocks = io.github.soundgoodizerfan.feedback.vehicle.micro.Welds.expand(level, gathered.blocks(),
                java.util.Set.of(worldPosition), MAX_BLOCKS);
        if (blocks == null)
            return "too_big";
        io.github.soundgoodizerfan.feedback.machine.bearing.BlockMoves.enter();
        ServerSubLevel made;
        try {
            made = SubLevelAssemblyHelper.assembleBlocks(level, start, blocks, BoundingBox3i.from(blocks));
        } finally {
            io.github.soundgoodizerfan.feedback.machine.bearing.BlockMoves.leave();
        }
        // Cells and bearings moved into the body's plot by one shift; each joint they hold keeps its child
        // (a joint rides in its block's data) and is made anew against the body, so its way back follows.
        BlockPos delta = made.getPlot().getCenterBlock().subtract(start);
        Map<BlockPos, BlockPos> moves = new HashMap<>();
        for (BlockPos p : blocks)
            moves.put(p.immutable(), p.offset(delta));
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel)
            io.github.soundgoodizerfan.feedback.control.data.DataLinkStore.moved(serverLevel, moves);
        for (BlockPos p : blocks) {
            var moved = level.getBlockEntity(p.offset(delta));
            if (moved instanceof MicroCellBlockEntity cell) {
                cell.moved(delta);
                cell.retarget(moves);
            } else if (moved instanceof RotaryBearingBlockEntity bearing)
                bearing.moved(delta);
            else if (moved instanceof io.github.soundgoodizerfan.feedback.machine.bearing.JointBlockEntity joint)
                joint.moved(delta);
            else if (moved instanceof io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlockEntity pulley)
                pulley.retarget(moves);
        }
        jointLoops = Superobject.loops(level, Superobject.of(level, made));
        body = made.getUniqueId();
        HOLDING.put(body, this);
        made.logicalPose().transformPositionInverse(top(), anchor);
        setChanged();
        // Bearings assembled before (by hand, or before the vehicle was lowered) are assembled again, in the same order.
        AssemblyOrder.reassemble(level, made);
        return "lifted";
    }

    /**
     * The balance gauge: total mass and centre of mass of everything the lift holds (the held body
     * and every body joined to it), the centre as an offset in the world from the middle of the
     * lift's top face. Null if the lift is bare. A prediction of how it will sit and steer, read
     * from the bodies as they are now, with the thrusters' push against the mass when there is any.
     * shortcut: no wing lift yet, since no wing exists; add it with wings.
     */
    @Nullable
    public Component balance(ServerLevel level) {
        ServerSubLevel held = held(level);
        if (held == null)
            return null;
        double kpg = 0, thrust = 0;
        Vector3d sum = new Vector3d();
        for (ServerSubLevel s : Superobject.of(level, held)) {
            var box = s.getPlot().getBoundingBox();
            for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                if (level.getBlockEntity(p) instanceof ThrusterBlockEntity thruster) {
                    net.minecraft.core.Direction facing = thruster.getBlockState().getValue(ThrusterBlock.FACING);
                    // Only the push along the world's up lifts; the rest is sideways.
                    thrust += thruster.potentialThrust() * s.logicalPose().transformNormal(
                            new Vector3d(facing.getStepX(), facing.getStepY(), facing.getStepZ())).y;
                }
            var mass = s.getMassTracker();
            if (mass.getCenterOfMass() == null)
                continue;
            kpg += mass.getMass();
            sum.fma(mass.getMass(), s.logicalPose().transformPosition(new Vector3d(mass.getCenterOfMass())));
        }
        if (kpg <= 0)
            return null;
        sum.div(kpg).sub(top());
        Component balance = Component.translatable("message.feedback.lift.balance",
                Units.figure(new Mu((float) (kpg * Units.MU_PER_KPG))),
                String.format("%.2f, %.2f, %.2f", sum.x, sum.y, sum.z));
        if (thrust == 0)
            return balance;
        return balance.copy().append(" ").append(Component.translatable("message.feedback.lift.thrust",
                String.format("%.2f", thrust / (kpg * io.github.soundgoodizerfan.feedback.vehicle.Gravity.of(level)))));
    }

    /** Raises or lowers the lift by {@code steps}. Returns {@code height}, or {@code limit} at either end. */
    public String step(ServerLevel level, int steps) {
        int next = Math.clamp(height + steps, 0, MAX_HEIGHT);
        if (next == height)
            return "limit";
        height = next;
        letGo(level);
        setChanged();
        sync();
        return "height";
    }

    /**
     * Puts a held vehicle back into the world as blocks (spec section 4, <em>cells, again</em>):
     * every block of the body moves to where it stands now, rounded to the grid, and each frame's
     * cells and group bodies are taken away -- the frame is a frame again, to edit and lift anew.
     * The lift holds its vehicle upright, so the turn is none. Returns {@code lowered}, or
     * {@code blocked} (moving nothing) if a block would land on one already there.
     */
    public String lower(ServerLevel level) {
        ServerSubLevel held = held(level);
        if (held == null)
            return "limit";
        // The whole vehicle comes down, not only the body the lift holds: every frame joined to it
        // and every swinging part (Superobject). Each body lands where it stands, on its own grid.
        // Bodies hung on joints go back first, outermost first, each at the nearest quarter turn.
        // Bearings are directional (the back holds the front), so the main body is the one no joint holds. Everything
        // goes back into that one, never from the body the lift happens to hold (a wheel, an arm).
        List<ServerSubLevel> tops = Superobject.roots(level, Superobject.of(level, held));
        ServerSubLevel main = tops.contains(held) || tops.isEmpty() ? held : tops.get(0);
        String unwound = Superobject.unwind(level, main);
        if (unwound != null)
            return "blocked";
        List<ServerSubLevel> roots = Superobject.roots(level, Superobject.of(level, main));
        List<Lowering> plans = new ArrayList<>();
        for (ServerSubLevel s : roots) {
            Lowering plan = plan(level, s);
            if (plan == null)
                continue;
            for (BlockPos p : plan.blocks)
                if (!level.getBlockState(plan.transform.apply(p)).canBeReplaced())
                    return "blocked";
            plans.add(plan);
        }
        if (plans.isEmpty())
            return "limit";
        letGo(level);
        Map<BlockPos, BlockPos> back = new HashMap<>();
        for (Lowering plan : plans)
            for (BlockPos p : plan.blocks)
                back.put(p.immutable(), plan.transform.apply(p));
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel)
            io.github.soundgoodizerfan.feedback.control.data.DataLinkStore.moved(serverLevel, back);
        for (Lowering plan : plans) {
            io.github.soundgoodizerfan.feedback.machine.bearing.BlockMoves.enter();
            try {
                SubLevelAssemblyHelper.moveBlocks(level, plan.transform, plan.blocks);
            } finally {
                io.github.soundgoodizerfan.feedback.machine.bearing.BlockMoves.leave();
            }
            for (BlockPos p : plan.blocks) {
                var put = level.getBlockEntity(plan.transform.apply(p));
                // Belts follow what went back with them, too.
                if (put instanceof MicroCellBlockEntity cell)
                    cell.retarget(back);
                else if (put instanceof io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlockEntity pulley)
                    pulley.retarget(back);
            }
            plan.body.getPlot().destroyAllBlocks(); // the cells
            ServerSubLevelContainer.getContainer(level).removeSubLevel(plan.body, SubLevelRemovalReason.REMOVED);
        }
        HOLDING.remove(body, this);
        body = null;
        height = 0;
        setChanged();
        sync();
        return "lowered";
    }

    /** One body's way back to blocks: its blocks, its frames, and where they land. */
    private record Lowering(ServerSubLevel body, List<BlockPos> blocks, SubLevelAssemblyHelper.AssemblyTransform transform) {
    }

    @Nullable
    private static Lowering plan(ServerLevel level, ServerSubLevel s) {
        var box = s.getPlot().getBoundingBox();
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(p);
            if (state.isAir())
                continue;
            blocks.add(p.immutable());
        }
        if (blocks.isEmpty())
            return null;
        BlockPos from = blocks.get(0);
        BlockPos to = BlockPos.containing(s.logicalPose().transformPosition(Vec3.atCenterOf(from)));
        return new Lowering(s, blocks, new SubLevelAssemblyHelper.AssemblyTransform(from, to, 0, Rotation.NONE, level));
    }

    /** Drops the vehicle into physics: the lift is bare and back at rest. */
    public void release(ServerLevel level) {
        letGo(level);
        if (body != null)
            HOLDING.remove(body, this);
        body = null;
        height = 0;
        setChanged();
        sync();
    }

    /** Tells the clients how high the lift stands, so the renderer can draw the column up to the lifted body. */
    private void sync() {
        if (level == null)
            return;
        BlockState state = getBlockState();
        boolean raised = height > 0;
        if (state.getValue(LiftBlock.RAISED) != raised) // the block's own shape and model drop the platform while it rides up
            level.setBlock(worldPosition, state.setValue(LiftBlock.RAISED, raised), 3);
        else
            level.sendBlockUpdated(worldPosition, state, state, 3);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt("Height", height);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    private void letGo(ServerLevel level) {
        if (hold != null && hold.isValid())
            hold.remove();
        hold = null;
        if (held(level) instanceof ServerSubLevel s)
            SubLevelPhysicsSystem.get(level).getPipeline().wakeUp(s);
    }

    @Nullable
    private ServerSubLevel held(ServerLevel level) {
        return body != null && ServerSubLevelContainer.getContainer(level).getSubLevel(body) instanceof ServerSubLevel s ? s : null;
    }

    /** The middle of the lift's top face, where the vehicle sits, at the lift's current height. */
    private Vector3d top() {
        return new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 1 + height, worldPosition.getZ() + 0.5);
    }

    /**
     * True if this lift is itself part of a lifted vehicle. Its position is then in that vehicle's
     * plot, not the world, so a hold made from it fails Sable's anchor check -- and the joint
     * would tie a body to a point inside another one anyway. A lift on a vehicle does not lift.
     */
    private boolean onVehicle() {
        return SableCompanion.INSTANCE.getContaining(level, worldPosition) != null;
    }

    /** Makes the hold once the body is loaded, and again whenever it has been dropped. */
    static void serverTick(Level level, BlockPos pos, BlockState state, LiftBlockEntity be) {
        if (be.body == null || (be.hold != null && be.hold.isValid()) || !(level instanceof ServerLevel server))
            return;
        if (be.onVehicle()) { // lifted from a save made before lifts on vehicles were refused
            be.release(server);
            return;
        }
        ServerSubLevel s = be.held(server);
        if (s == null)
            return; // not loaded yet
        if (s.isRemoved()) {
            be.body = null;
            be.setChanged();
            return;
        }
        var pipeline = SubLevelPhysicsSystem.get(server).getPipeline();
        be.hold = pipeline.addConstraint(s, null, new FixedConstraintConfiguration(be.anchor, be.top(), new Quaterniond()));
        pipeline.wakeUp(s);
    }

    /** The body {@code id} is gone (picked up into a Lift item): whatever lift held it is bare. */
    static void forget(ServerLevel level, UUID id) {
        LiftBlockEntity lift = HOLDING.remove(id);
        if (lift == null)
            return;
        if (lift.hold != null && lift.hold.isValid())
            lift.hold.remove();
        lift.hold = null;
        lift.body = null;
        lift.height = 0;
        lift.setChanged();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (body != null && level instanceof ServerLevel)
            HOLDING.put(body, this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (body != null)
            HOLDING.remove(body, this);
        if (hold != null && hold.isValid())
            hold.remove();
        hold = null;
    }

    /** What the lift holds is a body at an address in the shipyard, not part of the block: a lift copied into an item (creative pick-block) must come out bare, or the copy claims the same body. */
    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Body");
        tag.remove("Height");
        tag.remove("AnchorX");
        tag.remove("AnchorY");
        tag.remove("AnchorZ");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Height", height);
        if (body != null) {
            tag.putUUID("Body", body);
            tag.putDouble("AnchorX", anchor.x);
            tag.putDouble("AnchorY", anchor.y);
            tag.putDouble("AnchorZ", anchor.z);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        height = tag.getInt("Height");
        body = tag.hasUUID("Body") ? tag.getUUID("Body") : null;
        anchor.set(tag.getDouble("AnchorX"), tag.getDouble("AnchorY"), tag.getDouble("AnchorZ"));
    }
}

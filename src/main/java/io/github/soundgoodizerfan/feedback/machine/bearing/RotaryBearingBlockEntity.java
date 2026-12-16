/*
 * Feedback -- a Minecraft technology mod.
 * Copyright (C) 2026 soundgoodizerfan
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * Assets under src/main/resources/assets are NOT covered by this licence.
 * See LICENSE-ASSETS.
 */
package io.github.soundgoodizerfan.feedback.machine.bearing;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPropagator;
import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import io.github.soundgoodizerfan.feedback.vehicle.micro.Welds;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A full-size Rotary Bearing or Ring Gear on the network, and its hold on the body it turns
 * ({@link Joint}; {@code docs/dev/vehicle.md}).
 * Assembles whole blocks as the Lift does; puts them back home, unturned.
 */
public class RotaryBearingBlockEntity extends RotationNode implements io.github.soundgoodizerfan.feedback.fitting.StoredFittable {

    @Nullable
    private Joint bearing;

    /** The facing as last ticked: what a broken bearing's body is put back about, when the block's own state is gone. */
    private Direction lastFacing;

    private final io.github.soundgoodizerfan.feedback.fitting.FittingStore fittings = new io.github.soundgoodizerfan.feedback.fitting.FittingStore();

    public RotaryBearingBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.ROTARY_BEARING.get(), pos, state);
    }

    @Override
    public io.github.soundgoodizerfan.feedback.fitting.FittingStore fittings() {
        return fittings;
    }

    @Override
    public boolean canMount(io.github.soundgoodizerfan.feedback.fitting.SidedFitting fitting, net.minecraft.core.Direction side) {
        return false;
    }

    /** A rotary bearing honours one levitation sleeve and one coupling sleeve. */
    @Override
    public boolean canAdd(io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting upgrade) {
        if (upgrade instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.CouplingSleeveFitting)
            return coupling() == null;
        return upgrade instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.LevitationSleeveFitting
                && io.github.soundgoodizerfan.feedback.fitting.upgrade.LevitationSleeves.of(this) == null;
    }

    /** The coupling sleeve fitted, or null. */
    @Nullable
    public io.github.soundgoodizerfan.feedback.fitting.upgrade.CouplingSleeveFitting coupling() {
        for (var u : fittings.upgrades())
            if (u instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.CouplingSleeveFitting c)
                return c;
        return null;
    }

    /**
     * What the coupling does now, for Jade: 0 no sleeve, 1 sleeve idle (a role other than 0, or nothing held), 2 the shaft turns
     * the body, 3 the body turns the shaft. Words only; the push itself reads off the network.
     */
    public int couplingState() {
        if (coupling() == null)
            return 0;
        if (bearing == null || !bearing.coupled())
            return 1;
        return Math.abs(lastPush) < 1e-3f ? 1 : lastPush * getRpm().value() >= 0f ? 3 : 2;
    }

    /** The coupling's last push on the run, Su along the network's positive sense; server only. */
    private float lastPush;
    /** The run's speed as this bearing last left it, to tell what the run did to it since. */
    private float shaftSet;

    @Override
    public boolean addUpgrade(io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting upgrade) {
        boolean added = fittings.upgrades().add(upgrade);
        if (added) {
            syncFittings();
            if (level != null && !level.isClientSide)
                RotationPropagator.rebuildFrom(level, worldPosition);
        }
        return added;
    }

    @Override
    public void removeUpgrade(io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting upgrade) {
        io.github.soundgoodizerfan.feedback.fitting.StoredFittable.super.removeUpgrade(upgrade);
        setChanged();
    }

    /** The share of a free hinge's damping a fitted sleeve removes, read each tick by {@link Joint}. */
    public float sleeveCut() {
        return io.github.soundgoodizerfan.feedback.fitting.upgrade.LevitationSleeves.cut(level, worldPosition, this);
    }

    @Override
    public Drag getDragSuPerRpm() {
        float cut = sleeveCut();
        Drag drag = MachineTuning.ROTARY_BEARING_DRAG_SU_PER_RPM;
        return cut <= 0f ? drag : new Drag(drag.suPerRpm() * (1f - cut));
    }

    @Override
    public Inertia getInertia() {
        return new Inertia(MachineTuning.ROTARY_BEARING_INERTIA.suTicksPerRpm() + (bearing == null ? 0 : bearing.runInertia()));
    }

    /** True while it holds a body. */
    public boolean holding() {
        return bearing != null;
    }

    private Direction facing() {
        return getBlockState().getValue(RotaryBearingBlock.FACING);
    }

    /** The hold on its body, or null. */
    @Nullable
    public Joint joint() {
        return bearing;
    }

    /** A Lift carried this bearing's parent by {@code delta} blocks. */
    public void moved(BlockPos delta) {
        if (bearing != null)
            bearing.shift(delta);
    }

    /** Assembles, or puts back. Returns the message key. */
    public String toggle(ServerLevel level) {
        boolean was = bearing == null;
        String result = was ? assemble(level) : disassemble(level);
        if (was && result.equals("assembled"))
            order = io.github.soundgoodizerfan.feedback.vehicle.AssemblyOrder.next();
        else if (!was && result.equals("disassembled") && !io.github.soundgoodizerfan.feedback.vehicle.AssemblyOrder.keeping)
            order = 0;
        setChanged();
        return result;
    }

    /** When this bearing was last assembled by hand or the Lift, for the Lift to repeat; 0 if never. */
    private long order;

    public long order() {
        return order;
    }

    private String assemble(ServerLevel level) {
        Direction f = facing();
        BlockPos front = worldPosition.relative(f), host = worldPosition.relative(f.getOpposite());
        if (level.getBlockState(front).isAir())
            return latch(level, f, front);
        List<BlockPos> blocks;
        // A welded front moves its weld group alone, glued blocks apart or not; an unwelded one takes everything touching.
        var never = java.util.Set.of(worldPosition, host);
        if (Welds.block(level, front) != 0) {
            blocks = Welds.expand(level, List.of(front), never, FTuning.ROTARY_BEARING_MAX_BLOCKS);
            if (blocks == null)
                return "too_big";
        } else {
            var gathered = SubLevelAssemblyHelper.gatherConnectedBlocks(front, level, FTuning.ROTARY_BEARING_MAX_BLOCKS,
                    (a, aState, to, toState, direction) -> !to.equals(worldPosition) && !to.equals(host) && !Joint.facesBack(toState, to, a));
            if (gathered.assemblyState() == SubLevelAssemblyHelper.GatherResult.State.NO_BLOCKS)
                return "empty";
            if (gathered.assemblyState() != SubLevelAssemblyHelper.GatherResult.State.SUCCESS || gathered.blocks() == null)
                return "too_big";
            blocks = Welds.expand(level, gathered.blocks(), never, FTuning.ROTARY_BEARING_MAX_BLOCKS);
            if (blocks == null)
                return "too_big";
        }
        // From a body too: Sable starts the new body at its parent's pose and speed, so nothing moves.
        ServerSubLevel parent = Joint.parentOf(level, worldPosition);
        BlockMoves.enter();
        ServerSubLevel made;
        try {
            made = SubLevelAssemblyHelper.assembleBlocks(level, front, blocks, BoundingBox3i.from(blocks));
        } finally {
            BlockMoves.leave();
        }
        bearing = Joint.of(made, worldAnchor(), f, front, parent);
        sync();
        return "assembled";
    }

    /**
     * Nothing to assemble, but another body is in front -- one a bearing opposite already holds, say: hinge that body here as
     * it stands, a second point of support. Nothing is made, so putting it back only lets go.
     */
    private String latch(ServerLevel level, Direction f, BlockPos front) {
        ServerSubLevel parent = Joint.parentOf(level, worldPosition);
        ServerSubLevel other = Joint.bodyAt(level, parent,
                new org.joml.Vector3d(front.getX() + 0.5, front.getY() + 0.5, front.getZ() + 0.5));
        if (other == null)
            return "empty";
        bearing = Joint.of(other, worldAnchor(), f, front, parent);
        bearing.markLinked();
        sync();
        RotationPropagator.rebuildFrom(level, worldPosition);
        return "assembled";
    }

    private String disassemble(ServerLevel level) {
        return disassemble(level, facing());
    }

    /** Puts the body back at the nearest quarter turn about {@code f}'s axis; its blocks and their states turn with it. */
    private String disassemble(ServerLevel level, Direction f) {
        if (bearing.linked()) {
            forget(level);
            return "disassembled";
        }
        ServerSubLevel s = bearing.held(level);
        if (s == null)
            return "not_loaded";
        if (Joint.carriesChild(level, s))
            return "has_child";
        var box = s.getPlot().getBoundingBox();
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
            if (!level.getBlockState(p).isAir())
                blocks.add(p.immutable());
        float sign = f.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1;
        int k = Math.floorMod(Math.round(sign * bearing.turned(s, Joint.parentOf(level, worldPosition), f) / 90f), 4);
        // A micro cell's voxels are not turned by a block move, only its position: a body with cells goes back unturned.
        if (k != 0)
            for (BlockPos p : blocks)
                if (level.getBlockState(p).getBlock() instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlock)
                    return "misaligned";
        var transform = new TurnedTransform(bearing.homeFrom(), bearing.homeTo(), worldPosition, f.getAxis(), k, level);
        for (BlockPos p : blocks)
            if (!level.getBlockState(transform.apply(p)).canBeReplaced())
                return "blocked";
        bearing.letGo();
        BlockMoves.enter();
        try {
            if (!blocks.isEmpty())
                SubLevelAssemblyHelper.moveBlocks(level, transform, blocks);
            ServerSubLevelContainer.getContainer(level).removeSubLevel(s, SubLevelRemovalReason.REMOVED);
        } finally {
            BlockMoves.leave();
        }
        forget(level);
        return "disassembled";
    }

    private void forget(ServerLevel level) {
        if (bearing != null)
            bearing.letGo();
        bearing = null;
        sync();
        RotationPropagator.rebuildFrom(level, worldPosition);
    }

    void tickServer(ServerLevel level) {
        if (bearing == null)
            return;
        if (bearing.gone(level)) {
            forget(level);
            return;
        }
        lastFacing = facing();
        // A coupling sleeve locks the body to the shaft: the body then leaves the run's inertia and its torque reaches the run.
        var sleeve = coupling();
        boolean rebuild = bearing.couple(sleeve == null ? 0f : sleeve.grip());
        rebuild |= bearing.tick(level, worldPosition, worldAnchor(), facing(), getRpm().value());
        float sign = facing().getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1;
        var net = getNetwork();
        if (bearing.coupled() && net != null && getRatio() != 0f) {
            // The body is the flywheel: what the run's sources and loads did to the shaft since last tick is a torque on the body,
            // and the shaft then reads the body's real spin. Both ways conserve; the shaft never integrates its own speed.
            float torque = (net.getCurrentRpm().value() - shaftSet) * net.runInertia() / getRatio();
            bearing.setShaftTorque(torque, sign);
            lastPush = -torque;
            shaftSet = bearing.spinRpm(level, worldPosition, facing()) / getRatio();
            net.inheritSpeed(shaftSet);
        } else
            shaftSet = net == null ? 0f : net.getCurrentRpm().value();
        // What the road does to a wheel on this bearing reaches the run as a push.
        float road = bearing.takeRoadSu(sign, 1);
        if (!bearing.coupled())
            lastPush = road;
        if (road != 0 && getNetwork() != null)
            getNetwork().driveExternally(io.github.soundgoodizerfan.feedback.core.rotation.Referral.torque(new io.github.soundgoodizerfan.feedback.core.unit.Su(road), getRatio()),
                    new Drag(0f), new Inertia(0f));
        if (rebuild)
            RotationPropagator.rebuildFrom(level, worldPosition);
    }

    private Vector3d worldAnchor() {
        Direction f = facing();
        return new Vector3d(worldPosition.getX() + 0.5 + 0.5 * f.getStepX(), worldPosition.getY() + 0.5 + 0.5 * f.getStepY(),
                worldPosition.getZ() + 0.5 + 0.5 * f.getStepZ());
    }

    /** Broken or unloaded: the joint goes (an assembled body broken off falls free). */
    @Override
    public void setRemoved() {
        if (bearing != null) {
            // Broken (the block is gone), not unloaded: the body goes back into the world; if it cannot, it is let go and falls free.
            boolean broken = !BlockMoves.active() && level instanceof ServerLevel && lastFacing != null && level.isLoaded(worldPosition)
                    && !(level.getBlockState(worldPosition).getBlock() instanceof RotaryBearingBlock);
            if (!broken || !"disassembled".equals(disassemble((ServerLevel) level, lastFacing)))
                bearing.letGo();
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (bearing != null)
            tag.put("Bearing", bearing.save());
        tag.putLong("Order", order);
        fittings.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        bearing = tag.contains("Bearing") ? Joint.load(tag.getCompound("Bearing")) : null;
        order = tag.getLong("Order");
        fittings.load(tag, this);
    }
}

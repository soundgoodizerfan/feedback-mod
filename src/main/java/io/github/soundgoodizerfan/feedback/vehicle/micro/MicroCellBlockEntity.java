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
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.vehicle.VehicleTuning;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import io.github.soundgoodizerfan.feedback.core.rotation.MicroRotation;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPropagator;
import io.github.soundgoodizerfan.feedback.machine.bearing.Joint;
import io.github.soundgoodizerfan.feedback.machine.bearing.JointPart;
import io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlock;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;
import io.github.soundgoodizerfan.feedback.core.unit.Mu;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FVehicles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The micro-blocks inside one {@link MicroCellBlock} ({@code docs/dev/vehicle.md}): up to
 * 64 block states, one per quarter-block voxel, four to a side. A voxel is a bare block state, so
 * only blocks with no block entity of their own can be one.
 *
 * <p>Voxel {@code (x, y, z)} is index {@code x + 4y + 16z}, and the same bit of {@link #filled}.
 * Saved with a palette (a cell is mostly a few kinds of block) and synced, because the renderer
 * draws the voxels on the client and the outline is traced from them there.
 *
 * <p>A voxel whose block is a {@link MicroRotation} (shaft, cog, gearbox) also has a
 * {@link MicroRotor}, a rotation network member held here: no block entity per voxel. The cell
 * tells the propagator when rotors come and go, and saves and syncs their speed and angle.
 */
public class MicroCellBlockEntity extends BlockEntity implements BlockEntitySubLevelActor {

    /** Voxels along one edge of a cell: each is a quarter block. */
    public static final int N = 4;
    public static final int VOXELS = N * N * N;
    /** A block is 1000 mB (philosophy section 17), so a voxel is a 64th of that. */
    private static final float VOXEL_MB = 1000f / VOXELS;

    private final BlockState[] voxels = new BlockState[VOXELS];
    /** Bit {@code index(x, y, z)}: that voxel holds a block. */
    private long filled;
    /** Counts every {@link #commit}: a body's scans (wheels, wings) are redone only when this has moved. */
    private static final java.util.concurrent.atomic.AtomicLong EDITS = new java.util.concurrent.atomic.AtomicLong();

    public static long edits() {
        return EDITS.get();
    }

    /** Something a body's scans read changed outside a cell (a tire hub placed, fitted or broken in coarsespace): the scans are redone. */
    public static void touched() {
        EDITS.incrementAndGet();
    }

    private final MicroRotor[] rotors = new MicroRotor[VOXELS];
    /** The block a wedge voxel is made of (its look, weight and what mining it gives back); null: the stock wedge. */
    private final BlockState[] skins = new BlockState[VOXELS];
    /** Each voxel's stored weld id, read through {@code Welds}; 0 is none. */
    private final int[] welds = new int[VOXELS];
    /** Each bearing voxel's assembly stamp (see {@code AssemblyOrder}); 0 is never assembled. */
    private final long[] orders = new long[VOXELS];
    /** Machines hosted in voxels (docs/specs/finespace_hosting_spec.md): the block entity of a modular machine, and the item it came from (its figures unscaled), by voxel index. */
    private final net.minecraft.world.level.block.entity.BlockEntity[] hosted = new net.minecraft.world.level.block.entity.BlockEntity[VOXELS];
    private final net.minecraft.world.item.ItemStack[] hostedItems = new net.minecraft.world.item.ItemStack[VOXELS];
    /** Belts from pulley voxels to pulley voxels (see {@link MicroBelts}), each with its condition. */
    private final it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<MicroBelts.End> belts = new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();
    private final float[] beltWear = new float[VOXELS];
    /** Which voxels are pulleys: only these are looked at for belts. */
    private long pulleys;
    /** Which voxels are differentials, and how far each has shared its speed from even. */
    private long diffs;
    private final float[] shares = new float[VOXELS];
    /** Which voxels are flywheels: only these are looked at for rim strain. */
    private long flywheels;
    /** Server: rotors taken out since the last {@link #commit}, and whether any came in. */
    private final List<MicroRotor> gone = new ArrayList<>();
    private boolean rotorAdded;
    /**
     * Octants left out of this cell's physics collider (not its players' shape): a micro bearing's
     * clearance. After a split the turned body's cells keep their places, so a body cell and the world
     * cell it was split from share a position and would share half-block octants -- and the bearing
     * voxel's octant would touch the turned voxel's -- so the body would collide with its own stator
     * and stall (playtest 2026-11-02: "turns a little and stops"). Set on both sides by
     * {@link MicroBearings}, cleared on put-back.
     */
    private int clear;
    /**
     * Voxels left out of the voxel collider (MicroColliders): a micro bearing's hinge -- the bearing
     * voxel on the stator side, the voxel in front on the turned side -- whose faces touch at the
     * turning face and would rub. Set by MicroBearings, cleared on put-back.
     */
    private long hinge;
    /** The voxel collider is to be written on the next server tick (after a load). */
    private boolean colliderDue = true;
    /** A piston voxel's commanded level, -1 to 1 of its travel, by voxel index; set by a card or a test, not saved. */
    private final float[] levels = new float[VOXELS];

    public float level(int index) {
        return levels[index];
    }

    public void setLevel(int index, float level) {
        levels[index] = Math.clamp(level, -1f, 1f);
    }

    /** A driven hinge's brake level, 0 to 1, by voxel index. */
    private final float[] brakes = new float[VOXELS];

    public void setBrake(int index, float level) {
        brakes[index] = Math.clamp(level, 0f, 1f);
    }

    private final VoxelNode[] nodes = new VoxelNode[VOXELS];

    /** The voxel as a part a card can set, or null if it is not one. */
    @Nullable
    public VoxelNode nodeFor(int index) {
        if (index < 0 || index >= VOXELS || !VoxelNode.settable(voxels[index]))
            return null;
        if (nodes[index] == null)
            nodes[index] = new VoxelNode(this, index);
        return nodes[index];
    }

    /** Micro bearings among the voxels that have a body assembled, by voxel index. */
    private final Int2ObjectOpenHashMap<Joint> bearings = new Int2ObjectOpenHashMap<>();
    /** The voxels that carry an end of a suspension spring, by voxel index. */
    private final Int2ObjectOpenHashMap<io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd> springEnds = new Int2ObjectOpenHashMap<>();

    /** A voxel as the place a spring ends: its centre. */
    public final class SpringHost implements io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd.Host {
        private final int index;

        SpringHost(int index) {
            this.index = index;
        }

        public MicroCellBlockEntity cell() {
            return MicroCellBlockEntity.this;
        }

        public int index() {
            return index;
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
        public org.joml.Vector3d anchor() {
            // A full-size part (BigParts) holds its rod where the block would: its middle, or a Drive Joint's yoke.
            if (welds[index] < 0 && voxels[index] != null) {
                var min = BigParts.min(level, BigParts.voxel(worldPosition, index));
                var out = new org.joml.Vector3d(min.getX() / 4.0 + 0.5, min.getY() / 4.0 + 0.5, min.getZ() / 4.0 + 0.5);
                if (voxels[index].getBlock() instanceof io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveJointBlock) {
                    var f = BigParts.facing(voxels[index]);
                    out.sub(0.28 * f.getStepX(), 0.28 * f.getStepY(), 0.28 * f.getStepZ());
                }
                return out;
            }
            return new org.joml.Vector3d(worldPosition.getX() + ((index & 3) + 0.5) / 4, worldPosition.getY() + ((index >> 2 & 3) + 0.5) / 4,
                    worldPosition.getZ() + ((index >> 4) + 0.5) / 4);
        }

        @Override
        public boolean removed() {
            return isRemoved();
        }

        @Override
        public void sync() {
            setChanged();
            if (level != null && !level.isClientSide)
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** The spring end under {@code key} (a voxel index, plus {@code VOXELS} for its second drive shaft); made if there is none and {@code make}. */
    @Nullable
    public io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd springEnd(int key, boolean make) {
        var end = springEnds.get(key);
        if (end == null && make)
            springEnds.put(key, end = new io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd(new SpringHost(key & (VOXELS - 1))));
        return end;
    }

    /** Forgets voxel {@code index}'s ends without dropping what they hold. */
    public void releaseSprings(int index) {
        for (int s = 0; s < io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.SLOTS; s++) {
            var end = springEnds.remove(index + VOXELS * s);
            if (end != null)
                end.unload();
        }
    }

    /** What voxel {@code index}'s spring end holds, to be {@link #landSpring landed} where the voxel goes; null if it holds none. */
    @Nullable
    public CompoundTag springTag(int index) {
        CompoundTag tag = new CompoundTag();
        for (int s = 0; s < io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.SLOTS; s++) {
            var end = springEnds.get(index + VOXELS * s);
            if (end == null || end.free())
                continue;
            CompoundTag one = new CompoundTag();
            end.save(one, level.registryAccess());
            tag.put("End" + s, one);
        }
        return tag.isEmpty() ? null : tag;
    }

    /** Gives voxel {@code index} the spring end {@code tag} was taken from: same id, so the far end still finds it. */
    public void landSpring(int index, CompoundTag tag) {
        for (int s = 0; s < io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.SLOTS; s++)
            if (voxels[index] != null && tag.contains("End" + s))
                springEnd(index + VOXELS * s, true).load(tag.getCompound("End" + s), level.registryAccess());
    }

    public Int2ObjectOpenHashMap<io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd> springEnds() {
        return springEnds;
    }
    /** Set by chunk unload, so setRemoved does not take an unload for the cell being broken. */
    private boolean unloaded;
    @Nullable
    private VoxelShape shape;

    public MicroCellBlockEntity(BlockPos pos, BlockState state) {
        super(FVehicles.MICRO_CELL_ENTITY.get(), pos, state);
    }

    public static int index(int x, int y, int z) {
        return x + N * y + N * N * z;
    }

    /** The block in voxel {@code index}, or null if it is empty. */
    @Nullable
    public BlockState get(int index) {
        return voxels[index];
    }

    @Nullable
    public BlockState get(int x, int y, int z) {
        return voxels[index(x, y, z)];
    }

    public boolean isEmpty() {
        return filled == 0;
    }

    /** How many voxels hold a block; the air drag of a body of cells goes by it ({@code AirDrag}). */
    public int voxelCount() {
        return Long.bitCount(filled);
    }

    public long filled() {
        return filled;
    }

    // --- hosted machines ----------------------------------------------------------------------

    /** Voxel {@code index}, just set to a machine's state, becomes that machine, made from {@code stack}; call {@link #commit} after. */
    public boolean host(int index, net.minecraft.world.item.ItemStack stack) {
        if (level == null || voxels[index] == null)
            return false;
        var be = FineHosts.make(level, worldPosition, voxels[index], stack);
        if (be == null)
            return false;
        install(index, be, stack);
        return true;
    }

    /** A machine lifted out of its voxel with everything it holds, to be landed in another (a joint's arm turning it into the world and back). */
    public record Lifted(net.minecraft.world.item.ItemStack item, CompoundTag save) {
    }

    /** The machine in voxel {@code index} as it stands, or null; it stays where it is. */
    @Nullable
    public Lifted lift(int index) {
        if (level == null || hosted[index] == null || hostedItems[index] == null)
            return null;
        return new Lifted(hostedItems[index].copy(), hosted[index].saveWithFullMetadata(level.registryAccess()));
    }

    /** Voxel {@code index}, just set to the state the machine now stands in, becomes {@code machine} again; call {@link #commit} after. */
    public boolean land(int index, Lifted machine) {
        if (level == null)
            return false;
        var be = voxels[index] == null ? null
                : net.minecraft.world.level.block.entity.BlockEntity.loadStatic(worldPosition, voxels[index], machine.save(), level.registryAccess());
        if (be == null) {
            // A machine never vanishes: one that cannot stand where it was sent drops as its item.
            if (level instanceof net.minecraft.server.level.ServerLevel && !machine.item().isEmpty())
                Block.popResource(level, worldPosition, machine.item().copy());
            return false;
        }
        be.setLevel(level);
        install(index, be, machine.item());
        return true;
    }

    private void install(int index, net.minecraft.world.level.block.entity.BlockEntity be, net.minecraft.world.item.ItemStack stack) {
        hosted[index] = be;
        hostedItems[index] = stack.copyWithCount(1);
        hostedCount++;
        setChanged();
        level.invalidateCapabilities(worldPosition);
        if (be instanceof io.github.soundgoodizerfan.feedback.core.rotation.RotationNode node) {
            hostedRotors[index] = new HostedRotor(this, index, node);
            if (!level.isClientSide)
                RotationPropagator.queue(level, worldPosition);
        }
        if (be instanceof io.github.soundgoodizerfan.feedback.core.electric.ElectricNode && !level.isClientSide)
            io.github.soundgoodizerfan.feedback.core.electric.ElectricPropagator.requeue(level, worldPosition);
    }

    private int hostedCount;

    /**
     * A hosted machine wrote its own block state (lit, open, glowing): its voxel takes it, as a block's own state would change in place.
     * False if {@code machine} is not hosted here.
     */
    boolean hostedState(net.minecraft.world.level.block.entity.BlockEntity machine, BlockState state) {
        for (int i = 0; i < VOXELS; i++)
            if (hosted[i] == machine) {
                if (voxels[i] == state)
                    return true;
                voxels[i] = state;
                machine.setBlockState(state);
                shape = null;
                synced();
                return true;
            }
        return false;
    }

    /** A hosted machine changed through its own use: save the cell and send it to the players watching. */
    void synced() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * What the hosted machines offer as {@code capability} on the cell's face {@code side}: the first machine that answers, the ones on that
     * face first. A pipe or a hopper finds a machine by the block entity at a position, which is the cell, so the cell answers for it.
     */
    @Nullable
    public <T, C> T hostedCapability(net.neoforged.neoforge.capabilities.BlockCapability<T, C> capability, C context) {
        if (level == null || hostedCount == 0)
            return null;
        Direction face = context instanceof Direction d ? d : null;
        T found = null;
        for (int pass = 0; pass < 2 && found == null; pass++)
            for (int i = 0; i < VOXELS && found == null; i++) {
                var be = hosted[i];
                if (be == null)
                    continue;
                boolean onFace = face == null || switch (face) {
                    case DOWN -> (i >> 2 & 3) == 0;
                    case UP -> (i >> 2 & 3) == N - 1;
                    case NORTH -> (i >> 4) == 0;
                    case SOUTH -> (i >> 4) == N - 1;
                    case WEST -> (i & 3) == 0;
                    case EAST -> (i & 3) == N - 1;
                };
                if (pass == 0 && !onFace)
                    continue;
                found = level.getCapability(capability, worldPosition, be.getBlockState(), be, context);
            }
        return found;
    }

    /** The machine in voxel {@code index}, or null. */
    @Nullable
    public net.minecraft.world.level.block.entity.BlockEntity hosted(int index) {
        return hosted[index];
    }

    /** Every hosted machine that is an electric node: each is a node of its own on the electric network, found by its voxel. */
    public List<io.github.soundgoodizerfan.feedback.core.electric.ElectricNode> hostedElectrics() {
        List<io.github.soundgoodizerfan.feedback.core.electric.ElectricNode> out = new ArrayList<>();
        for (var be : hosted)
            if (be instanceof io.github.soundgoodizerfan.feedback.core.electric.ElectricNode node)
                out.add(node);
        return out;
    }

    /** The heat source hosted in voxel {@code index}, or null. */
    @Nullable
    public io.github.soundgoodizerfan.feedback.core.thermal.HeatSource hostedHeatSource(int index) {
        return hosted[index] instanceof io.github.soundgoodizerfan.feedback.core.thermal.HeatSource source ? source : null;
    }

    /** A hosted machine has burnt out: its voxel is emptied and nothing drops. False if {@code machine} is not hosted here. */
    public boolean burnedOut(net.minecraft.world.level.block.entity.BlockEntity machine) {
        int i = voxelOf(machine);
        if (i < 0)
            return false;
        releaseHosted(i);
        set(i, null);
        commit();
        return true;
    }

    /** The voxel {@code machine} is hosted in, or -1. */
    public int voxelOf(net.minecraft.world.level.block.entity.BlockEntity machine) {
        for (int i = 0; i < VOXELS; i++)
            if (hosted[i] == machine)
                return i;
        return -1;
    }

    /** The voxel beside {@code index} toward {@code face}, or -1 when that is outside the cell. */
    public static int beside(int index, net.minecraft.core.Direction face) {
        int x = (index & 3) + face.getStepX(), y = (index >> 2 & 3) + face.getStepY(), z = (index >> 4) + face.getStepZ();
        return x < 0 || x >= N || y < 0 || y >= N || z < 0 || z >= N ? -1 : index(x, y, z);
    }

    /** The voxel at the same place in the next cell toward {@code face}: the coordinate along it wraps. */
    public static int wrapped(int index, net.minecraft.core.Direction face) {
        return index((index & 3) + face.getStepX() + N & N - 1, (index >> 2 & 3) + face.getStepY() + N & N - 1, (index >> 4) + face.getStepZ() + N & N - 1);
    }

    /** The {@code N * N} voxels on the face of a cell that looks toward {@code side}. */
    public static int[] plane(net.minecraft.core.Direction side) {
        int[] out = new int[N * N];
        int fixed = side.getAxisDirection() == net.minecraft.core.Direction.AxisDirection.POSITIVE ? N - 1 : 0, k = 0;
        for (int a = 0; a < N; a++)
            for (int b = 0; b < N; b++)
                out[k++] = switch (side.getAxis()) {
                    case X -> index(fixed, a, b);
                    case Y -> index(a, fixed, b);
                    case Z -> index(a, b, fixed);
                };
        return out;
    }

    /** Whether {@code machine} is hosted in this cell. */
    public boolean holds(net.minecraft.world.level.block.entity.BlockEntity machine) {
        for (var be : hosted)
            if (be == machine)
                return true;
        return false;
    }

    /** True if any voxel holds a machine. */
    public boolean hasHosted() {
        return hostedCount > 0;
    }

    /**
     * Takes the machine out of voxel {@code index}, giving the item it was made from with the machine's own state on it (its condition,
     * contents and the rest it keeps as components) and its figures back at full size; empty for none.
     */
    public net.minecraft.world.item.ItemStack releaseHosted(int index) {
        var be = hosted[index];
        if (be == null)
            return net.minecraft.world.item.ItemStack.EMPTY;
        var item = hostedItems[index] == null ? net.minecraft.world.item.ItemStack.EMPTY : hostedItems[index].copy();
        // A wire voxel gives back the fine wire it was drawn from, as it came (its stack is the form, not a cable).
        if (!item.isEmpty() && !FineHosts.isFineWire(be)) {
            item.applyComponents(be.collectComponents());
            FineHosts.unscaled(item);
        }
        // A rotation machine leaves its network as the stand-in the network knows it by, before it is removed itself.
        var rotor = hostedRotors[index];
        if (rotor != null) {
            if (level != null && !level.isClientSide)
                RotationPropagator.onRemoved(level, List.of(rotor));
            rotor.setNetwork(null);
            hostedRotors[index] = null;
        }
        // Out of the cell before it is removed, so a run rebuilt as it goes cannot find it again.
        hosted[index] = null;
        hostedItems[index] = null;
        be.setRemoved();
        hostedCount--;
        setChanged();
        if (level != null)
            level.invalidateCapabilities(worldPosition);
        return item;
    }

    /** Runs each machine's own ticker, as its block would. */
    @SuppressWarnings("unchecked")
    private void tickHosted(net.minecraft.server.level.ServerLevel server) {
        for (var be : hosted) {
            if (be == null)
                continue;
            BlockState st = be.getBlockState();
            if (st.getBlock() instanceof net.minecraft.world.level.block.EntityBlock eb) {
                var ticker = (net.minecraft.world.level.block.entity.BlockEntityTicker<net.minecraft.world.level.block.entity.BlockEntity>)
                        eb.getTicker(server, st, (net.minecraft.world.level.block.entity.BlockEntityType<net.minecraft.world.level.block.entity.BlockEntity>) be.getType());
                if (ticker != null)
                    ticker.tick(server, worldPosition, st, be);
            }
        }
    }

    /** The full-size tire hubs whose core voxel is here, by that voxel; found again every second. */
    private final it.unimi.dsi.fastutil.ints.Int2ObjectMap<BigWheel> wheels = new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();

    /** A machine that pushes a body (a thruster) does so through its cell; so does a full-size wheel. */
    @Override
    public void sable$physicsTick(dev.ryanhcode.sable.sublevel.ServerSubLevel subLevel, dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle handle, double timeStep) {
        for (BigWheel wheel : wheels.values())
            wheel.step(subLevel.getLevel(), subLevel, timeStep);
        for (var be : hosted)
            if (be instanceof BlockEntitySubLevelActor actor)
                actor.sable$physicsTick(subLevel, handle, timeStep);
    }

    @Override
    public void setLevel(net.minecraft.world.level.Level level) {
        super.setLevel(level);
        for (var be : hosted)
            if (be != null)
                be.setLevel(level);
    }

    /** Puts {@code state} in voxel {@code index}, or empties it for null. Call {@link #commit} once the edits are done. */
    public void set(int index, @Nullable BlockState state) {
        // A machine whose voxel is replaced or emptied by anything but its owner taking it out (releaseHosted) drops as an item, never vanishes.
        if (hosted[index] != null) {
            var item = releaseHosted(index);
            if (level instanceof net.minecraft.server.level.ServerLevel && !item.isEmpty())
                Block.popResource(level, worldPosition, item);
        }
        BlockState was = voxels[index];
        if (state == null && level instanceof net.minecraft.server.level.ServerLevel)
            for (int s = 0; s < io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.SLOTS; s++) {
                var end = springEnds.remove(index + VOXELS * s);
                var spring = end == null ? net.minecraft.world.item.ItemStack.EMPTY : end.unfit();
                if (!spring.isEmpty())
                    Block.popResource(level, worldPosition, spring);
            }
        voxels[index] = state;
        skins[index] = null;
        welds[index] = 0;
        orders[index] = 0;
        filled = state == null ? filled & ~(1L << index) : filled | 1L << index;
        shape = null;
        if (rotors[index] != null)
            gone.add(rotors[index]);
        // A bearing voxel taken out lets its body go (it falls free, as a full-size bearing broken does).
        Joint held = bearings.remove(index);
        if (held != null) {
            // Broken, the bearing gives its body back to the world as voxels; if it cannot (blocked, or a body of its own on it) the body is let go.
            boolean back = level instanceof net.minecraft.server.level.ServerLevel server && was != null
                    && (state == null || !(state.getBlock() instanceof io.github.soundgoodizerfan.feedback.machine.bearing.JointPart))
                    && MicroBearings.release(server, this, index, was, held);
            if (!back) {
                held.letGo();
                if (level != null && !level.isClientSide)
                    MicroBearings.unclear(level, held);
            }
        }
        float wear = rotors[index] != null && state != null && rotors[index].state() == state ? rotors[index].condition() : 1f;
        rotors[index] = state != null && state.getBlock() instanceof MicroRotation ? new MicroRotor(this, index, state) : null;
        if (rotors[index] != null)
            rotors[index].setCondition(wear);
        unlinkBelt(index);
        pulleys = state != null && state.getBlock() instanceof io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlock
                ? pulleys | 1L << index : pulleys & ~(1L << index);
        diffs = state != null && state.getBlock() instanceof io.github.soundgoodizerfan.feedback.machine.differential.DifferentialBlock
                ? diffs | 1L << index : diffs & ~(1L << index);
        shares[index] = 0;
        flywheels = state != null && state.getBlock() instanceof io.github.soundgoodizerfan.feedback.machine.shaft.FlywheelBlock
                ? flywheels | 1L << index : flywheels & ~(1L << index);
        rotorAdded |= rotors[index] != null;
    }

    @Nullable
    public MicroBelts.End belt(int index) {
        return belts.get(index);
    }

    public void setBelt(int index, MicroBelts.End far) {
        belts.put(index, far);
        beltWear[index] = 1;
        syncSpin();
    }

    float beltCondition(int index) {
        return beltWear[index] == 0 ? 1 : beltWear[index];
    }

    void wearBelt(int index, float condition) {
        beltWear[index] = condition;
        setChanged();
    }

    /** Drops the belt at voxel {@code index} from both ends; the far end only if it is loaded. */
    public void unlinkBelt(int index) {
        MicroBelts.End far = belts.remove(index);
        beltWear[index] = 0;
        if (far == null)
            return;
        syncSpin();
        if (far.index() == -1) {
            // The far end is a pulley block: it forgets this voxel.
            if (level != null && level.isLoaded(far.pos()) && level.getBlockEntity(far.pos()) instanceof io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlockEntity block
                    && worldPosition.equals(block.getBeltPartner()) && block.getBeltVoxel() == index)
                block.unlinkBelt();
            return;
        }
        if (level != null && level.isLoaded(far.pos()) && level.getBlockEntity(far.pos()) instanceof MicroCellBlockEntity other) {
            MicroBelts.End back = other.belts.get(far.index());
            if (back != null && back.pos().equals(worldPosition) && back.index() == index) {
                other.belts.remove(far.index());
                other.syncSpin();
            }
        }
    }

    /** The block voxel {@code index}, a wedge, is made of; null for the stock wedge or a voxel that is not one. */
    @Nullable
    public int weld(int index) {
        return welds[index];
    }

    /** Call {@link #commit} after. */
    public long order(int index) {
        return orders[index];
    }

    public void setOrder(int index, long stamp) {
        orders[index] = voxels[index] != null ? stamp : 0;
    }

    public void setWeld(int index, int id) {
        // A negative id is a full-size part's (BigParts): a weld never takes it over.
        if (welds[index] < 0 && id > 0)
            return;
        welds[index] = voxels[index] != null ? id : 0;
    }

    public BlockState skin(int index) {
        return skins[index];
    }

    /** Makes wedge voxel {@code index} of {@code skin}; call {@link #commit} after. */
    public void setSkin(int index, @Nullable BlockState skin) {
        skins[index] = voxels[index] != null && MicroWedgeBlock.is(voxels[index]) ? skin : null;
    }

    /** Hosted machines that are rotation nodes, by voxel index: the network is shown these in place of the machines. */
    private final HostedRotor[] hostedRotors = new HostedRotor[VOXELS];

    /** The rotation member in voxel {@code index}: its rotor, or a hosted machine's stand-in; null if there is none. */
    @Nullable
    public FineMember member(int index) {
        return rotors[index] != null ? rotors[index] : hostedRotors[index];
    }

    /** Every rotation member in this cell: its rotors and its hosted rotation machines. */
    public List<FineMember> rotationMembers() {
        List<FineMember> out = new ArrayList<>();
        for (int i = 0; i < VOXELS; i++) {
            FineMember m = member(i);
            if (m != null)
                out.add(m);
        }
        return out;
    }

    /** The rotor in voxel {@code index}, or null if that voxel is not a rotation part. */
    @Nullable
    public MicroRotor rotor(int index) {
        return rotors[index];
    }

    /** Every rotor in this cell. */
    public List<MicroRotor> rotors() {
        List<MicroRotor> out = new ArrayList<>();
        for (MicroRotor rotor : rotors)
            if (rotor != null)
                out.add(rotor);
        return out;
    }

    /** Hands every filled voxel's block to {@code each}. */
    public void forEachVoxel(Consumer<BlockState> each) {
        for (BlockState state : voxels)
            if (state != null)
                each.accept(state);
    }

    // --- physics -------------------------------------------------------------------------------

    /** Bit {@code x/2 + 2 (y/2) + 4 (z/2)}: that half-block octant holds a voxel of {@code filled}. Zero only if none is. */
    public static int octants(long filled) {
        int out = 0;
        for (int i = 0; i < VOXELS; i++) {
            int x = i & 3, y = i >> 2 & 3, z = i >> 4;
            if ((filled >>> i & 1) != 0)
                out |= 1 << (x >> 1) + 2 * (y >> 1) + 4 * (z >> 1);
        }
        return out;
    }

    /**
     * What a voxel of {@code state} weighs, in Sable's unit: its block's material density over a
     * 64th of a block. The material table is the one source; a block no material claims weighs
     * {@link VehicleTuning#MICRO_FALLBACK_DENSITY}.
     */
    public static double voxelKpg(BlockState state) {
        var found = Material.find(MaterialTable.get().materials(), state.getBlock().asItem());
        float density = found.isPresent() && found.get().material().density().muPerMb() > 0
                ? found.get().material().density().muPerMb() : VehicleTuning.MICRO_FALLBACK_DENSITY.muPerMb();
        // A wedge is half a cube.
        return Units.kpg(new Mu(density * VOXEL_MB * (MicroWedgeBlock.is(state) ? 0.5f : 1f)));
    }

    /** The cell's Sable mass, kpg: its voxels summed. */
    public double kpg() {
        // The material lookup scans the whole table, so weigh each kind of block once.
        Map<Block, Double> each = new HashMap<>();
        double sum = 0;
        for (BlockState state : voxels)
            if (state != null)
                sum += each.computeIfAbsent(state.getBlock(), b -> voxelKpg(state));
        // A hosted machine weighs what its design says, a 64th of it (a voxel's share), not the stuff its block is made of.
        for (int i = 0; i < VOXELS; i++)
            if (hosted[i] != null && hostedItems[i] != null && voxels[i] != null) {
                float design = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.figures(hostedItems[i])
                        .get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.MASS);
                if (design > 0f)
                    sum += Units.kpg(new Mu(design * FineHosts.VOLUME)) - voxelKpg(voxels[i]);
            }
        // A skinned wedge weighs half its skin's block, not half the stock wedge's.
        for (int i = 0; i < VOXELS; i++)
            if (skins[i] != null && voxels[i] != null)
                sum += 0.5 * voxelKpg(skins[i]) - voxelKpg(voxels[i]);
        return sum;
    }

    /**
     * Brings the world in line with the voxels after an edit: the cell goes when its last voxel
     * does, otherwise its block state takes the new octants and mass class (Sable reads both off
     * the state, never off this entity -- {@link MicroCellBlock}), and the clients get the voxels.
     */
    public void commit() {
        EDITS.incrementAndGet();
        shape = null;
        if (level == null)
            return;
        // Before the cell can go: a removed rotor's run is rebuilt without it, an added one queued.
        if (!level.isClientSide) {
            RotationPropagator.onRemoved(level, List.copyOf(gone));
            if (rotorAdded)
                RotationPropagator.queue(level, worldPosition);
        }
        gone.clear();
        rotorAdded = false;
        // A voxel edit can open or close the gap a bare wire arcs over (arcs are found only when a run is rebuilt).
        if (!level.isClientSide && hostedCount > 0 && !hostedElectrics().isEmpty())
            io.github.soundgoodizerfan.feedback.core.electric.ElectricPropagator.requeue(level, worldPosition);
        int lit = light();
        boolean relit = lit != light;
        light = lit;
        if (filled == 0) {
            level.removeBlock(worldPosition, false);
            return;
        }
        // Never zero: Sable weighs a state only if its collision shape is non-empty (VoxelNeighborhoodState.isSolid),
        // so a fully cleared mask would give the cell no mass at all. The exact voxel collider decides what collides.
        int mask = octants(filled) & ~clear;
        BlockState want = MicroCellBlock.stateFor(mask != 0 ? mask : octants(filled), kpg());
        // The same block with another state keeps this entity.
        if (level.getBlockState(worldPosition) != want)
            level.setBlock(worldPosition, want, Block.UPDATE_ALL);
        // After the state: Sable has just written the state's octant collider here; this replaces it.
        applyCollider();
        if (relit)
            level.getLightEngine().checkBlock(worldPosition);
        setChanged();
        level.sendBlockUpdated(worldPosition, want, want, Block.UPDATE_CLIENTS);
    }

    // --- rotation ------------------------------------------------------------------------------

    @Override
    public void onLoad() {
        super.onLoad();
        gone.clear();
        rotorAdded = false;
        if (level != null && !level.isClientSide && !rotationMembers().isEmpty())
            RotationPropagator.queue(level, worldPosition);
        if (level != null && !level.isClientSide && !hostedElectrics().isEmpty())
            io.github.soundgoodizerfan.feedback.core.electric.ElectricPropagator.requeue(level, worldPosition);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        unloaded = true;
        springEnds.values().forEach(io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd::unload);
        // The machines hear it too, so a node among them treats the removal that follows as an unload, not a break.
        for (var be : hosted)
            if (be != null)
                be.onChunkUnloaded();
    }

    /** As {@link io.github.soundgoodizerfan.feedback.core.rotation.RotationNode#setRemoved}: an unload leaves the runs without a rebuild. */
    @Override
    public void setRemoved() {
        for (Joint joint : bearings.values())
            joint.letGo();
        boolean snapped = !unloaded && !io.github.soundgoodizerfan.feedback.machine.bearing.BlockMoves.active() && level instanceof net.minecraft.server.level.ServerLevel;
        for (var end : springEnds.values()) {
            // Broken: the spring falls. Unloaded or moved into a body (the new cell reads the same ends back): it stays.
            var spring = snapped ? end.unfit() : net.minecraft.world.item.ItemStack.EMPTY;
            end.unload();
            if (!spring.isEmpty())
                Block.popResource(level, worldPosition, spring);
        }
        // Broken, not unloaded and not moved into a body (which makes the cell anew with its machines): the machines drop as items.
        boolean broken = !unloaded && !io.github.soundgoodizerfan.feedback.machine.bearing.BlockMoves.active() && level instanceof net.minecraft.server.level.ServerLevel;
        for (int i = 0; i < VOXELS; i++)
            if (hosted[i] != null) {
                if (unloaded) {
                    // Kept in place: the chunk is saved with its machines and they are loaded back with it.
                    var standIn = hostedRotors[i];
                    if (standIn != null && standIn.getNetwork() != null) {
                        standIn.getNetwork().remove(standIn);
                        standIn.setNetwork(null);
                    }
                    hosted[i].setRemoved();
                    continue;
                }
                var item = releaseHosted(i);
                if (broken && !item.isEmpty())
                    Block.popResource(level, worldPosition, item);
            }
        if (level != null && !level.isClientSide) {
            if (!unloaded)
                RotationPropagator.onRemoved(level, rotors());
            else
                for (MicroRotor rotor : rotors())
                    if (rotor.getNetwork() != null)
                        rotor.getNetwork().remove(rotor);
        }
        super.setRemoved();
    }

    private int light = -1;

    /** The highest light level of the voxels' blocks, 0 to 15. */
    public int light() {
        int lit = 0;
        for (BlockState v : voxels)
            if (v != null)
                lit = Math.max(lit, v.getLightEmission());
        return lit;
    }

    /** The wedge voxels: their colliders are the steps of the ramp, not a cube. */
    public long wedgeBits() {
        long bits = 0;
        for (int i = 0; i < VOXELS; i++)
            if (voxels[i] != null && MicroWedgeBlock.is(voxels[i]))
                bits |= 1L << i;
        return bits;
    }

    /** The step boxes of every wedge voxel, in blocks of this cell. */
    List<double[]> wedgeBoxes() {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < VOXELS; i++) {
            BlockState v = voxels[i];
            if (v == null || !MicroWedgeBlock.is(v))
                continue;
            double ox = (i & 3) * 0.25, oy = (i >> 2 & 3) * 0.25, oz = (i >> 4) * 0.25;
            // The steps in voxel sixteenths (0 to 4) become blocks of the cell: a sixteenth is 1/16.
            for (int[] b : MicroWedgeBlock.steps(v.getValue(MicroWedgeBlock.FACING), v.getValue(MicroWedgeBlock.HALF), MicroWedgeBlock.STEPS))
                out.add(new double[]{ox + b[0] / 16.0, oy + b[1] / 16.0, oz + b[2] / 16.0, ox + b[3] / 16.0, oy + b[4] / 16.0, oz + b[5] / 16.0});
        }
        return out;
    }

    /** Writes this cell's voxel collider into Sable's scene (MicroColliders); server only. */
    public void applyCollider() {
        colliderDue = false;
        if (level instanceof ServerLevel server && filled != 0)
            MicroColliders.apply(server, worldPosition, getBlockState(), filled & ~hinge & ~wedgeBits(), wedgeBoxes());
    }

    /** Sets the voxels left out of the voxel collider (see {@link #hinge}). */
    public void setHinge(long voxels) {
        if (hinge == voxels)
            return;
        hinge = voxels;
        setChanged();
        applyCollider();
    }

    public long hinge() {
        return hinge;
    }

    public int clear() {
        return clear;
    }

    /** Sets the octants left out of the physics collider (see {@link #clear}) and updates the state. */
    public void setClear(int octants) {
        if (clear == octants)
            return;
        clear = octants;
        commit();
    }

    /** True if a micro bearing here holds a body. */
    /** A Lift carried this cell by {@code delta} blocks: every joint it holds follows. */
    public void moved(BlockPos delta) {
        for (Joint joint : bearings.values())
            joint.shift(delta);
    }

    /**
     * Blocks moved ({@code moves}, old position to new; this cell among them, now at {@code worldPosition}): each belt's far end follows if it
     * moved too, and a pulley block that did not is told this cell's new address.
     */
    public void retarget(java.util.Map<BlockPos, BlockPos> moves) {
        for (var e : belts.int2ObjectEntrySet()) {
            MicroBelts.End far = e.getValue();
            BlockPos moved = moves.get(far.pos());
            if (moved != null)
                e.setValue(new MicroBelts.End(moved, far.index()));
            else if (far.index() == -1 && level != null && level.isLoaded(far.pos())
                    && level.getBlockEntity(far.pos()) instanceof io.github.soundgoodizerfan.feedback.machine.pulley.PulleyBlockEntity block
                    && block.getBeltVoxel() == e.getIntKey())
                block.followedTo(worldPosition);
        }
        setChanged();
    }

    /** The block pulley at the far end of voxel {@code index}'s belt moved to {@code pos}. */
    public void farMovedTo(int index, BlockPos pos) {
        MicroBelts.End far = belts.get(index);
        if (far != null) {
            belts.put(index, new MicroBelts.End(pos, far.index()));
            syncSpin();
        }
    }

    public boolean holdsBearing() {
        return !bearings.isEmpty();
    }

    /** The bearings this cell holds, by voxel index: kept across a re-made cell (MicroBearings). */
    public Int2ObjectOpenHashMap<Joint> bearings() {
        return bearings;
    }

    /** The hold of the micro bearing in voxel {@code index}, or null if it has no body. */
    @Nullable
    public Joint bearing(int index) {
        return bearings.get(index);
    }

    /** Voxel {@code index}, a micro bearing, now holds {@code joint} (null: none). */
    public void setBearing(int index, @Nullable Joint joint) {
        if (joint == null)
            bearings.remove(index);
        else
            bearings.put(index, joint);
        setChanged();
    }

    /** The centre of voxel {@code index}'s face toward {@code f}, in this cell's level: a micro bearing's hinge. */
    public Vector3d faceCentre(int index, Direction f) {
        return new Vector3d(worldPosition.getX() + ((index & 3) + 0.5 + 0.5 * f.getStepX()) / N,
                worldPosition.getY() + ((index >> 2 & 3) + 0.5 + 0.5 * f.getStepY()) / N,
                worldPosition.getZ() + ((index >> 4) + 0.5 + 0.5 * f.getStepZ()) / N);
    }

    /** Drives the micro bearings that hold a body; nothing for a cell without one. */
    public static void tickServer(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, MicroCellBlockEntity cell) {
        // Staggered, so a build's cells do not all refresh on one tick.
        if (cell.colliderDue || (level.getGameTime() + pos.hashCode()) % MicroColliders.REFRESH == 0)
            cell.applyCollider();
        if (!level.isClientSide && (level.getGameTime() + pos.hashCode()) % 20 == 0)
            for (int i = 0; i < VOXELS; i++)
                if (!BigWheel.drives(cell, i))
                    cell.wheels.remove(i);
                else if (!cell.wheels.containsKey(i))
                    cell.wheels.put(i, new BigWheel(cell, i));
        if (cell.flywheels != 0 && !level.isClientSide)
            cell.strainFlywheels();
        if (!cell.springEnds.isEmpty())
            for (var e : cell.springEnds.int2ObjectEntrySet()) {
                e.getValue().tick();
                // A drive shaft's rod (not a coil spring) carries rotation between the two voxels.
                if (level instanceof net.minecraft.server.level.ServerLevel server && !e.getValue().spring().isEmpty()
                        && io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.isShaft(e.getValue().spring()))
                    io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.tickMicro(server, cell, e.getIntKey(), e.getValue());
            }
        if (cell.pulleys != 0 && !cell.belts.isEmpty() && !level.isClientSide)
            for (int i : cell.belts.keySet().toIntArray())
                MicroBelts.step(level, cell, i);
        if (cell.diffs != 0 && !level.isClientSide)
            for (long m = cell.diffs; m != 0; m &= m - 1) {
                int i = Long.numberOfTrailingZeros(m);
                if (cell.rotors[i] != null && cell.voxels[i] != null)
                    cell.shares[i] = io.github.soundgoodizerfan.feedback.machine.differential.DifferentialBlock.step(level, cell.rotors[i], cell.voxels[i], cell.shares[i]);
            }
        if (level instanceof ServerLevel hostedIn && cell.hasHosted())
            cell.tickHosted(hostedIn);
        if (cell.bearings.isEmpty() || !(level instanceof ServerLevel server))
            return;
        boolean rebuild = false;
        for (var it = cell.bearings.int2ObjectEntrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            BlockState voxel = cell.voxels[e.getIntKey()];
            MicroRotor rotor = cell.rotors[e.getIntKey()];
            boolean hinge = e.getValue().kind() == Joint.Kind.HINGE;
            boolean driven = hinge && VoxelNode.role(voxel == null ? cell.get(e.getIntKey()) : voxel) == 0;
            if (voxel == null || (driven && rotor == null) || !(voxel.getBlock() instanceof JointPart) || e.getValue().gone(server)) {
                e.getValue().letGo();
                MicroBearings.unclear(server, e.getValue());
                it.remove();
                rebuild = true;
                continue;
            }
            Direction f = voxel.getValue(RotaryBearingBlock.FACING);
            rebuild |= e.getValue().tick(server, pos, cell.faceCentre(e.getIntKey(), f), f,
                    driven ? rotor.getRpm().value() : cell.levels[e.getIntKey()]);
            e.getValue().setBrake(cell.brakes[e.getIntKey()]);
            if (driven && rotor.getNetwork() != null) {
                float road = e.getValue().takeRoadSu(f.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1, 1);
                if (road != 0)
                    rotor.getNetwork().driveExternally(new io.github.soundgoodizerfan.feedback.core.unit.Su(road),
                            new io.github.soundgoodizerfan.feedback.core.unit.Drag(0f), new io.github.soundgoodizerfan.feedback.core.unit.Inertia(0f));
            }
        }
        if (rebuild) {
            cell.setChanged();
            RotationPropagator.rebuildFrom(server, pos);
        }
    }

    /**
     * Rim strain, as {@code ShaftBlockEntity} has it: past the rim speed a flywheel's condition falls, to the
     * floor and never to a burst. A voxel's rim is a quarter of the radius, so it holds {@link #N} times the speed.
     */
    private void strainFlywheels() {
        var iron = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials().get(io.github.soundgoodizerfan.feedback.Feedback.id("cast_iron"));
        if (iron == null)
            return;
        float rim = io.github.soundgoodizerfan.feedback.machine.shaft.ShaftBlockEntity.rimLimitRpm(iron).value() * N;
        for (long m = flywheels; m != 0; m &= m - 1) {
            MicroRotor rotor = rotors[Long.numberOfTrailingZeros(m)];
            if (rotor == null)
                continue;
            float over = Math.abs(rotor.liveRpm()) / rim - 1f;
            if (over > 0f && rotor.condition() > io.github.soundgoodizerfan.feedback.core.FTuning.FLYWHEEL_CONDITION_FLOOR) {
                rotor.setCondition(Math.max(io.github.soundgoodizerfan.feedback.core.FTuning.FLYWHEEL_CONDITION_FLOOR,
                        rotor.condition() - io.github.soundgoodizerfan.feedback.core.FTuning.FLYWHEEL_WEAR_PER_OVER * over));
                // The run weighs less now: tell it, or its inertia is stale until it is next rebuilt.
                if (rotor.getNetwork() != null)
                    rotor.getNetwork().recalculate();
                setChanged();
            }
        }
    }

    /** A rotor's speed moved or its run was rebuilt: the clients hear the cell again. */
    void syncSpin() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // --- shape ---------------------------------------------------------------------------------

    boolean hasShape() {
        return filled != 0;
    }

    /** The filled voxels as boxes, in the cell's own space: what players walk into and see outlined. */
    VoxelShape shape() {
        long parts = 0;
        for (int i = 0; i < VOXELS; i++)
            if (welds[i] < 0)
                parts |= 1L << i;
        VoxelShape out = shape;
        if (out == null) {
            out = merge(filled & ~wedgeBits() & ~parts);
            for (double[] b : wedgeBoxes())
                out = Shapes.or(out, Shapes.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        }
        // A full-size part (BigParts) is hit where its model is, not over its whole 64 voxels. Its corner is found through the
        // neighbouring cells, which may not be loaded yet, so a cell holding one is not cached.
        shape = parts == 0 ? out : null;
        while (parts != 0) {
            int first = Long.numberOfTrailingZeros(parts);
            long own = 0;
            for (int i = first; i < VOXELS; i++)
                if (welds[i] == welds[first])
                    own |= 1L << i;
            parts &= ~own;
            var min = BigParts.min(level, BigParts.voxel(worldPosition, first));
            VoxelShape whole = voxels[first].getShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                    .move(min.getX() / 4.0 - worldPosition.getX(), min.getY() / 4.0 - worldPosition.getY(), min.getZ() / 4.0 - worldPosition.getZ());
            out = Shapes.or(out, Shapes.join(whole, merge(own), net.minecraft.world.phys.shapes.BooleanOp.AND));
        }
        return out;
    }

    /** Greedy-merges voxels into boxes: runs along x, widened along z, stacked along y. */
    static VoxelShape merge(long in) {
        long on = in;
        List<VoxelShape> boxes = new ArrayList<>();
        for (int y = 0; y < N; y++)
            for (int z = 0; z < N; z++)
                for (int x = 0; x < N; x++) {
                    if ((on >>> index(x, y, z) & 1) == 0)
                        continue;
                    int x1 = x;
                    while (x1 + 1 < N && (on >>> index(x1 + 1, y, z) & 1) != 0)
                        x1++;
                    int z1 = z;
                    while (z1 + 1 < N && run(on, x, x1, y, z1 + 1))
                        z1++;
                    int y1 = y;
                    while (y1 + 1 < N && slab(on, x, x1, y1 + 1, z, z1))
                        y1++;
                    for (int yy = y; yy <= y1; yy++)
                        for (int zz = z; zz <= z1; zz++)
                            for (int xx = x; xx <= x1; xx++)
                                on &= ~(1L << index(xx, yy, zz));
                    // Block.box is in sixteenths: a voxel is four of them.
                    boxes.add(Block.box(x * 4, y * 4, z * 4, (x1 + 1) * 4, (y1 + 1) * 4, (z1 + 1) * 4));
                }
        if (boxes.isEmpty())
            return Shapes.empty();
        return Shapes.or(boxes.get(0), boxes.subList(1, boxes.size()).toArray(VoxelShape[]::new));
    }

    private static boolean run(long on, int x0, int x1, int y, int z) {
        for (int x = x0; x <= x1; x++)
            if ((on >>> index(x, y, z) & 1) == 0)
                return false;
        return true;
    }

    private static boolean slab(long on, int x0, int x1, int y, int z0, int z1) {
        for (int z = z0; z <= z1; z++)
            if (!run(on, x0, x1, y, z))
                return false;
        return true;
    }

    /**
     * The filled voxel a ray hit at {@code at} (a world position) on side {@code face} of the cell's
     * shape, or -1 if the cell is empty: the point nudged a hair back into the solid, else, if a
     * rounding error left it outside, the filled voxel nearest it.
     */
    public int pick(Vec3 at, Direction face) {
        double lx = (at.x - worldPosition.getX()) * N - face.getStepX() * 1e-3;
        double ly = (at.y - worldPosition.getY()) * N - face.getStepY() * 1e-3;
        double lz = (at.z - worldPosition.getZ()) * N - face.getStepZ() * 1e-3;
        int i = index(Mth.clamp((int) Math.floor(lx), 0, N - 1), Mth.clamp((int) Math.floor(ly), 0, N - 1),
                Mth.clamp((int) Math.floor(lz), 0, N - 1));
        if ((filled >>> i & 1) != 0)
            return i;
        int best = -1;
        double bestD = Double.MAX_VALUE;
        for (int j = 0; j < VOXELS; j++) {
            if ((filled >>> j & 1) == 0)
                continue;
            double dx = Math.max(Math.max((j & 3) - lx, lx - ((j & 3) + 1)), 0);
            double dy = Math.max(Math.max((j >> 2 & 3) - ly, ly - ((j >> 2 & 3) + 1)), 0);
            double dz = Math.max(Math.max((j >> 4) - lz, lz - ((j >> 4) + 1)), 0);
            double d = dx * dx + dy * dy + dz * dz;
            if (d < bestD) {
                best = j;
                bestD = d;
            }
        }
        return best;
    }

    // --- save and sync -------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        List<BlockState> kinds = new ArrayList<>();
        ListTag palette = new ListTag();
        // 0 is empty, n is palette entry n - 1; at most 64 kinds, so a byte holds it.
        byte[] ids = new byte[VOXELS];
        for (int i = 0; i < VOXELS; i++) {
            if (voxels[i] == null)
                continue;
            int kind = kinds.indexOf(voxels[i]);
            if (kind < 0) {
                kind = kinds.size();
                kinds.add(voxels[i]);
                palette.add(NbtUtils.writeBlockState(voxels[i]));
            }
            ids[i] = (byte) (kind + 1);
        }
        tag.put("Palette", palette);
        tag.putByteArray("Voxels", ids);
        ListTag spin = new ListTag();
        for (MicroRotor rotor : rotors())
            if (rotor.liveRpm() != 0 || rotor.livePhase() != 0) {
                CompoundTag one = new CompoundTag();
                one.putByte("I", (byte) rotor.index());
                one.putFloat("Rpm", rotor.liveRpm());
                one.putFloat("Phase", rotor.livePhase());
                spin.add(one);
            }
        tag.put("Spin", spin);
        ListTag worn = new ListTag();
        for (MicroRotor rotor : rotors())
            if (rotor.condition() < 1f) {
                CompoundTag one = new CompoundTag();
                one.putByte("I", (byte) rotor.index());
                one.putFloat("C", rotor.condition());
                worn.add(one);
            }
        tag.put("Worn", worn);
        ListTag strapped = new ListTag();
        for (var e : belts.int2ObjectEntrySet()) {
            CompoundTag one = new CompoundTag();
            one.putByte("I", (byte) e.getIntKey());
            one.putLong("P", e.getValue().pos().asLong());
            one.putInt("J", e.getValue().index());
            one.putFloat("C", beltCondition(e.getIntKey()));
            strapped.add(one);
        }
        tag.put("Belts", strapped);
        ListTag skinned = new ListTag();
        for (int i = 0; i < VOXELS; i++)
            if (skins[i] != null) {
                CompoundTag one = new CompoundTag();
                one.putByte("I", (byte) i);
                one.put("S", NbtUtils.writeBlockState(skins[i]));
                skinned.add(one);
            }
        tag.put("Skins", skinned);
        tag.putIntArray("Welds", welds.clone());
        tag.putLongArray("Order", orders.clone());
        ListTag springs = new ListTag();
        for (var e : springEnds.int2ObjectEntrySet()) {
            CompoundTag one = new CompoundTag();
            one.putByte("I", (byte) e.getIntKey());
            e.getValue().save(one, registries);
            springs.add(one);
        }
        tag.put("Springs", springs);
        ListTag machines = new ListTag();
        for (int i = 0; i < VOXELS; i++)
            if (hosted[i] != null && hostedItems[i] != null && !hostedItems[i].isEmpty()) {
                CompoundTag one = new CompoundTag();
                one.putByte("I", (byte) i);
                // The update tag carries what the machine itself would sync in the world; the save carries all of it.
                one.putBoolean("Sync", syncing);
                one.put("Be", syncing ? hosted[i].getUpdateTag(registries) : hosted[i].saveWithFullMetadata(registries));
                one.put("Item", hostedItems[i].save(registries));
                machines.add(one);
            }
        tag.put("Machines", machines);
        ListTag held = new ListTag();
        for (var e : bearings.int2ObjectEntrySet()) {
            CompoundTag one = e.getValue().save();
            one.putByte("I", (byte) e.getIntKey());
            held.add(one);
        }
        tag.put("Bearings", held);
        tag.putInt("Clear", clear);
        tag.putLong("Hinge", hinge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ListTag palette = tag.getList("Palette", Tag.TAG_COMPOUND);
        BlockState[] kinds = new BlockState[palette.size()];
        for (int i = 0; i < kinds.length; i++)
            kinds[i] = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), palette.getCompound(i));
        byte[] ids = tag.getByteArray("Voxels");
        // The machines already here are kept for the machines this load reads back, and out of the voxel loop's way: a voxel set while one
        // stands would release it. A machine whose voxel, state and item are unchanged is updated in place, so its animation runs on.
        var kept = hosted.clone();
        var keptItems = hostedItems.clone();
        Arrays.fill(hosted, null);
        Arrays.fill(hostedItems, null);
        Arrays.fill(hostedRotors, null);
        hostedCount = 0;
        // A load is the cell as it stands: its belts are read back below, and the far ends are not touched.
        belts.clear();
        Arrays.fill(beltWear, 0);
        Arrays.fill(voxels, null);
        Arrays.fill(skins, null);
        flywheels = 0;
        diffs = 0;
        pulleys = 0;
        filled = 0;
        // A block that no longer exists reads back as air, and a voxel of air is no voxel.
        for (int i = 0; i < Math.min(ids.length, VOXELS); i++) {
            int kind = ids[i] - 1;
            if (kind >= 0 && kind < kinds.length && !kinds[kind].isAir())
                set(i, kinds[kind]);
        }
        shape = null;
        // A load is the cell as it stands, not an edit: nothing for the propagator to undo.
        gone.clear();
        bearings.clear();
        clear = tag.getInt("Clear");
        hinge = tag.getLong("Hinge");
        colliderDue = true;
        ListTag held = tag.getList("Bearings", Tag.TAG_COMPOUND);
        for (int k = 0; k < held.size(); k++) {
            Joint joint = Joint.load(held.getCompound(k));
            if (joint != null)
                bearings.put(held.getCompound(k).getByte("I") & (VOXELS - 1), joint);
        }
        ListTag skinned = tag.getList("Skins", Tag.TAG_COMPOUND);
        for (int k = 0; k < skinned.size(); k++) {
            BlockState skin = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), skinned.getCompound(k).getCompound("S"));
            if (!skin.isAir())
                setSkin(skinned.getCompound(k).getByte("I") & (VOXELS - 1), skin);
        }
        int[] welded = tag.getIntArray("Welds");
        for (int i = 0; i < VOXELS; i++)
            setWeld(i, i < welded.length ? welded[i] : 0);
        long[] stamped = tag.getLongArray("Order");
        for (int i = 0; i < VOXELS; i++)
            setOrder(i, i < stamped.length ? stamped[i] : 0);
        springEnds.values().forEach(io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd::unload);
        springEnds.clear();
        ListTag springs = tag.getList("Springs", Tag.TAG_COMPOUND);
        for (int k = 0; k < springs.size(); k++) {
            CompoundTag one = springs.getCompound(k);
            int key = one.getByte("I") & 127;
            if (voxels[key & (VOXELS - 1)] != null)
                springEnd(key, true).load(one, registries);
        }
        ListTag machines = tag.getList("Machines", Tag.TAG_COMPOUND);
        for (int k = 0; k < machines.size(); k++) {
            CompoundTag one = machines.getCompound(k);
            int i = one.getByte("I") & (VOXELS - 1);
            if (voxels[i] == null)
                continue;
            var item = net.minecraft.world.item.ItemStack.parse(registries, one.get("Item")).orElse(net.minecraft.world.item.ItemStack.EMPTY);
            if (item.isEmpty())
                continue;
            net.minecraft.world.level.block.entity.BlockEntity be;
            if (one.getBoolean("Sync")) {
                // A sync tag has no block entity id: the machine is the one standing here, or made again from its item.
                if (kept[i] != null && kept[i].getBlockState() == voxels[i] && net.minecraft.world.item.ItemStack.matches(keptItems[i], item)) {
                    be = kept[i];
                    kept[i] = null;
                } else
                    be = level == null ? null : FineHosts.make(level, worldPosition, voxels[i], item);
                if (be != null)
                    be.handleUpdateTag(one.getCompound("Be"), registries);
            } else {
                be = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(worldPosition, voxels[i], one.getCompound("Be"), registries);
                if (be != null && level != null)
                    be.setLevel(level);
            }
            if (be == null)
                continue;
            hosted[i] = be;
            hostedItems[i] = item;
            hostedCount++;
            if (be instanceof io.github.soundgoodizerfan.feedback.core.rotation.RotationNode node)
                hostedRotors[i] = new HostedRotor(this, i, node);
        }
        for (var left : kept)
            if (left != null)
                left.setRemoved();
        ListTag strapped = tag.getList("Belts", Tag.TAG_COMPOUND);
        for (int k = 0; k < strapped.size(); k++) {
            CompoundTag one = strapped.getCompound(k);
            int i = one.getByte("I") & (VOXELS - 1);
            belts.put(i, new MicroBelts.End(BlockPos.of(one.getLong("P")), one.getInt("J")));
            beltWear[i] = one.getFloat("C");
        }
        ListTag worn = tag.getList("Worn", Tag.TAG_COMPOUND);
        for (int k = 0; k < worn.size(); k++) {
            MicroRotor rotor = rotors[worn.getCompound(k).getByte("I") & (VOXELS - 1)];
            if (rotor != null)
                rotor.setCondition(worn.getCompound(k).getFloat("C"));
        }
        ListTag spin = tag.getList("Spin", Tag.TAG_COMPOUND);
        for (int k = 0; k < spin.size(); k++) {
            CompoundTag one = spin.getCompound(k);
            MicroRotor rotor = rotors[one.getByte("I") & (VOXELS - 1)];
            if (rotor != null)
                rotor.load(one.getFloat("Rpm"), one.getFloat("Phase"));
        }
    }

    /** True while the update tag is written: each machine sends its own sync tag in place of its full save. */
    private boolean syncing;

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        syncing = true;
        try {
            return saveWithoutMetadata(registries);
        } finally {
            syncing = false;
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

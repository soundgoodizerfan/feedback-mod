// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.driveshaft;

import io.github.soundgoodizerfan.feedback.core.rotation.Rotatable;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNetworks;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPropagator;
import io.github.soundgoodizerfan.feedback.machine.bearing.Joint;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;
import io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What a drive shaft does, for a Drive Joint block and for a Drive Joint voxel alike: the owner end (the one clicked first, which
 * holds the rod) publishes a {@link RotationNetworks.Link} to the far end, 1:1 with the sign the two shafts' directions give, and
 * the rod comes off when it is stretched past {@link #LIMIT}. Rotation only: it never pulls on either body.
 */
public final class DriveShafts {

    /** Longest a rod is fitted, anchor to anchor, in blocks; and how far a fitted one may be stretched before it comes off. */
    public static final double REACH = 8, LIMIT = 10;

    /** Who owns a micro voxel's link in {@link RotationNetworks}: the cell and the voxel. */
    public record MicroOwner(BlockPos cell, int index) {
    }

    /** The link an owner end has published now. */
    public static final class Published {
        private RotationNetworks.Link link;
    }

    private static final Map<SpringEnd, Published> MICRO = Collections.synchronizedMap(new WeakHashMap<>());

    private DriveShafts() {
    }

    /** A rod end resolved to the member it turns: the block, or a voxel of the cell at that position. */
    private record Ref(BlockPos pos, int index, BlockState state) {
    }

    @Nullable
    private static Ref ref(SpringEnd.Host host) {
        if (host instanceof net.minecraft.world.level.block.entity.BlockEntity be && host instanceof RodEnd)
            return new Ref(be.getBlockPos(), -1, be.getBlockState());
        if (host instanceof MicroCellBlockEntity.SpringHost voxel) {
            BlockState state = voxel.cell().get(voxel.index());
            return state != null && takesRod(state.getBlock()) ? new Ref(voxel.cell().getBlockPos(), voxel.index(), state) : null;
        }
        return null;
    }

    /** How many drive shafts one joint or hub carries. */
    public static final int SLOTS = 2;

    /** A block entity a drive shaft can end in. */
    public interface RodEnd extends SpringEnd.Host {
        Ends ends();
    }

    /** A drive shaft is fitted with the ordinary Shaft. */
    public static boolean isShaft(net.minecraft.world.item.ItemStack stack) {
        return stack.is(io.github.soundgoodizerfan.feedback.registry.FItems.SHAFT.get());
    }

    /** A block entity's ends, and the link each one publishes. */
    public static final class Ends {
        private final SpringEnd[] ends = new SpringEnd[SLOTS];
        private final Published[] published = new Published[SLOTS];

        public Ends(SpringEnd.Host host) {
            for (int s = 0; s < SLOTS; s++) {
                ends[s] = new SpringEnd(host);
                published[s] = new Published();
            }
        }

        public SpringEnd get(int slot) {
            return ends[slot];
        }

        @Nullable
        public SpringEnd free() {
            for (SpringEnd end : ends)
                if (end.free())
                    return end;
            return null;
        }

        public void tickClient() {
            for (SpringEnd end : ends)
                end.tick();
        }

        public void tickServer(ServerLevel server, BlockPos pos) {
            for (int s = 0; s < SLOTS; s++) {
                ends[s].tick();
                DriveShafts.tick(server, ends[s], new MicroOwner(pos, -1 - s), published[s]);
            }
        }

        /** The block is gone or unloading: the links go, rebuilding only when it was broken or carried off. */
        public void remove(@Nullable Level level, BlockPos pos, boolean rebuild) {
            for (int s = 0; s < SLOTS; s++) {
                if (level != null && !level.isClientSide)
                    withdraw(level, new MicroOwner(pos, -1 - s), published[s], rebuild);
                ends[s].unload();
            }
        }

        public void save(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            for (int s = 0; s < SLOTS; s++) {
                var one = new net.minecraft.nbt.CompoundTag();
                ends[s].save(one, registries);
                tag.put("End" + s, one);
            }
        }

        public void load(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            for (int s = 0; s < SLOTS; s++)
                if (tag.contains("End" + s))
                    ends[s].load(tag.getCompound("End" + s), registries);
        }
    }

    /** Takes one drive shaft back from the joint at {@code pos} (voxel {@code index}, or -1 for the block); false if it holds none. */
    public static boolean takeBack(net.minecraft.world.entity.player.Player player, Level level, BlockPos pos, int index) {
        var be = level.getBlockEntity(pos);
        for (int s = SLOTS - 1; s >= 0; s--) {
            SpringEnd end = index < 0 ? be instanceof RodEnd rod ? rod.ends().get(s) : null
                    : be instanceof MicroCellBlockEntity cell ? cell.springEnd(index + MicroCellBlockEntity.VOXELS * s, false) : null;
            if (end == null || end.free() || !end.spring().isEmpty() && !isShaft(end.spring()))
                continue;
            if (!level.isClientSide) {
                var back = end.unfit();
                if (!back.isEmpty() && !player.isCreative() && !player.getInventory().add(back))
                    player.drop(back, false);
            }
            return true;
        }
        return false;
    }

    /** Broken by hand: every drive shaft on the block falls from there. */
    public static void drop(Level level, BlockPos pos, net.minecraft.world.entity.player.Player player) {
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof RodEnd rod))
            return;
        for (int s = 0; s < SLOTS; s++)
            if (!rod.ends().get(s).free()) {
                var back = rod.ends().get(s).unfit();
                if (!back.isEmpty() && !player.isCreative())
                    Block.popResource(level, pos, back);
            }
    }

    /** The blocks a rod goes on, as a block or a voxel: a Drive Joint, and a Tire Hub, which needs none of its own. */
    public static boolean takesRod(Block block) {
        return block instanceof DriveJointBlock || block instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.TireHubBlock;
    }

    /** The first end a player picked: the block there (index -1), or that voxel of the cell. */
    private record Pick(net.minecraft.core.GlobalPos at, int index) {
    }

    private static final Map<java.util.UUID, Pick> PENDING = new java.util.HashMap<>();

    /** A free end of the joint there, or null. */
    @Nullable
    private static SpringEnd freeEnd(Level level, BlockPos pos, int index) {
        var be = level.getBlockEntity(pos);
        if (index < 0)
            return be instanceof RodEnd rod ? rod.ends().free() : null;
        if (be instanceof MicroCellBlockEntity cell && cell.get(index) != null && takesRod(cell.get(index).getBlock()))
            for (int s = 0; s < SLOTS; s++) {
                SpringEnd end = cell.springEnd(index + MicroCellBlockEntity.VOXELS * s, true);
                if (end.free())
                    return end;
            }
        return null;
    }

    /** A Shaft used on one joint and then another fits a drive shaft between them; an empty hand takes one back. */
    public static void use(net.minecraft.world.entity.player.Player player, Level level, BlockPos pos, int index, net.minecraft.world.item.ItemStack rod) {
        String result = pick((ServerLevel) level, player, pos, index, rod);
        if (result != null)
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.drive_shaft." + result), true);
    }

    private static String pick(ServerLevel level, net.minecraft.world.entity.player.Player player, BlockPos pos, int index,
                               net.minecraft.world.item.ItemStack rod) {
        SpringEnd b = freeEnd(level, pos, index);
        if (b == null)
            return "taken";
        Pick first = PENDING.remove(player.getUUID());
        SpringEnd a = first == null || first.at().dimension() != level.dimension() || !level.isLoaded(first.at().pos())
                || first.at().pos().equals(pos) && first.index() == index ? null : freeEnd(level, first.at().pos(), first.index());
        if (a == null) {
            PENDING.put(player.getUUID(), new Pick(net.minecraft.core.GlobalPos.of(level.dimension(), pos), index));
            return "first";
        }
        String problem = problem(level, a, b, REACH);
        if (problem != null)
            return problem;
        a.fit(b, rod, a.worldAnchor(level).distance(b.worldAnchor(level)));
        if (!player.isCreative())
            rod.shrink(1);
        return "fitted";
    }

    /** The positive sense of the end's turn (RPM is read about it) in the world now. */
    private static Vector3d worldAxis(ServerLevel server, Ref end) {
        var axis = ((Rotatable) end.state.getBlock()).getRotationAxis(end.state);
        Vector3d v = new Vector3d(axis == net.minecraft.core.Direction.Axis.X ? 1 : 0, axis == net.minecraft.core.Direction.Axis.Y ? 1 : 0,
                axis == net.minecraft.core.Direction.Axis.Z ? 1 : 0);
        var body = Joint.parentOf(server, end.pos);
        return body == null ? v : body.logicalPose().transformNormal(v);
    }

    /** Why a rod cannot run between {@code a} and {@code b} as they stand ("too_far"), or null if it can. Any straight line will do. */
    public static String problem(ServerLevel server, SpringEnd a, SpringEnd b, double reach) {
        return a.worldAnchor(server).distance(b.worldAnchor(server)) > reach ? "too_far" : null;
    }

    /**
     * Speed of the far end over this one. The rod turns about its own line, so each end's turn counts with or against it by whether
     * its positive sense runs along the rod: 1 when both do or neither does, else -1.
     */
    private static float ratio(ServerLevel server, SpringEnd end, Ref a, SpringEnd far, Ref b) {
        Vector3d rod = far.worldAnchor(server).sub(end.worldAnchor(server));
        return (worldAxis(server, a).dot(rod) < 0 ? -1f : 1f) * (worldAxis(server, b).dot(rod) < 0 ? -1f : 1f);
    }

    /** One game tick of an owner end {@code end}: publish its link, withdraw it, or let the rod come off. {@code owner} keys the link. */
    public static void tick(ServerLevel server, SpringEnd end, Object owner, Published published) {
        SpringEnd far = end.spring().isEmpty() ? null : end.other();
        Ref a = ref(end.host()), b = far == null ? null : ref(far.host());
        if (a == null || b == null || !server.isLoaded(b.pos)) {
            publish(server, owner, published, null);
            return;
        }
        if (problem(server, end, far, LIMIT) != null) {
            publish(server, owner, published, null);
            Block.popResource(server, a.pos, end.unfit());
            server.playSound(null, a.pos, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1f, 0.8f);
            return;
        }
        publish(server, owner, published, new RotationNetworks.Link(a.pos, b.pos, ratio(server, end, a, far, b), a.index, b.index));
    }

    /** The published state of a micro voxel's end, with the link taken back if its cell goes. */
    public static void tickMicro(ServerLevel server, MicroCellBlockEntity cell, int index, SpringEnd end) {
        Published published = MICRO.computeIfAbsent(end, e -> new Published());
        MicroOwner owner = new MicroOwner(cell.getBlockPos(), index);
        end.onUnload(() -> withdraw(server, owner, published, false));
        tick(server, end, owner, published);
    }

    private static void publish(Level level, Object owner, Published published, @Nullable RotationNetworks.Link next) {
        if (java.util.Objects.equals(next, published.link))
            return;
        published.link = next;
        for (BlockPos touched : RotationNetworks.of(level).setLinks(owner, next == null ? List.of() : List.of(next)))
            RotationPropagator.rebuildFrom(level, touched);
    }

    /** Takes the owner's link back. Rebuilds the runs it joined only when told to: not on an unload, which must not load chunks. */
    public static void withdraw(Level level, Object owner, Published published, boolean rebuild) {
        if (published.link == null)
            return;
        published.link = null;
        var touched = RotationNetworks.of(level).setLinks(owner, List.of());
        if (rebuild)
            for (BlockPos pos : touched)
                RotationPropagator.rebuildFrom(level, pos);
    }
}

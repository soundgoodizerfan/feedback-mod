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

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.rotation.MicroRotation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Placing and removing micro-blocks ({@code docs/dev/vehicle.md}): hold
 * a block and use it on a micro cell, and the voxel in front of the face you hit becomes that
 * block; sneak, and the voxel you hit goes, and its block comes back to the hand. A face on the
 * edge of the cell puts the voxel in the next cell, which is made if the block there is air.
 * A survival player pays one block a voxel; a creative one pays nothing.
 *
 * <p>The hook is the right click itself, caught before it reaches the block or the item, and only
 * when it lands on a {@link MicroCellBlock} with a block in hand. A sneak-click with a block in
 * hand never reaches the block's own {@code useItemOn} (vanilla keeps sneaking from using a block
 * while holding an item), so that is the only place removal can be; and every click anywhere
 * else is untouched, so building with blocks is as it was. Both sides take the click, so the
 * client does not predict a whole block where a voxel goes; the server does the work.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MicroPlacer {

    private static final int N = MicroCellBlockEntity.N;

    private MicroPlacer() {
    }

    /**
     * True if {@code stack} is a block that can be a voxel: one that is only a block state, with no
     * block entity, drawn from a model; or a rotation transmission part, which says so by being a
     * {@link MicroRotation} (its network membership is the cell's {@link MicroRotor}, not a block
     * entity). A voxel is a bare state, so a lift, an engine, a machine or a chest cannot be one.
     */
    public static boolean fits(ItemStack stack) {
        if (stack.getItem() instanceof MoteItem)
            return MoteItem.state(stack) != null;
        return FineHosts.hostable(stack);
    }

    /** The voxel (in world voxel coordinates) in front of a face hit at {@code hit}: the point nudged half a voxel out along the normal, then the voxel it falls in. */
    public static BlockPos voxelInFront(Vec3 hit, Direction face) {
        Vec3 p = hit.add(face.getStepX() * 0.5 / N, face.getStepY() * 0.5 / N, face.getStepZ() * 0.5 / N);
        return new BlockPos((int) Math.floor(p.x * N), (int) Math.floor(p.y * N), (int) Math.floor(p.z * N));
    }

    /** The block a held voxel stack is made of: the mote's block, or the block item's own. */
    private static Block blockOf(ItemStack held) {
        BlockState mote = MoteItem.state(held);
        if (FineHosts.isFineWire(held))
            return FineHosts.fineWireState().getBlock();
        return mote != null ? mote.getBlock() : ((BlockItem) held.getItem()).getBlock();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        boolean mote = event.getItemStack().getItem() instanceof MoteItem;
        // A mote goes on any block (the click makes finespace where there is none); every other voxel goes on a cell, or on a block whose
        // neighbour across the clicked face is a cell (a machine there would be blocked as a block, so it goes in as finespace: a hub right against a block).
        boolean onCell = level.getBlockState(event.getPos()).getBlock() instanceof MicroCellBlock;
        boolean besideCell = !onCell && fits(event.getItemStack())
                && level.getBlockState(event.getPos().relative(event.getHitVec().getDirection())).getBlock() instanceof MicroCellBlock;
        // A Shaft clicked on a joint or hub without sneaking is a drive shaft, not a placement: the block clicked takes it.
        if (!event.getEntity().isShiftKeyDown() && io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.isShaft(event.getItemStack())) {
            var clicked = level.getBlockState(event.getPos()).getBlock();
            if (onCell && level.getBlockEntity(event.getPos()) instanceof MicroCellBlockEntity cell) {
                int i = cell.pick(event.getHitVec().getLocation(), event.getHitVec().getDirection());
                clicked = i < 0 || cell.get(i) == null ? clicked : cell.get(i).getBlock();
            }
            if (io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveShafts.takesRod(clicked))
                return;
        }
        // A rotation block (shaft, cog, joint, hub, bearing) on or beside finespace goes full size at the quarter step clicked, among the motes.
        if (!event.getEntity().isSpectator() && event.getItemStack().getItem() instanceof net.minecraft.world.item.BlockItem partItem
                && partItem.getBlock() instanceof io.github.soundgoodizerfan.feedback.core.rotation.MicroRotation
                && (onCell || level.getBlockState(event.getPos().relative(event.getHitVec().getDirection())).getBlock() instanceof MicroCellBlock)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            if (!level.isClientSide)
                BigParts.place(event.getEntity(), event.getItemStack(), event.getHitVec());
            return;
        }
        if (event.getEntity().isSpectator() || !mote && !onCell && !besideCell)
            return;
        // A full-size Bearing on an assembled joint voxel fits it new, before it could be placed as a voxel.
        if (!mote && event.getItemStack().is(io.github.soundgoodizerfan.feedback.registry.FItems.BEARING.get())
                && level.getBlockEntity(event.getPos()) instanceof MicroCellBlockEntity cell) {
            int i = cell.pick(event.getHitVec().getLocation(), event.getHitVec().getDirection());
            var joint = i < 0 ? null : cell.bearing(i);
            if (joint != null) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
                if (!level.isClientSide) {
                    var player = event.getEntity();
                    if (joint.condition() >= 1 && joint.pad() >= 1)
                        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.joint.as_built"), true);
                    else {
                        joint.repair();
                        cell.setChanged();
                        if (!player.isCreative())
                            event.getItemStack().shrink(1);
                        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.joint.repaired"), true);
                    }
                }
                return;
            }
        }
        if (!fits(event.getItemStack()))
            return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (!level.isClientSide)
            use(event.getEntity(), event.getItemStack(), event.getPos(), event.getHitVec());
    }

    /**
     * {@code held}, a block that {@link #fits}, used on micro cell {@code cell} where {@code hit}
     * says: the voxel in front of the face it hit takes the block. Taking one out is mining, with a
     * tool ({@link #onBreakSpeed}), never a sneak-click. False if nothing happened.
     */
    public static boolean use(Player player, ItemStack held, BlockPos cell, BlockHitResult hit) {
        Direction face = hit.getDirection();
        int tx, ty, tz;
        BlockState against = null;
        // A mote goes by the point it hit; so does any voxel item clicked on a block that is not a cell (the cell beside it takes it, see onRightClickBlock).
        if (held.getItem() instanceof MoteItem || !(player.level().getBlockEntity(cell) instanceof MicroCellBlockEntity)) {
            // The voxel in front of the face: the hit point nudged half a voxel out along the normal, then the voxel it falls in
            // (the next cell's, if it falls outside the block). Prior art: Chisels & Bits' placement target, design only.
            BlockPos target = voxelInFront(hit.getLocation(), face);
            tx = target.getX();
            ty = target.getY();
            tz = target.getZ();
            if (player.level().getBlockEntity(cell) instanceof MicroCellBlockEntity clicked) {
                int v = clicked.pick(hit.getLocation(), face);
                against = v < 0 ? null : clicked.get(v);
            }
        } else {
            if (!(player.level().getBlockEntity(cell) instanceof MicroCellBlockEntity be))
                return false;
            int hitVoxel = be.pick(hit.getLocation(), face);
            if (hitVoxel < 0)
                return false;
            int vx = cell.getX() * N + (hitVoxel & 3), vy = cell.getY() * N + (hitVoxel >> 2 & 3), vz = cell.getZ() * N + (hitVoxel >> 4);
            tx = vx + face.getStepX();
            ty = vy + face.getStepY();
            tz = vz + face.getStepZ();
            against = be.get(hitVoxel);
        }
        // A Micro Core in the other hand sets how the block in this one goes: a line, a box, mirrored, or as a wedge of it.
        ItemStack other = held == player.getMainHandItem() ? player.getOffhandItem() : player.getMainHandItem();
        BlockState skin = null;
        BlockState voxel;
        if (other.getItem() instanceof MicroCoreItem && MicroTool.mode(other) == MicroTool.Mode.WEDGE && wedgeable(held)) {
            skin = blockOf(held).defaultBlockState();
            voxel = placementState(player, held, hit, against, tx, ty, tz, io.github.soundgoodizerfan.feedback.registry.FBlocks.MICRO_WEDGE.get());
        } else
            voxel = placementState(player, held, hit, against, tx, ty, tz, null);
        if (voxel == null)
            return false;
        if (other.getItem() instanceof MicroCoreItem)
            return useTool(player, held, other, voxel, skin, new BlockPos(tx, ty, tz), face);
        return place(player, held, voxel, tx, ty, tz, face);
    }

    /**
     * A wrench's quarter turn of the voxel the ray hit, by the block's own rules ({@link io.github.soundgoodizerfan.feedback.item.WrenchItem#turned}).
     * True if the voxel can turn (on the client, only says so); on the server it turns, keeping its skin, its wear and a hosted machine. A joint does not turn.
     */
    public static boolean turn(Level level, MicroCellBlockEntity cell, Vec3 at, Direction face, boolean back) {
        int i = cell.pick(at, face);
        BlockState was = i < 0 ? null : cell.get(i);
        if (was == null || cell.bearing(i) != null || cell.weld(i) < 0)
            return false;
        BlockState turned = io.github.soundgoodizerfan.feedback.item.WrenchItem.turned(was, face, back);
        if (turned == null)
            return false;
        if (level.isClientSide)
            return true;
        var machine = cell.hosted(i);
        if (machine != null) {
            if (!cell.hostedState(machine, turned))
                return false;
            if (level instanceof net.minecraft.server.level.ServerLevel server) {
                io.github.soundgoodizerfan.feedback.core.rotation.RotationPropagator.rebuildFrom(server, cell.getBlockPos());
                io.github.soundgoodizerfan.feedback.core.electric.ElectricPropagator.requeue(server, cell.getBlockPos());
            }
            return true;
        }
        BlockState skin = cell.skin(i);
        MicroRotor rotor = cell.rotor(i);
        float wear = rotor == null ? 1f : rotor.condition();
        int weld = cell.weld(i);
        long order = cell.order(i);
        cell.set(i, turned);
        cell.setWeld(i, weld);
        cell.setOrder(i, order);
        if (skin != null)
            cell.setSkin(i, skin);
        if (cell.rotor(i) != null)
            cell.rotor(i).setCondition(wear);
        cell.commit();
        return true;
    }

    /** Most voxels one line or box may put in a click: a click that could stall the server is refused. */
    private static final int MAX_SPAN = 4096;

    /** A plain whole block can be cut to a wedge of itself; a rotation part, a joint or a wedge already cannot. */
    private static boolean wedgeable(ItemStack held) {
        if (!fits(held))
            return false;
        var block = blockOf(held);
        return !(block instanceof MicroRotation) && !(block instanceof MicroWedgeBlock)
                && block.defaultBlockState().isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    private static boolean useTool(Player player, ItemStack held, ItemStack core, BlockState voxel, @Nullable BlockState skin, BlockPos target, Direction face) {
        var mode = MicroTool.mode(core);
        java.util.Set<BlockPos> span;
        if (mode == MicroTool.Mode.LINE || mode == MicroTool.Mode.BOX) {
            BlockPos corner = MicroTool.corner(core);
            if (corner == null) {
                MicroTool.setCorner(core, target);
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.micro.corner"), true);
                return true;
            }
            MicroTool.setCorner(core, null);
            long size = (long) (Math.abs(target.getX() - corner.getX()) + 1) * (Math.abs(target.getY() - corner.getY()) + 1)
                    * (Math.abs(target.getZ() - corner.getZ()) + 1);
            if (mode == MicroTool.Mode.BOX && size > MAX_SPAN || size > MAX_SPAN * 4L) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.micro.too_big", MAX_SPAN), true);
                return false;
            }
            span = MicroTool.span(mode, corner, target);
        } else
            span = java.util.Set.of(target);
        java.util.Map<BlockPos, BlockState> voxels = new java.util.LinkedHashMap<>();
        for (BlockPos p : span)
            voxels.put(p, voxel);
        boolean any = false;
        for (var e : MicroTool.mirrored(voxels, MicroTool.planes(core)).entrySet())
            any |= place(player, held, e.getValue(), e.getKey().getX(), e.getKey().getY(), e.getKey().getZ(), face, skin);
        return any;
    }

    /**
     * The state {@code held}'s block takes in voxel ({@code tx}, {@code ty}, {@code tz}): its own
     * {@code getStateForPlacement}, asked as if the voxel were a full block at its cell's position --
     * the click point mapped into the voxel's unit cube, the face the one clicked -- so a shaft lies
     * along the face, a log along its axis, a stair by the half clicked. A block that reads its
     * neighbours while placing sees the full-size world around the cell, not the voxels, except a
     * rotation part, which is handed {@code against}, the voxel clicked (a cog takes a micro shaft's
     * axis). Null if the block refuses there.
     */
    @Nullable
    private static BlockState placementState(Player player, ItemStack held, BlockHitResult hit, @Nullable BlockState against,
                                             int tx, int ty, int tz, @Nullable Block as) {
        // A wire voxel is the whole voxel and joins by adjacency: no placement rule, no arms.
        if (FineHosts.isFineWire(held) && as == null)
            return FineHosts.fineWireState();
        BlockPos at = cellOf(tx, ty, tz);
        Vec3 inVoxel = hit.getLocation().scale(N).subtract(tx, ty, tz);
        BlockHitResult asBlock = new BlockHitResult(Vec3.atLowerCornerOf(at).add(inVoxel), hit.getDirection(),
                at.relative(hit.getDirection().getOpposite()), false);
        InteractionHand hand = player.getItemInHand(InteractionHand.OFF_HAND) == held
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        // The clicked position is the cell, whatever stands behind the face (vanilla would take an air
        // block there as the one being replaced).
        BlockPlaceContext context = new BlockPlaceContext(player, hand, held, asBlock) {
            @Override
            public BlockPos getClickedPos() {
                return at;
            }
        };
        Block block = as != null ? as : blockOf(held);
        return block instanceof MicroRotation part ? part.getStateForPlacement(context, against) : block.getStateForPlacement(context);
    }

    /**
     * Puts {@code voxel} at voxel coordinates ({@code vx}, {@code vy}, {@code vz}) on behalf of
     * {@code player}, who pays one of {@code paid} unless creative. False if the player may not
     * build there, the voxel is taken, or the block in its cell is not air.
     */
    public static boolean place(Player player, ItemStack paid, BlockState voxel, int vx, int vy, int vz, Direction face) {
        return place(player, paid, voxel, vx, vy, vz, face, null);
    }

    /** As {@link #place(Player, ItemStack, BlockState, int, int, int, Direction)}; {@code skin}, for a wedge, is the block it is made of and the one paid for. */
    public static boolean place(Player player, ItemStack paid, BlockState voxel, int vx, int vy, int vz, Direction face, @Nullable BlockState skin) {
        Level level = player.level();
        BlockState pay = skin != null ? skin : voxel;
        BlockPos at = cellOf(vx, vy, vz);
        if (!level.mayInteract(player, at) || !player.mayUseItemAt(at, face, paid) || !put(level, vx, vy, vz, voxel))
            return false;
        if (skin != null && level.getBlockEntity(at) instanceof MicroCellBlockEntity cell) {
            cell.setSkin(indexOf(vx, vy, vz), skin);
            cell.commit();
        }
        // A machine is one voxel that is that machine: the cell hosts its block entity, made from the item in hand (and one item pays for it).
        if (FineHosts.hostable(paid) && level.getBlockEntity(at) instanceof MicroCellBlockEntity hostCell) {
            if (!hostCell.host(indexOf(vx, vy, vz), paid)) {
                take(level, vx, vy, vz); // no machine could be made: leave no empty voxel of its state, and keep the item
                return false;
            }
            hostCell.commit();
        }
        SoundType sound = pay.getSoundType();
        level.playSound(null, at, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1f) / 2f, sound.getPitch() * 0.8f);
        level.gameEvent(GameEvent.BLOCK_PLACE, at, GameEvent.Context.of(player, voxel));
        // One item, one voxel: a mote of a block or a part, or the machine itself.
        if (!player.isCreative())
            paid.shrink(1);
        return true;
    }

    /**
     * Mining a micro cell takes out the one voxel the player is looking at, and hands its block over
     * as a placed-and-removed one; the cell stays unless that was its last. A look that misses the
     * cell (the server's ray differs a hair from the client's) takes the voxel nearest its middle,
     * so mining always finishes. False if the cell is not one.
     */
    public static boolean breakLooked(Player player, BlockPos cell) {
        if (!(player.level().getBlockEntity(cell) instanceof MicroCellBlockEntity be))
            return false;
        int voxel = lookedVoxel(player, cell, be);
        if (voxel < 0)
            return false;
        // Playtest 2026-11-02: one click was seen to take two voxels; the tick shows a held repeat from a double break.
        org.slf4j.LoggerFactory.getLogger("feedback.micro").info("[feedback] micro break cell={} voxel={} tick={} creative={}",
                cell, voxel, player.level().getGameTime(), player.isCreative());
        BlockPos at = new BlockPos(cell.getX() * N + (voxel & 3), cell.getY() * N + (voxel >> 2 & 3), cell.getZ() * N + (voxel >> 4));
        // A Micro Core in the other hand shapes the mining as it shapes the placing: a line or box between two clicks, mirrored.
        ItemStack core = player.getOffhandItem().getItem() instanceof MicroCoreItem ? player.getOffhandItem()
                : player.getMainHandItem().getItem() instanceof MicroCoreItem ? player.getMainHandItem() : ItemStack.EMPTY;
        if (core.isEmpty())
            return remove(player, at.getX(), at.getY(), at.getZ());
        return takeWithTool(player, core, at);
    }

    private static boolean takeWithTool(Player player, ItemStack core, BlockPos at) {
        var mode = MicroTool.mode(core);
        java.util.Set<BlockPos> span;
        if (mode == MicroTool.Mode.LINE || mode == MicroTool.Mode.BOX) {
            BlockPos corner = MicroTool.takeCorner(core);
            if (corner == null) {
                MicroTool.setTakeCorner(core, at);
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.micro.corner"), true);
                return true;
            }
            MicroTool.setTakeCorner(core, null);
            long size = (long) (Math.abs(at.getX() - corner.getX()) + 1) * (Math.abs(at.getY() - corner.getY()) + 1)
                    * (Math.abs(at.getZ() - corner.getZ()) + 1);
            if (mode == MicroTool.Mode.BOX && size > MAX_SPAN || size > MAX_SPAN * 4L) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.micro.too_big", MAX_SPAN), true);
                return false;
            }
            if (Math.abs(at.getX() - corner.getX()) > 64 || Math.abs(at.getY() - corner.getY()) > 64 || Math.abs(at.getZ() - corner.getZ()) > 64) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.micro.too_big", MAX_SPAN), true);
                return false;
            }
            span = MicroTool.span(mode, corner, at);
        } else
            span = java.util.Set.of(at);
        java.util.Map<BlockPos, BlockState> voxels = new java.util.LinkedHashMap<>();
        for (BlockPos p : span)
            voxels.put(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        boolean any = false;
        for (BlockPos p : MicroTool.mirrored(voxels, MicroTool.planes(core)).keySet()) {
            // The same rule as mining one: what cannot be broken by hand stays, and a swept voxel needs its tool to give anything.
            BlockPos c = cellOf(p.getX(), p.getY(), p.getZ());
            if (!player.level().isLoaded(c))
                continue;
            if (player.level().getBlockEntity(c) instanceof MicroCellBlockEntity mc) {
                BlockState there = mc.skin(indexOf(p.getX(), p.getY(), p.getZ())) != null ? mc.skin(indexOf(p.getX(), p.getY(), p.getZ()))
                        : mc.get(indexOf(p.getX(), p.getY(), p.getZ()));
                if (there != null && (there.getDestroySpeed(player.level(), c) < 0 || !player.isCreative() && there.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(there)))
                    continue;
            }
            any |= remove(player, p.getX(), p.getY(), p.getZ());
        }
        return any;
    }

    /** The voxel of {@code cell} the player's look is on; failing that, the one nearest its middle; -1 if it is empty. */
    private static int lookedVoxel(Player player, BlockPos cell, MicroCellBlockEntity be) {
        if (player.pick(player.blockInteractionRange() + 1, 1f, false) instanceof BlockHitResult hit && hit.getBlockPos().equals(cell)) {
            int voxel = be.pick(hit.getLocation(), hit.getDirection());
            if (voxel >= 0)
                return voxel;
        }
        return be.pick(net.minecraft.world.phys.Vec3.atCenterOf(cell), Direction.UP);
    }

    /**
     * Mining a micro cell goes by the voxel looked at, not by the cell: that block's hardness, and the
     * tool it wants (a pickaxe for stone), so the right tool is the only way to break a voxel and
     * get its block. The cell block's own hardness is the divisor vanilla uses, so the speed is
     * scaled by the ratio; the cell asks for no tool itself.
     */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!(event.getState().getBlock() instanceof MicroCellBlock) || event.getPosition().isEmpty())
            return;
        Player player = event.getEntity();
        BlockPos cell = event.getPosition().get();
        if (!(player.level().getBlockEntity(cell) instanceof MicroCellBlockEntity be))
            return;
        int index = lookedVoxel(player, cell, be);
        BlockState voxel = index < 0 ? null : be.skin(index) != null ? be.skin(index) : be.get(index);
        if (voxel == null)
            return;
        float theirs = voxel.getDestroySpeed(player.level(), cell);
        if (theirs < 0) {
            event.setNewSpeed(0);
            return;
        }
        float speed = player.getDestroySpeed(voxel);
        // Vanilla divides by 30 with the right tool and 100 without; the cell asks for none, so it is 30.
        if (voxel.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(voxel))
            speed *= 30f / 100f;
        float own = event.getState().getDestroySpeed(player.level(), cell);
        event.setNewSpeed(speed * own / Math.max(theirs, 1e-3f));
    }

    private static boolean remove(Player player, int vx, int vy, int vz) {
        return remove(player, vx, vy, vz, false);
    }

    /** Takes voxel ({@code vx}, {@code vy}, {@code vz}) out as mining does, with no tool asked for its drop (a spell's cut). */
    public static boolean carve(Player player, int vx, int vy, int vz) {
        return remove(player, vx, vy, vz, true);
    }

    private static boolean remove(Player player, int vx, int vy, int vz, boolean anyTool) {
        Level level = player.level();
        BlockPos at = cellOf(vx, vy, vz);
        if (!level.mayInteract(player, at))
            return false;
        if (player instanceof net.minecraft.server.level.ServerPlayer server && BigParts.id(level, new BlockPos(vx, vy, vz)) != 0)
            return BigParts.remove(server, new BlockPos(vx, vy, vz));
        BlockState skin = level.getBlockEntity(at) instanceof MicroCellBlockEntity cell ? cell.skin(indexOf(vx, vy, vz)) : null;
        // A machine comes out as the item it was made from, its figures as built, to the player's hand; nothing else is paid back.
        ItemStack machine = level.getBlockEntity(at) instanceof MicroCellBlockEntity cell ? cell.releaseHosted(indexOf(vx, vy, vz)) : ItemStack.EMPTY;
        BlockState was = take(level, vx, vy, vz);
        if (was == null)
            return false;
        if (!machine.isEmpty()) {
            SoundType machineSound = was.getSoundType();
            level.playSound(null, at, machineSound.getBreakSound(), SoundSource.BLOCKS, (machineSound.getVolume() + 1f) / 2f, machineSound.getPitch() * 0.8f);
            if (!player.isCreative() && !player.getInventory().add(machine))
                player.drop(machine, false);
            return true;
        }
        if (skin != null)
            was = skin;
        if (was.getBlock() instanceof TireHubBlock)
            TireHubBlock.giveBack(player, was);
        SoundType sound = was.getSoundType();
        level.playSound(null, at, sound.getBreakSound(), SoundSource.BLOCKS, (sound.getVolume() + 1f) / 2f, sound.getPitch() * 0.8f);
        level.gameEvent(GameEvent.BLOCK_DESTROY, at, GameEvent.Context.of(player, was));
        // A voxel that wants a tool (stone wants a pickaxe) gives its block only to one; the rest is lost.
        if (!player.isCreative() && (anyTool || !was.requiresCorrectToolForDrops() || player.hasCorrectToolForDrops(was)) && MoteItem.eligible(was)) {
            // A voxel comes back as the mote it was.
            ItemStack back = MoteItem.of(was.getBlock(), 1);
            if (!player.getInventory().add(back))
                player.drop(back, false);
        }
        return true;
    }

    /** The block position of the cell that voxel ({@code vx}, {@code vy}, {@code vz}) is in. */
    public static BlockPos cellOf(int vx, int vy, int vz) {
        return new BlockPos(Math.floorDiv(vx, N), Math.floorDiv(vy, N), Math.floorDiv(vz, N));
    }

    private static int indexOf(int vx, int vy, int vz) {
        return MicroCellBlockEntity.index(Math.floorMod(vx, N), Math.floorMod(vy, N), Math.floorMod(vz, N));
    }

    /**
     * Fills voxel ({@code vx}, {@code vy}, {@code vz}) with {@code voxel}, in world voxel
     * coordinates (a block is four on a side), making its cell if the block there is air or
     * replaceable. False if the voxel is taken or something else stands there.
     */
    public static boolean put(Level level, int vx, int vy, int vz, BlockState voxel) {
        BlockPos at = cellOf(vx, vy, vz);
        int i = indexOf(vx, vy, vz);
        BlockState there = level.getBlockState(at);
        if (there.getBlock() instanceof MicroCellBlock) {
            if (!(level.getBlockEntity(at) instanceof MicroCellBlockEntity cell) || cell.get(i) != null)
                return false;
            cell.set(i, voxel);
            cell.commit();
            return true;
        }
        if (level.isOutsideBuildHeight(at) || !(there.isAir() || there.canBeReplaced() && there.getFluidState().isEmpty()))
            return false;
        // The first voxel names the cell's state, so the cell is never in the world with another.
        level.setBlock(at, MicroCellBlock.stateFor(MicroCellBlockEntity.octants(1L << i), MicroCellBlockEntity.voxelKpg(voxel)),
                Block.UPDATE_ALL);
        if (!(level.getBlockEntity(at) instanceof MicroCellBlockEntity cell))
            return false;
        cell.set(i, voxel);
        cell.commit();
        return true;
    }

    /** Empties the voxel and returns the block that was in it, or null if there was none. The cell goes with its last voxel. */
    @Nullable
    public static BlockState take(Level level, int vx, int vy, int vz) {
        if (!(level.getBlockEntity(cellOf(vx, vy, vz)) instanceof MicroCellBlockEntity cell))
            return null;
        int i = indexOf(vx, vy, vz);
        BlockState was = cell.get(i);
        if (was == null)
            return null;
        cell.set(i, null);
        cell.commit();
        return was;
    }
}

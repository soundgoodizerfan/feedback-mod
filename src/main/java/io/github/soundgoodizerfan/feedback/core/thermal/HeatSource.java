// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import net.minecraft.tags.FluidTags;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.registry.FTags;

/**
 * A fire. Something that holds a flame temperature, which is the ceiling on anything it heats.
 *
 * <h2>The source decides where its heat goes</h2>
 * A source has a {@link #heatFacing() facing}. A heat-accepting block touching that face gets the
 * source's whole temperature; one touching a side next to it gets {@link #sideShare()} of the way
 * there from ambient (heat lost on the way round), and one behind it gets {@link #backShare()}
 * (none). Fire sources always face up and keep the old fire-under-a-vessel layout; a coil, an arc
 * head or a creative source can be rotated. A source whose heat is very concentrated overrides
 * the shares. The receiver only sums what the sources around it give; it holds no opinion on
 * geometry, which is why {@link #at} is the one reader.
 *
 * <h2>Why a source is not a {@link ThermalBody}</h2>
 * A body has a mass and a temperature that other things change. A fire has a temperature and no
 * mass worth modelling -- nothing the player does cools a fire, they either feed it or they do
 * not. Keeping them apart is what stops the crucible needing to know whether it is over charcoal,
 * over lava, or over something a later slice invents: it asks the block below how hot it burns and
 * has no further opinion.
 */
public interface HeatSource {

    /** How hot this burns right now. Ambient when it is not lit. */
    Tu getFireTu();

    /**
     * What this did across {@code gap} ticks that nobody was there to tick, and have it spend the
     * fuel it burned. Called by whatever sits on top of it as it comes back from an unloaded
     * chunk -- see {@link Catchup}. Nothing by default: a source with no fuel (an element, a
     * flame that is only ever there) has nothing to have run out of.
     */
    default FireSpan catchUp(long gap) {
        return FireSpan.NONE;
    }

    /** The face this source radiates from. Fire sources are always up. */
    default Direction heatFacing() {
        return Direction.UP;
    }

    /**
     * How many fires' worth of heat this delivers to one thing standing on it: how fast it closes on {@link #getFireTu}, never how hot.
     * One for a lone source; a merged hearth gives more.
     */
    default float power() {
        return 1f;
    }

    /** The {@link #power} of the strongest source heating the block of {@code receiver}; 1 when none does. */
    static float powerAt(Level level, BlockEntity receiver) {
        BlockPos pos = receiver.getBlockPos();
        int voxel = voxelOf(level, receiver);
        float ambient = AmbientTable.at(level, pos).value();
        float best = 0f, power = 1f;
        for (int i = 0; i < REACH; i++) {
            HeatSource source = reaching(level, pos, voxel, i);
            if (source == null || !source.heats(level, addr(pos, voxel)))
                continue;
            float reached = shareAt(source, i) * (source.getFireTu().value() - ambient);
            if (reached > best) {
                best = reached;
                power = source.power();
            }
        }
        return power;
    }

    /** Reach on the four sides next to the facing. A concentrated source (arc, plasma) returns 1. */
    default float sideShare() {
        return ThermalTuning.HEAT_SIDE_SHARE;
    }

    /** Reach on the side behind the facing. Nothing by default. */
    default float backShare() {
        return 0f;
    }

    /**
     * Whether this source heats what stands at {@code target} (a block, or a voxel of a finespace cell). True by default; an induction source says no unless the receiver is
     * the kind of thing a field can heat (a metal charge, magnetic cookware). {@link #at} and {@link #spanAt} skip a source that says no.
     */
    default boolean heats(Level level, io.github.soundgoodizerfan.feedback.core.port.PortAddress target) {
        return true;
    }

    /** The facing a rotatable source block holds, up when its block has none. */
    static Direction facingOf(BlockState state) {
        return state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING) : Direction.UP;
    }

    /** How much of this source's heat reaches the block {@code toward} it (the direction from the source to that block). */
    default float shareToward(Direction toward) {
        Direction face = heatFacing();
        if (toward == face)
            return 1f;
        if (toward == face.getOpposite())
            return backShare();
        return sideShare();
    }


    // --- who reaches a block --------------------------------------------------------------------

    /** The six face neighbours, then the twelve edge neighbours (two steps along two axes): where a source that reaches a block can stand. */
    int REACH = 18;

    Direction[] DIRS = Direction.values();

    /** Where {@code receiver} stands: its voxel of the finespace cell it is hosted in, or the whole block. The one place a receiver becomes an address. */
    private static io.github.soundgoodizerfan.feedback.core.port.PortAddress addressOf(Level level, BlockEntity receiver) {
        int voxel = level.getBlockEntity(receiver.getBlockPos()) instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell
                ? cell.voxelOf(receiver) : -1;
        return new io.github.soundgoodizerfan.feedback.core.port.PortAddress(receiver.getBlockPos(), voxel < 0 ? io.github.soundgoodizerfan.feedback.core.port.PortAddress.WHOLE : voxel);
    }

    private static int voxelOf(Level level, BlockEntity receiver) {
        return addressOf(level, receiver).voxel();
    }

    private static io.github.soundgoodizerfan.feedback.core.port.PortAddress addr(BlockPos pos, int voxel) {
        return new io.github.soundgoodizerfan.feedback.core.port.PortAddress(pos, voxel < 0 ? io.github.soundgoodizerfan.feedback.core.port.PortAddress.WHOLE : voxel);
    }

    /**
     * The source that could reach {@code pos} (or voxel {@code voxel} of the cell there, -1 for the whole block) from candidate {@code i}
     * (0-5: the spot on that face; 6-17: a spot touching an edge), or null. A face neighbour always reaches; an edge neighbour reaches
     * only when it points at a spot next to the receiver, which is to say it faces one of the two faces it touches the receiver across
     * (the spot where it points, and the four round that, are lit).
     */
    private static HeatSource reaching(Level level, BlockPos pos, int voxel, int i) {
        Direction da = firstDir(i), db = secondDir(i);
        HeatSource source = voxel < 0 ? sourceBeside(level, pos, da, db) : sourceNextTo(level, pos, voxel, da, db);
        return facesReceiver(source, i) ? source : null;
    }

    /** The direction of candidate {@code i} from the receiver along its first axis (the only one for a face neighbour). */
    private static Direction firstDir(int i) {
        if (i < 6)
            return DIRS[i];
        int n = i - 6, pair = n / 4, signs = n % 4;
        // pair 0: x,y   pair 1: x,z   pair 2: y,z; signs pick the direction on each axis
        Direction.Axis first = pair < 2 ? Direction.Axis.X : Direction.Axis.Y;
        return Direction.fromAxisAndDirection(first, (signs & 1) == 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
    }

    /** The direction of an edge candidate along its second axis, null for a face neighbour. */
    private static Direction secondDir(int i) {
        if (i < 6)
            return null;
        int n = i - 6, pair = n / 4, signs = n % 4;
        Direction.Axis second = pair == 0 ? Direction.Axis.Y : Direction.Axis.Z;
        return Direction.fromAxisAndDirection(second, (signs & 2) == 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
    }

    /** Whether {@code source} (null: no) found at candidate {@code i} reaches the receiver: a face neighbour always, an edge neighbour when it faces one of the two faces it touches across. */
    private static boolean facesReceiver(HeatSource source, int i) {
        if (source == null || i < 6)
            return source != null;
        Direction face = source.heatFacing();
        return face == firstDir(i).getOpposite() || face == secondDir(i).getOpposite();
    }

    /**
     * Which candidates round a whole-block receiver hold a plain block-entity source, remembered for {@link #REFRESH_TICKS} ticks so a heated
     * machine does not read its eighteen neighbours every tick. Only the finding is kept: whether the source is still there, how it faces,
     * how much it gives and how hot it is are read live. A candidate that is a finespace cell, and every candidate of a receiver hosted in
     * one, is looked up afresh each time (a cell's hosted sources come and go with no block change). Server side only; one thread.
     */
    final class ReachMemo {
        static final long REFRESH_TICKS = 20L;
        private static final java.util.Map<BlockEntity, ReachMemo> BY_RECEIVER = new java.util.WeakHashMap<>();
        private static int rebuilds;

        private boolean built;
        private long builtAt;
        private int voxel;
        private final BlockEntity[] fixed = new BlockEntity[REACH];
        private final boolean[] live = new boolean[REACH];

        /** The memo for {@code receiver}, rebuilt if older than the refresh time; null on the client, which reads afresh. */
        static ReachMemo of(Level level, BlockEntity receiver) {
            if (level.isClientSide)
                return null;
            ReachMemo reach = BY_RECEIVER.computeIfAbsent(receiver, k -> new ReachMemo());
            // "built" and not a sentinel time: gameTime - Long.MIN_VALUE overflows negative, which once kept a fresh memo from ever being built.
            if (!reach.built || level.getGameTime() - reach.builtAt >= REFRESH_TICKS || level.getGameTime() < reach.builtAt)
                reach.rebuild(level, receiver);
            return reach;
        }

        private void rebuild(Level level, BlockEntity receiver) {
            built = true;
            builtAt = level.getGameTime();
            voxel = voxelOf(level, receiver);
            java.util.Arrays.fill(fixed, null);
            java.util.Arrays.fill(live, false);
            BlockPos pos = receiver.getBlockPos();
            for (int i = 0; i < REACH; i++) {
                if (voxel >= 0) {
                    live[i] = true;
                    continue;
                }
                Direction db = secondDir(i);
                BlockEntity be = level.getBlockEntity(db == null ? pos.relative(firstDir(i)) : pos.relative(firstDir(i)).relative(db));
                if (be instanceof HeatSource)
                    fixed[i] = be;
                else if (be instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity)
                    live[i] = true;
            }
            if (Feedback.LOGGER.isDebugEnabled()) {
                int found = 0;
                for (BlockEntity be : fixed)
                    if (be != null)
                        found++;
                Feedback.LOGGER.debug("Heat reach memo for {} at {}: {} fixed source(s) of {} candidates, voxel {}", receiver.getType(), receiver.getBlockPos(), found, REACH, voxel);
            }
            if (++rebuilds % 2000 == 0)
                Feedback.LOGGER.debug("Heat source reach memo rebuilt {} times", rebuilds);
        }

        int voxel() {
            return voxel;
        }

        /** As {@link HeatSource#reaching}, from the memo. */
        HeatSource reaching(Level level, BlockPos pos, int i) {
            BlockEntity be = fixed[i];
            if (be != null)
                return !be.isRemoved() && facesReceiver((HeatSource) be, i) ? (HeatSource) be : null;
            return live[i] ? HeatSource.reaching(level, pos, voxel, i) : null;
        }
    }

    /**
     * The source a whole block {@code pos} has across {@code da} (and {@code db}, if not null): the block entity itself, or, in a finespace
     * cell, the hottest source hosted on the voxels that touch the block.
     */
    private static HeatSource sourceBeside(Level level, BlockPos pos, Direction da, Direction db) {
        BlockPos at = db == null ? pos.relative(da) : pos.relative(da).relative(db);
        BlockEntity be = level.getBlockEntity(at);
        if (be instanceof HeatSource source)
            return source;
        if (!(be instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell))
            return null;
        HeatSource best = null;
        for (int v = 0; v < io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity.VOXELS; v++)
            if (touches(v, da) && (db == null || touches(v, db))) {
                HeatSource source = cell.hostedHeatSource(v);
                if (source != null && (best == null || source.getFireTu().value() > best.getFireTu().value()))
                    best = source;
            }
        return best;
    }

    /** Whether voxel {@code v} of a cell is on the face of the cell that touches a block lying toward {@code d} from the cell's other side. */
    private static boolean touches(int v, Direction d) {
        int c = d.getAxis() == Direction.Axis.X ? v & 3 : d.getAxis() == Direction.Axis.Y ? v >> 2 & 3 : v >> 4;
        return c == (d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity.N - 1);
    }

    /**
     * The source beside voxel {@code voxel} of the cell at {@code pos} across {@code da} (and {@code db}): a voxel of this cell, the matching
     * voxel of the next cell, or a whole block there.
     */
    private static HeatSource sourceNextTo(Level level, BlockPos pos, int voxel, Direction da, Direction db) {
        int n = io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity.N;
        int x = (voxel & 3) + da.getStepX(), y = (voxel >> 2 & 3) + da.getStepY(), z = (voxel >> 4) + da.getStepZ();
        if (db != null) {
            x += db.getStepX();
            y += db.getStepY();
            z += db.getStepZ();
        }
        BlockPos at = pos.offset(Math.floorDiv(x, n), Math.floorDiv(y, n), Math.floorDiv(z, n));
        BlockEntity be = level.getBlockEntity(at);
        if (be instanceof io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity cell)
            return cell.hostedHeatSource(io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity.index(Math.floorMod(x, n), Math.floorMod(y, n), Math.floorMod(z, n)));
        return be instanceof HeatSource source ? source : null;
    }

    /** The share {@code source}, found as candidate {@code i} of {@link #reaching}, gives: the face neighbours by facing, an edge neighbour its side share. */
    private static float shareAt(HeatSource source, int i) {
        return i < 6 ? source.shareToward(DIRS[i].getOpposite()) : source.sideShare();
    }


    // --- what a source pushes -------------------------------------------------------------------

    /**
     * Called from a source's own server tick: pushes its heat into the space it reaches, the same blocks {@link #at} reads from the
     * other end (the block it points at, the four round that, the four beside the source, and the back if it has a share). Every
     * {@link ThermalTuning#HEAT_PUSH_INTERVAL} ticks, and only when hot:
     * <ul>
     *   <li>a block with an item handler warms the stacks inside toward that spot's heat ({@link FTuning#HEAT_PUSH_ITEM_GRIP} of the
     *       gap a tick), unless it is a {@link ThermalBody} (a vessel heats its own contents through {@link #at}) or in the
     *       {@link FTags#NO_HEAT_PUSH} block tag, which is how a block opts out (anything else that reads {@link #at} itself);</li>
     *   <li>a dropped item there warms the same way;</li>
     *   <li>once a second, a living thing standing there is burned as a piece at that heat would burn it ({@link HotContact#burn}),
     *       so the band, and with it the damage, follows how hot the spot is.</li>
     * </ul>
     */
    static <T extends BlockEntity & HeatSource> void radiate(T self) {
        Level level = self.getLevel();
        if (level == null || level.isClientSide)
            return;
        long beat = Math.floorMod(level.getGameTime() + self.getBlockPos().asLong(), (long) ThermalTuning.HEAT_PUSH_INTERVAL);
        if (beat != 0L)
            return;
        float fire = self.getFireTu().value();
        if (fire <= ThermalTuning.WARM_TU.value())
            return;
        boolean scorch = (level.getGameTime() / ThermalTuning.HEAT_PUSH_INTERVAL) % ThermalTuning.HEAT_SCORCH_EVERY == 0;
        float ambient = AmbientTable.at(level, self.getBlockPos()).value();
        Direction face = self.heatFacing();
        BlockPos at = self.getBlockPos();
        // A source hosted in a finespace cell stands at a voxel, not at the cell's block: what it reaches is the space round that voxel, so a
        // step that stays inside the cell reaches no block at all (the voxel beside it is the cell's own, which reads the source through
        // sourceNextTo), and a step that leaves it lands on the block the voxel's face looks out on.
        int voxel = voxelOf(level, self);
        reach(level, self, shifted(at, voxel, face, null), 1f, ambient, fire, scorch);
        float side = self.sideShare();
        if (side > 0f)
            for (Direction d : DIRS)
                if (d.getAxis() != face.getAxis()) {
                    reach(level, self, shifted(at, voxel, face, d), side, ambient, fire, scorch);
                    reach(level, self, shifted(at, voxel, d, null), side, ambient, fire, scorch);
                }
        if (self.backShare() > 0f)
            reach(level, self, shifted(at, voxel, face.getOpposite(), null), self.backShare(), ambient, fire, scorch);
    }

    /**
     * The block one step along {@code a} (then {@code b}, if not null) from {@code voxel} of the cell at {@code at}, or from the block {@code at}
     * itself when {@code voxel} is negative; null when the step stays inside the cell.
     */
    @org.jetbrains.annotations.Nullable
    private static BlockPos shifted(BlockPos at, int voxel, Direction a, @org.jetbrains.annotations.Nullable Direction b) {
        if (voxel < 0)
            return b == null ? at.relative(a) : at.relative(a).relative(b);
        int n = io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity.N;
        int x = (voxel & 3) + a.getStepX(), y = (voxel >> 2 & 3) + a.getStepY(), z = (voxel >> 4) + a.getStepZ();
        if (b != null) {
            x += b.getStepX();
            y += b.getStepY();
            z += b.getStepZ();
        }
        BlockPos block = at.offset(Math.floorDiv(x, n), Math.floorDiv(y, n), Math.floorDiv(z, n));
        return block.equals(at) ? null : block;
    }

    private static void reach(Level level, HeatSource source, @org.jetbrains.annotations.Nullable BlockPos target, float share, float ambient, float fire, boolean scorch) {
        if (target == null)
            return;
        float tu = ambient + share * (fire - ambient);
        if (tu <= ThermalTuning.WARM_TU.value() || !source.heats(level, addr(target, -1)))
            return;
        BlockEntity be = level.getBlockEntity(target);
        if (be != null && !(io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(be) != null) && !be.getBlockState().is(FTags.NO_HEAT_PUSH)) {
            IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, target, null);
            if (items != null) {
                boolean changed = false;
                for (int slot = 0; slot < items.getSlots(); slot++) {
                    ItemStack stack = items.getStackInSlot(slot);
                    changed |= warm(stack, tu, level);
                    var cooked = io.github.soundgoodizerfan.feedback.process.LooseCooking.apply(stack, level);
                    if (cooked.size() == 1 && cooked.get(0) != stack && items instanceof net.neoforged.neoforge.items.IItemHandlerModifiable open
                            && open.isItemValid(slot, cooked.get(0)) && cooked.get(0).getCount() <= open.getSlotLimit(slot)) {
                        open.setStackInSlot(slot, cooked.get(0));
                        changed = true;
                    }
                }
                if (changed)
                    be.setChanged();
            }
        }
        AABB space = new AABB(target);
        for (ItemEntity dropped : level.getEntitiesOfClass(ItemEntity.class, space))
            warm(dropped.getItem(), tu, level);
        if (scorch && tu >= ThermalTuning.CONTACT_PAIN_TU.value())
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, space))
                HotContact.burn(victim, new Tu(tu));
    }

    private static boolean warm(ItemStack stack, float tu, Level level) {
        if (stack.isEmpty())
            return false;
        float now = ItemHeat.get(stack, level).value();
        if (tu <= now)
            return false;
        ItemHeat.set(stack, new Tu(now + ThermalTuning.HEAT_PUSH_ITEM_GAIN * (tu - now)), level);
        return true;
    }

    /** {@link #at} across a gap: the fire the sources round {@code pos} gave over {@code gap} ticks. */
    static FireSpan spanAt(Level level, BlockPos pos, long gap) {
        return spanAt(level, pos, -1, gap);
    }

    /** {@link #spanAt(Level, BlockPos, long)} for a machine that may be hosted in a finespace cell: its voxel's neighbours, not the cell's. */
    static FireSpan spanAt(Level level, BlockEntity receiver, long gap) {
        return spanAt(level, receiver.getBlockPos(), voxelOf(level, receiver), gap);
    }

    private static FireSpan spanAt(Level level, BlockPos pos, int voxel, long gap) {
        FireSpan best = FireSpan.NONE;
        Tu ambient = null;
        for (int i = 0; i < REACH; i++) {
            HeatSource source = reaching(level, pos, voxel, i);
            if (source == null)
                continue;
            float share = shareAt(source, i);
            if (share <= 0f || !source.heats(level, addr(pos, voxel)))
                continue;
            FireSpan span = source.catchUp(gap).clampedTo(gap);
            if (span.litTicks() <= 0L)
                continue;
            if (ambient == null)
                ambient = AmbientTable.at(level, pos);
            float tu = ambient.value() + share * (span.tu() - ambient.value());
            if (tu > best.tu())
                best = new FireSpan(span.litTicks(), tu);
        }
        HeatTier tier = onFloor(voxel) ? HeatTier.below(level, pos) : null;
        if (tier != null && tier.tu().value() > best.tu()) {
            if (tier == HeatTier.MOLTEN)
                io.github.soundgoodizerfan.feedback.core.Awards.near(level, pos, "progress/heat/lava_fire");
            return new FireSpan(gap, tier.tu().value());
        }
        return best;
    }

    /**
     * How cold the cold reaching {@code pos} is: the coldest of the sources round it that hold a temperature below ambient, each
     * at the share its own facing gives this side. Ambient when none does. {@link #at} ignores those sources; a vessel that can be
     * chilled (the reactor) reads this when no fire reaches it.
     */
    static Tu coldAt(Level level, BlockPos pos) {
        return coldAt(level, pos, -1);
    }

    /** {@link #coldAt(Level, BlockPos)} for a machine that may be hosted in a finespace cell. */
    static Tu coldAt(Level level, BlockEntity receiver) {
        return coldAt(level, receiver.getBlockPos(), voxelOf(level, receiver));
    }

    private static Tu coldAt(Level level, BlockPos pos, int voxel) {
        Tu ambient = AmbientTable.at(level, pos);
        float best = ambient.value();
        for (int i = 0; i < REACH; i++) {
            HeatSource source = reaching(level, pos, voxel, i);
            if (source == null)
                continue;
            float share = shareAt(source, i);
            float fire = source.getFireTu().value();
            if (share <= 0f || fire >= ambient.value() || !source.heats(level, addr(pos, voxel)))
                continue;
            best = Math.min(best, ambient.value() + share * (fire - ambient.value()));
        }
        return new Tu(best);
    }

    /**
     * How hot the heat reaching {@code pos} is: the hottest of the sources round it, each at the
     * share its own facing gives this side.
     *
     * <h3>Plain hot blocks are handled here and nowhere else</h3>
     * Lava, fire and magma have no block entity, so they cannot push. The block under a
     * position being in a {@link HeatTier} is the one special case, by tag so any mod's lava
     * or fire counts.
     */
    static Tu at(Level level, BlockPos pos) {
        return at(level, pos, -1, null);
    }

    /**
     * {@link #at(Level, BlockPos)} for a machine that may be hosted in a finespace cell: a hosted machine reads the sources in the voxels
     * round its own (in its cell, the next cell or the whole block beside it), not round the cell.
     */
    static Tu at(Level level, BlockEntity receiver) {
        ReachMemo reach = ReachMemo.of(level, receiver);
        return at(level, receiver.getBlockPos(), reach == null ? voxelOf(level, receiver) : reach.voxel(), reach);
    }

    /** Whether a receiver ({@code voxel}, -1 for a whole block) stands on the floor of its block, so what is under the block is under it. */
    private static boolean onFloor(int voxel) {
        return voxel < 0 || (voxel >> 2 & 3) == 0;
    }

    private static Tu at(Level level, BlockPos pos, int voxel, ReachMemo reach) {
        Tu ambient = AmbientTable.at(level, pos);
        float best = ambient.value();
        for (int i = 0; i < REACH; i++) {
            HeatSource source = reach == null ? reaching(level, pos, voxel, i) : reach.reaching(level, pos, i);
            if (source == null)
                continue;
            float share = shareAt(source, i);
            if (share <= 0f || !source.heats(level, addr(pos, voxel)))
                continue;
            float fire = source.getFireTu().value();
            if (fire <= ambient.value())
                continue;
            best = Math.max(best, ambient.value() + share * (fire - ambient.value()));
        }
        // An element clamped onto this machine (a Coil Fitting) reaches it whole.
        if (voxel < 0 && level.getBlockEntity(pos) instanceof io.github.soundgoodizerfan.feedback.fitting.adapter.AdaptedBlockEntity fitted)
            best = Math.max(best, fitted.adapters().elementTu());
        if (voxel < 0) {
            best = Math.max(best, GrantedFlame.tu(level.getBlockEntity(pos)));
            // Sunlight thrown on the block by mirrors.
            best = Math.max(best, ambient.value() + io.github.soundgoodizerfan.feedback.machine.solar.SunField.gain(level, pos));
        }
        HeatTier tier = onFloor(voxel) ? HeatTier.below(level, pos) : null;
        if (tier != null)
            best = Math.max(best, tier.tu().value());
        return new Tu(best);
    }
}

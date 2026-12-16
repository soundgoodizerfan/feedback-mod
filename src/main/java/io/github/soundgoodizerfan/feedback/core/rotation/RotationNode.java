// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.rotation;

import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;


import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Base block entity for anything on a rotation network: shafts, cranks, wheels, machines.
 *
 * <h2>What a node knows</h2>
 * Very little, deliberately. A node knows its <em>ratio</em> -- how its own speed relates to the
 * network's -- and the Su it supplies or demands. It does not store a speed: the whole run turns
 * as one object, so speed belongs to {@link RotationNetwork} and a node just scales it.
 * <p>
 * That split is what makes momentum possible. Inertia is a property of the entire spinning mass
 * and cannot live in any single block.
 * <p>
 * Derived in design from Create's {@code KineticBlockEntity} (MIT), but much smaller: Create's
 * also carries a behaviour framework, goggle tooltips, sound scapes and a rendering bridge.
 */
public abstract class RotationNode extends BlockEntity implements RotationMember {

    /**
     * This node's speed as a multiple of the network's. 1 for a plain shaft; gearing makes it
     * something else, and a negative ratio means it turns the other way.
     */
    protected float ratio = 1f;

    @Nullable
    protected RotationNetwork network;

    protected float networkCapacitySu;
    protected float networkLoadSu;

    /**
     * Speed as the client last heard it. The server recomputes speed every tick while a network
     * is spinning up, and sending that to clients every tick for every block would be absurd, so
     * a node only syncs once its speed has moved a noticeable amount.
     */
    protected float syncedRpm;

    /** Client-side only: accumulated rotation in degrees, for rendering. */
    protected float visualAngle;

    public RotationNode(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * The "this node contributes nothing" answers, named once.
     * <p>
     * Records are immutable, so sharing one instance per zero is free and it keeps the common
     * override -- a shaft, which generates nothing and demands nothing -- from reading as
     * arithmetic. It also means the JIT sees a constant rather than an allocation at the sites
     * that dominate: most nodes in a run are passive.
     */
    protected static final Rpm ZERO_RPM = new Rpm(0);
    protected static final Su NO_SU = new Su(0);
    protected static final Drag NO_DRAG = new Drag(0);

    // --- what subclasses define -------------------------------------------------------------

    /** RPM this node produces on its own. Zero for anything that merely passes rotation along. */
    public Rpm getGeneratedRpm() {
        return ZERO_RPM;
    }

    /** Torque in Su this node can supply on its own shaft; the network refers it by |ratio|. Meaningless unless {@link #isSource()}. */
    public Su getCapacitySu() {
        return NO_SU;
    }

    /**
     * Su this node demands regardless of speed -- a machine's working draw, a torque on this node's own shaft.
     * The network refers it to the run's shaft by |ratio| (power is the same each side of a gear).
     * <p>
     * Split from {@link #getDragSuPerRpm()} so the network can hold one figure for each and
     * recompute live load from speed without walking every member each tick.
     */
    public Su getLoadSu() {
        return NO_SU;
    }

    /** Su this node demands per RPM: friction, which costs nothing while stopped. */
    public Drag getDragSuPerRpm() {
        return NO_DRAG;
    }

    /** How much this node resists a change in the network's speed. */
    public Inertia getInertia() {
        return RotationTuning.SHAFT_INERTIA;
    }

    public boolean isSource() {
        return getGeneratedRpm().value() != 0;
    }

    /** Whether this node is turning: the one answer to "am I running" for anything on a shaft. */
    public boolean isTurning() {
        return RotationTuning.turning(getRpm());
    }

    /**
     * Call when {@link #getLoadSu()}, {@link #getCapacitySu()} or whether this node is a source may have changed without anything on the run
     * changing (an arm swapped, a drum cycled, a bit seated, a source starting or changing band). The network keeps a cached ledger that
     * only {@code recalculate()} refreshes; a run's speed targets are read live, so none of this needs a rebuild.
     */
    public void loadChanged() {
        if (level != null && !level.isClientSide && network != null)
            network.recalculate();
    }

    // --- speed ------------------------------------------------------------------------------

    /**
     * This node's actual speed.
     * <p>
     * On the server this is the network's live speed scaled by this node's ratio. On the client
     * there is no network, so it is whatever the server last told us.
     */
    public Rpm getRpm() {
        return new Rpm(liveRpm());
    }

    public float getRatio() {
        return ratio;
    }

    public void setRatio(float ratio) {
        this.ratio = ratio;
    }

    @Nullable
    public RotationNetwork getNetwork() {
        return network;
    }

    public void setNetwork(@Nullable RotationNetwork network) {
        this.network = network;
    }

    @Override
    public boolean isLive() {
        return level != null && level.getBlockEntity(worldPosition) == this;
    }

    public boolean isOverstressed() {
        return network != null && network.isOverstressed();
    }

    public Su getNetworkLoadSu() {
        return new Su(networkLoadSu);
    }

    // --- callbacks from the network -----------------------------------------------------------

    /** The Su ledger moved. */
    public void onNetworkChanged(Su capacitySu, Su loadSu) {
        this.networkCapacitySu = capacitySu.value();
        this.networkLoadSu = loadSu.value();
        setChanged();
    }

    /**
     * The network's speed moved. Called every tick while spinning up or down, so this must stay
     * cheap and must not sync unconditionally.
     */
    public void onNetworkSpeedChanged() {
        float rpm = liveRpm();
        if (Math.abs(rpm - syncedRpm) >= 1f || (rpm == 0 && syncedRpm != 0)) {
            syncedRpm = rpm;
            sync();
        }
    }

    /** A sync is due when the speed is this far (RPM) or this share of the faster of the two from what the client heard. */
    private static final float SYNC_RPM = 5f, SYNC_SHARE = 0.05f;
    /** Or when the client, turning at the speed it heard, would be this many degrees off the run's true angle. */
    private static final float SYNC_ANGLE_TOLERANCE = 15f;

    /** Server side: the run's angle and the game time when clients were last sent this node's speed; -1 until the first send. */
    private float syncedPhase;
    private long syncedTick = -1L;
    private int speedSyncs;

    /**
     * As {@link #onNetworkSpeedChanged()}, but a coarser threshold while spinning up (the client extrapolates at the speed it last heard,
     * {@link #DEGREES_PER_TICK_PER_RPM} a tick, so it only drifts): a sync when the speed moved {@link #SYNC_RPM} or {@link #SYNC_SHARE},
     * left or crossed zero, reached its target ({@code settled}), or the client's extrapolated angle would be off by
     * {@link #SYNC_ANGLE_TOLERANCE} degrees.
     */
    @Override
    public void onNetworkSpeedChanged(boolean settled) {
        float rpm = liveRpm();
        float gap = Math.abs(rpm - syncedRpm);
        boolean crossed = rpm != syncedRpm && (rpm == 0 || syncedRpm == 0 || Math.signum(rpm) != Math.signum(syncedRpm));
        boolean due = crossed || settled && gap > 0f || gap >= Math.max(SYNC_RPM, SYNC_SHARE * Math.max(Math.abs(rpm), Math.abs(syncedRpm)));
        if (!due && syncedTick >= 0 && level != null) {
            float predicted = syncedPhase + syncedRpm * DEGREES_PER_TICK_PER_RPM * (level.getGameTime() - syncedTick);
            float off = Math.floorMod((int) Math.round(livePhase() - predicted) + 180, 360) - 180;
            due = Math.abs(off) >= SYNC_ANGLE_TOLERANCE;
        }
        if (due) {
            syncedRpm = rpm;
            syncedPhase = livePhase();
            syncedTick = level == null ? -1L : level.getGameTime();
            if (++speedSyncs % 1000 == 0)
                io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("Rotation node {} has synced speed {} times", worldPosition, speedSyncs);
            sync();
        }
    }

    /**
     * Degrees of rotation per tick, per RPM. One revolution is 360 degrees and RPM counts
     * revolutions per 60 seconds of 20 ticks, so one RPM is 360/1200 = 0.3 degrees per tick.
     * <p>
     * Named because the renderer has to extrapolate with exactly this figure to place the shaft
     * between ticks. If the two ever disagreed the shaft would lurch back and forth around the
     * angle the simulation actually holds.
     */
    public static final float DEGREES_PER_TICK_PER_RPM = 0.3f;

    /**
     * Push this node's speed to clients whether or not it changed.
     *
     * <h3>Why this is not the same as {@link #onNetworkSpeedChanged()}</h3>
     * That one only syncs once the speed has moved a noticeable amount, which is right while a
     * network is spinning up and wrong immediately after a rebuild. A rebuild can hand a node a
     * speed identical to the one its old network had -- adding a shaft to a line that is already
     * turning, say -- and then nothing ever changes, nothing ever syncs, and the client goes on
     * believing the run is stopped while the server turns it. It reads as a shaft that reports
     * 12 RPM and refuses to animate.
     */
    public void syncSpeedNow() {
        syncedRpm = liveRpm();
        visualAngle = livePhase();
        syncedPhase = visualAngle;
        syncedTick = level == null ? -1L : level.getGameTime();
        sync();
    }

    /**
     * This node's speed as the server currently knows it, falling back to the cached value on the
     * client, where there is no network to ask.
     */
    private float liveRpm() {
        if (level == null || level.isClientSide || network == null)
            return syncedRpm;
        return network.getCurrentRpm().value() * ratio;
    }

    /**
     * The run's shared angle, scaled by this node's gearing.
     * <p>
     * Taken from the network rather than accumulated per block, because a shaft run is bolted
     * together and its parts cannot be at different angles. Every member reads the same number,
     * so they agree by construction instead of by luck.
     */
    private float livePhase() {
        if (level == null || level.isClientSide || network == null)
            return visualAngle;
        return network.getPhase() * ratio;
    }

    /**
     * Start this node's looping sound, if it is turning. Called on the client when a sync arrives,
     * so a loop starts the moment the client learns the part moves; the loop ends itself.
     * A passive part whirs; a source with a voice of its own overrides this.
     */
    protected void startSound() {
        io.github.soundgoodizerfan.feedback.client.BlockLoops.whir(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        startSound();
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        super.onDataPacket(net, packet, registries);
        startSound();
    }

    public void tickClient() {
        visualAngle = (visualAngle + liveRpm() * DEGREES_PER_TICK_PER_RPM) % 360f;
    }

    /** Accumulated rotation in degrees. Client-side; the server never renders anything. */
    public float getVisualAngle() {
        return visualAngle;
    }

    /**
     * Rotation in degrees at a point partway through the current tick.
     * <p>
     * Frames are far shorter than ticks, so drawing {@link #getVisualAngle()} directly makes a
     * slow shaft step twenty times a second -- which reads as a machine stuttering rather than a
     * machine turning slowly. Extrapolating forward from the last tick at the current speed is
     * exact here, because speed is constant within a tick by construction.
     */
    public float getVisualAngle(float partialTick) {
        return visualAngle + liveRpm() * DEGREES_PER_TICK_PER_RPM * partialTick;
    }

    // --- adapter fittings -------------------------------------------------------------------

    /** The adapter fittings on this machine: a coil that heats it, a motor that turns it. */
    private final io.github.soundgoodizerfan.feedback.fitting.adapter.Adapters adapters =
            new io.github.soundgoodizerfan.feedback.fitting.adapter.Adapters(this);

    public io.github.soundgoodizerfan.feedback.fitting.adapter.Adapters adapters() {
        return adapters;
    }

    // --- lifecycle --------------------------------------------------------------------------

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            RotationPropagator.onAdded(level, worldPosition, this);
            adapters.start();
        }
    }

    /** Set by chunk unload, so setRemoved does not mistake an unload for the block being broken. */
    private boolean unloaded;

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        unloaded = true;
    }

    @Override
    public void setRemoved() {
        // Unload: leave the network without rebuilding, which could break blocks and load chunks.
        // Create's KineticBlockEntity makes the same distinction.
        if (level != null && !level.isClientSide) {
            // Broken, not unloaded and not carried off as part of a moving build: the fittings fall off.
            if (!unloaded && !io.github.soundgoodizerfan.feedback.machine.bearing.BlockMoves.active()
                    && !level.getBlockState(worldPosition).is(getBlockState().getBlock()))
                adapters.drops().forEach(stack -> net.minecraft.world.level.block.Block.popResource(level, worldPosition, stack));
            adapters.stop(unloaded);
            if (!unloaded)
                RotationPropagator.onRemoved(level, worldPosition, this);
            else if (getNetwork() != null)
                getNetwork().remove(this);
        }
        super.setRemoved();
    }

    // --- persistence ------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // Write what is true NOW, not what was last cached in these fields.
        //
        // This is worth being careful about because getting it wrong is so hard to read from the
        // symptom. syncedRpm and visualAngle are client-facing caches; on the server the live
        // values live on the network and change every tick. Shipping the cached ones meant every
        // sync handed the client a stale angle, which it snapped back to and then advanced from
        // -- so a machine changing speed appeared to rubber-band, jumping to straight and turning
        // a little, over and over. The same staleness made a coasting run look like it had
        // stopped dead the instant it was cut free.
        tag.putFloat("Rpm", liveRpm());
        tag.putFloat("Phase", livePhase());
        tag.putFloat("Ratio", ratio);
        tag.putFloat("CapacitySu", networkCapacitySu);
        tag.putFloat("LoadSu", networkLoadSu);
        adapters.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        syncedRpm = tag.getFloat("Rpm");
        visualAngle = tag.getFloat("Phase");
        ratio = tag.contains("Ratio") ? tag.getFloat("Ratio") : 1f;
        networkCapacitySu = tag.getFloat("CapacitySu");
        networkLoadSu = tag.getFloat("LoadSu");
        adapters.load(tag, registries);
    }

    // --- client sync ------------------------------------------------------------------------

    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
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

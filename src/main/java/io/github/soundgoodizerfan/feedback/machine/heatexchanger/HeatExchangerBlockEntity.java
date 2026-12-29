// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.heatexchanger;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureStore;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A wall between two {@link ThermalBody}s. Bridges whatever it is placed against on its own axis
 * -- {@link HeatExchangerBlock#FACING} and its opposite -- and moves heat between them every tick,
 * hot side to cold side, at {@link FTuning#HEAT_EXCHANGER_CONDUCTANCE}.
 *
 * <h2>No identity check, and no direction to pick</h2>
 * It does not ask what either side is -- a Crucible, a Boiler, a future block that has not been
 * written yet, all answer the same {@link ThermalBody} contract and this reads it the same way
 * {@code Heat.tick} already reads a vessel's own fire. Flow direction is not a setting either: {@link
 * Heat#exchange} already runs hot to cold by construction, the same way a vessel already cannot
 * pass its own fire's temperature (see that method's own doc). {@code
 * feedback_philosophy.md} §10 names a genuine <em>pumped</em> exchanger -- forcing heat uphill on
 * borrowed power, with the failure mode of overrunning both ends at once -- as a real later
 * mechanic; this is the passive half only, the wall itself, built first per the same
 * infrastructure-before-necessity corollary as {@code Instrument} and {@code fitting/}.
 *
 * <h2>Placement is the whole decision</h2>
 * Nothing here is powered and nothing is switched. The player's only choice is which two things
 * to stand it between -- philosophy 3's "shafts and pipes are still real blocks... a genuine
 * spatial and budgetary puzzle" applied to a wall instead of a pipe.
 */
public class HeatExchangerBlockEntity extends BlockEntity implements io.github.soundgoodizerfan.feedback.core.multiblock.Joinable, io.github.soundgoodizerfan.feedback.machine.Mendable, io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder {

    @Override
    public FigureStore figures() {
        return figures;
    }

    /** The design rides to the client so the core takes its metal's colour. */
    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }


    private final FigureStore figures = new FigureStore();

    /** Tu between its two sides past which the wall takes thermal shock; condition lost per tick at one more such gap; the least it falls to. [OPEN] until played */
    private static final float SHOCK_TU = 600f, SHOCK_WEAR_PER_TICK = 0.0004f, CONDITION_FLOOR = 0.5f;
    private float condition = 1f;
    /** The swing its core and fins are in. */
    private final io.github.soundgoodizerfan.feedback.machine.ShellFit joint = new io.github.soundgoodizerfan.feedback.machine.ShellFit();

    @Override
    public float mendableCondition() {
        return condition;
    }

    @Override
    public void mend(float by) {
        condition = Math.min(1f, condition + by);
        setChanged();
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        figures.set(input.get(FDataComponents.BLOCK_FIGURES.get()), input.get(FModular.BUILD.get()), input.get(FModular.FIGURES.get()));
        joint.set(null, input.get(FDataComponents.HEAT_CYCLE.get()));
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        figures.collect(components);
        joint.collect(components);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        figures.save(tag, registries);
        joint.save(tag);
        tag.putFloat("Condition", condition);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        figures.load(tag, registries);
        joint.load(tag);
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
    }

    public HeatExchangerBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.HEAT_EXCHANGER.get(), pos, state);
    }

    // --- joined: a run of exchangers along its axis is one longer exchanger -----------------------

    private static final io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule JOIN = io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule.all(
            io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning.JOINED_MAX_BLOCKS, io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure::new);
    private io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure;

    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule join() {
        return JOIN;
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure) {
        this.structure = structure;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.load(this);
    }

    @Override
    public void setRemoved() {
        io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.remove(this);
        super.setRemoved();
    }

    /** Blocks of the run along {@code axis}, from the structure's extent (1 alone). */
    private int runLength(Direction axis) {
        if (!(structure instanceof io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure j) || j.cells().isEmpty())
            return 1;
        return switch (axis.getAxis()) {
            case X -> j.width();
            case Y -> j.height();
            case Z -> j.depth();
        };
    }

    private boolean member(BlockPos at) {
        return structure != null && level.getBlockEntity(at) instanceof io.github.soundgoodizerfan.feedback.core.multiblock.Joinable p && p.structure() == structure;
    }

    public void tickServer() {
        if (level == null)
            return;

        Direction axis = getBlockState().getValue(HeatExchangerBlock.FACING);

        // A run is one exchanger: its first block (the one whose far side is free and near side is another member) carries the whole length, to the port beyond the last.
        boolean forward = member(worldPosition.relative(axis)), back = member(worldPosition.relative(axis.getOpposite()));
        if (forward && back || back)
            return;
        int length = forward ? runLength(axis) : 1;
        BlockPos far = worldPosition.relative(axis, length - 1);
        if (!(io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(level.getBlockEntity(far.relative(axis))) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort a))
            return;
        if (!(io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(level.getBlockEntity(worldPosition.relative(axis.getOpposite()))) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort b))
            return;

        if (level.getGameTime() % 20 == 0 && condition > CONDITION_FLOOR) {
            float lost = joint.work(figures.design(), (a.getTemperature().value() + b.getTemperature().value()) / 2f, 0f);
            if (lost > 0f) {
                condition = Math.max(CONDITION_FLOOR, condition - lost);
                setChanged();
            }
        }

        // Thermal shock is misuse: a wall between two bodies further apart than it can take cracks a little each tick (never below the floor),
        // and a cracked wall passes less.
        float gap = Math.abs(a.getTemperature().value() - b.getTemperature().value());
        if (gap > SHOCK_TU && condition > CONDITION_FLOOR) {
            condition = Math.max(CONDITION_FLOOR, condition - SHOCK_WEAR_PER_TICK * Math.min(2f, gap / SHOCK_TU - 1f) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(this));
            setChanged();
        }
        Heat.exchange(a.host(), b.host(), new Conductance(figures.get("Conductance", FTuning.HEAT_EXCHANGER_CONDUCTANCE.workPerTickPerTu()) * condition * length
                * io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(level, worldPosition)));
        if (gap > 1f && level.getGameTime() % 20 == 0 && level instanceof net.minecraft.server.level.ServerLevel server) {
            io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.running(server, worldPosition, 20);
            io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.work(server, worldPosition, 20);
        }
    }
}

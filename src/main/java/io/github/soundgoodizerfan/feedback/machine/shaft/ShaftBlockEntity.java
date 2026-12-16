// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.shaft;

import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.machine.Wearing;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureStore;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A relay. Generates nothing and demands nothing while stopped, but drags once it turns: every
 * shaft charges bearing friction to the network in proportion to speed.
 * <p>
 * So a sprawling layout costs Su that a compact one does not, and a long run cannot be driven as
 * fast as a short one -- not because anything forbids it, but because friction runs out of
 * torque first.
 * <p>
 * A flywheel also has a rim speed limit (user ruling, 2026-10-23): past
 * {@link FTuning#FLYWHEEL_RIM_RPM_PER_ROOT} times the root of its metal's yield strength over density the rim
 * strains and its condition falls, to a floor and never to a burst. A strained rim carries less inertia, read the
 * next time the run is rebuilt.
 */
public class ShaftBlockEntity extends RotationNode implements Wearing, io.github.soundgoodizerfan.feedback.core.hazard.Corrodible, io.github.soundgoodizerfan.feedback.machine.Reachable,
        io.github.soundgoodizerfan.feedback.fitting.StoredFittable, io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder {

    @Override
    public FigureStore figures() {
        return figures;
    }

    private float condition = 1f;
    /** A flywheel built from a disc design carries its baked inertia, drag and rim speed; a plain shaft, bearing or creative copy has none and runs on the block's figures. */
    private final FigureStore figures = new FigureStore();

    private final io.github.soundgoodizerfan.feedback.fitting.FittingStore fittings = new io.github.soundgoodizerfan.feedback.fitting.FittingStore();

    public ShaftBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SHAFT.get(), pos, state);
    }

    @Override
    public io.github.soundgoodizerfan.feedback.fitting.FittingStore fittings() {
        return fittings;
    }

    @Override
    public boolean canMount(io.github.soundgoodizerfan.feedback.fitting.SidedFitting fitting, net.minecraft.core.Direction side) {
        return false;
    }

    /** A shaft, flywheel or bearing honours one levitation sleeve. */
    @Override
    public boolean canAdd(io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting upgrade) {
        return upgrade instanceof io.github.soundgoodizerfan.feedback.fitting.upgrade.LevitationSleeveFitting
                && io.github.soundgoodizerfan.feedback.fitting.upgrade.LevitationSleeves.of(this) == null;
    }

    @Override
    public boolean addUpgrade(io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting upgrade) {
        boolean added = fittings.upgrades().add(upgrade);
        if (added) {
            syncFittings();
            if (level != null && !level.isClientSide)
                io.github.soundgoodizerfan.feedback.core.rotation.RotationPropagator.rebuildFrom(level, worldPosition);
        }
        return added;
    }

    @Override
    public void removeUpgrade(io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting upgrade) {
        io.github.soundgoodizerfan.feedback.fitting.StoredFittable.super.removeUpgrade(upgrade);
        setChanged();
    }

    /** One block entity type serves both the Shaft and the Bearing; the figures live on the block,
     * the same split {@code CogBlockEntity} already uses for its two sizes. */
    @Override
    public Drag getDragSuPerRpm() {
        Drag drag = getBlockState().getBlock() instanceof ShaftBlock shaft
                ? new Drag(figures.get("Drag", shaft.getDragSuPerRpm().suPerRpm()))
                : MachineTuning.SHAFT_DRAG_SU_PER_RPM;
        if (unsupported())
            drag = new Drag(drag.suPerRpm() * MachineTuning.SHAFT_UNSUPPORTED_DRAG_FACTOR);
        float cut = io.github.soundgoodizerfan.feedback.fitting.upgrade.LevitationSleeves.cut(level, worldPosition, this);
        return fitDrag(cut <= 0f ? drag : new Drag(drag.suPerRpm() * (1f - cut)));
    }

    /** A plain shaft in a run of them longer than the support span: no bearing or machine within reach along its axis. A bearing itself is a support. */
    private boolean unsupported() {
        if (level == null || getBlockState().is(io.github.soundgoodizerfan.feedback.registry.FBlocks.BEARING))
            return false;
        var axis = getBlockState().getValue(ShaftBlock.AXIS);
        int run = 1;
        for (var way : new net.minecraft.core.Direction.AxisDirection[] {net.minecraft.core.Direction.AxisDirection.POSITIVE, net.minecraft.core.Direction.AxisDirection.NEGATIVE}) {
            var step = net.minecraft.core.Direction.get(way, axis);
            var at = worldPosition.relative(step);
            while (run <= MachineTuning.SHAFT_SUPPORT_SPAN) {
                var state = level.getBlockState(at);
                if (!(state.getBlock() instanceof ShaftBlock) || state.is(io.github.soundgoodizerfan.feedback.registry.FBlocks.BEARING) || state.getValue(ShaftBlock.AXIS) != axis)
                    break;
                run++;
                at = at.relative(step);
            }
        }
        return run > MachineTuning.SHAFT_SUPPORT_SPAN;
    }

    @Override
    public Inertia getInertia() {
        return fitInertia(getBlockState().getBlock() instanceof ShaftBlock shaft
                ? new Inertia(figures.get("Inertia", shaft.getInertia().suTicksPerRpm()) * condition)
                : RotationTuning.SHAFT_INERTIA);
    }

    /** The rim speed, RPM, a flywheel of cast iron holds without strain. */
    public static Rpm rimLimitRpm(Material metal) {
        float yield = metal.mechanical().yieldStrength().map(St::value).orElse(1f);
        return new Rpm(FTuning.FLYWHEEL_RIM_RPM_PER_ROOT * (float) Math.sqrt(yield / metal.density().muPerMb()));
    }

    @Override
    public Reach reach() {
        return Reach.speed(rim());
    }

    /**
     * The rim speed this flywheel holds without strain: its stamped figure, else cast iron's; a voxel's rim is a quarter of the radius, so it holds
     * as many times the speed. The one answer the strain tick and {@link #reach} both read.
     */
    private float rim() {
        float rim = figures.get("RimRpm", 0f);
        if (rim <= 0f) {
            Material metal = MaterialTable.get().materials().get(Feedback.id("cast_iron"));
            if (metal == null)
                return Reach.UNSTATED;
            rim = rimLimitRpm(metal).value();
        }
        return inVoxel() ? rim * io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity.N : rim;
    }

    public void tickServer() {
        float worn = RimStrain.worn(condition, getRpm().value(), rim(), io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(figures.design()));
        if (worn != condition) {
            condition = worn;
            setChanged();
        }
    }

    @Override
    public float getCondition() {
        return condition;
    }

    @Override
    public void corrode(float amount) {
        condition = Math.max(FTuning.FLYWHEEL_CONDITION_FLOOR, condition - amount);
        setChanged();
    }

    /** Closes {@code by} of the rim's strain (an attuned part's mend, {@code MachineAura}). */
    public void mend(float by) {
        condition = Math.min(1f, condition + by);
        setChanged();
    }

    /** A turning flywheel is working and cannot be measured, like any machine (philosophy 10). */
    @Override
    public boolean isRunning() {
        return isTurning();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        figures.save(tag, registries);
        fittings.save(tag);
        tag.putFloat("Condition", condition);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        figures.load(tag, registries);
        fittings.load(tag, this);
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        figures.set(input.get(FDataComponents.BLOCK_FIGURES.get()), input.get(FModular.BUILD.get()), input.get(FModular.FIGURES.get()));
        condition = input.getOrDefault(FDataComponents.TOOL_CONDITION.get(), 1f);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        figures.collect(components);
        if (condition < 1f)
            components.set(FDataComponents.TOOL_CONDITION.get(), condition);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Condition");
    }
}

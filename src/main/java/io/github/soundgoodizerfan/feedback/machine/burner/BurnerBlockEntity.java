// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.burner;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatedTank;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureStore;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Burns a liquid or gas fuel, pipe-fed, and gives its heat to whatever sits on top of it, the way the
 * firebox does (it is a {@link HeatSource}); the firebox stays the item-fuel one. It names no fuel:
 * whatever arrives, its material's {@code combustion} sets the flame temperature and {@code
 * oxygen_balance} how much oxidiser it brings, a fuel carrying its own burning as if blown. It
 * reaches for fuel from its neighbours and never filters; a fluid that does not burn just sits there.
 * shortcut: no catch-up across unloaded time, and the air an ordinary fuel burns in is assumed.
 */
public class BurnerBlockEntity extends BlockEntity implements HeatSource, io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder {

    private final HeatedTank fuel = new HeatedTank(VesselTuning.BURNER_TANK_MB, this::setChanged);
    private float owed;
    private float flameTu;

    private final FigureStore figures = new FigureStore();

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        figures.set(input.get(FDataComponents.BLOCK_FIGURES.get()), input.get(FModular.BUILD.get()), input.get(FModular.FIGURES.get()));
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        figures.collect(components);
    }

    @Override
    public FigureStore figures() {
        return figures;
    }

    /** The design rides to the client so the casing takes its nozzle metal's colour. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    public BurnerBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.BURNER.get(), pos, state);
    }

    public HeatedTank getFuel() {
        return fuel;
    }

    private Material.Combustion combustion() {
        if (fuel.isEmpty())
            return null;
        Material m = io.github.soundgoodizerfan.feedback.core.fluid.Fluids.material(fuel.getFluid().getFluid());
        return m == null ? null : m.get(MaterialFacets.COMBUSTION).filter(c -> c.flameTemperature().isPresent()).orElse(null);
    }

    @Override
    public Tu getFireTu() {
        return flameTu > 0f ? new Tu(flameTu) : AmbientTable.at(level, worldPosition);
    }

    public void tickServer() {
        if (level == null)
            return;
        HeatSource.radiate(this);
        pull();
        Material.Combustion c = combustion();
        float before = flameTu;
        if (c == null) {
            flameTu = 0f;
        } else {
            float blown = Mth.clamp(c.oxygenBalance(), 0f, 1f);
            flameTu = c.flameTemperature().get().value() * Mth.lerp(blown, 1f, VesselTuning.FULL_AIR_TEMPERATURE_FACTOR) * figures.get("Flame", 1f);
            owed += figures.get("Burn", VesselTuning.BURNER_MB_PER_TICK);
            int drawn = (int) owed;
            owed -= drawn;
            if (drawn > 0)
                fuel.drain(drawn, IFluidHandler.FluidAction.EXECUTE);
        }
        if ((before > 0f) != (flameTu > 0f) && getBlockState().hasProperty(BurnerBlock.LIT))
            io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.setState(this, getBlockState().setValue(BurnerBlock.LIT, flameTu > 0f), 3);
    }

    private void pull() {
        int needed = fuel.getSpace();
        for (Direction face : Direction.values()) {
            if (needed <= 0)
                return;
            IFluidHandler neighbour = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(face),
                    face.getOpposite());
            if (neighbour == null)
                continue;
            FluidStack offered = neighbour.drain(needed, IFluidHandler.FluidAction.SIMULATE);
            int fits = offered.isEmpty() ? 0 : fuel.fill(offered, IFluidHandler.FluidAction.SIMULATE);
            if (fits > 0)
                needed -= fuel.fill(neighbour.drain(offered.copyWithAmount(fits), IFluidHandler.FluidAction.EXECUTE),
                        IFluidHandler.FluidAction.EXECUTE);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        figures.save(tag, registries);
        tag.put("Fuel", fuel.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        figures.load(tag, registries);
        if (tag.contains("Fuel"))
            fuel.readFromNBT(registries, tag.getCompound("Fuel"));
    }
}

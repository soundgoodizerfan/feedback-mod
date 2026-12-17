// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.coolingtower;

import io.github.soundgoodizerfan.feedback.core.multiblock.BoxAssembler;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.column.PetrochemTuning;
import io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryWalls;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A cooling tower (level 3, box mode, open top): the controller is the basin set in the wall, the tower the open-topped room behind it,
 * any blocks that are full cubes. A {@link ThermalBody} that anything can dump heat into (a Heat Exchanger against it); it throws that heat
 * away at {@code CONDUCT x floor area x sqrt(height)} per Tu over the air it cools to: draft is the stack effect, so height counts by its
 * square root. A tower with a hole counts as one block of floor and one of height.
 * <p>
 * Dry, it cools to the air of the place (the dimension's ambient, so in the Nether it throws heat away only to a hot room). With water in the
 * basin it is wet: it cools to a little under the air (more in a humid biome, less in an arid one) and evaporates water for most of the heat,
 * {@code EVAP_SHARE} of it at the boiler's work per mB. Water placed in an ultra-warm dimension boils away at once, so a wet tower there is a dry one.
 */
public class CoolingTowerBlockEntity extends BlockEntity implements ThermalBody {

    private float temperature = ThermalTuning.AMBIENT_TU.value();
    private boolean formed;
    private BlockPos boxMin = BlockPos.ZERO, boxMax = BlockPos.ZERO;
    private int scanIn;
    private float rejected;
    private float owedWater;
    private final FluidTank basin = new FluidTank(CoolingTowerTuning.TANK_MB, stack -> stack.is(FluidTags.WATER)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    public CoolingTowerBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.COOLING_TOWER.get(), pos, state);
    }

    @Override
    public Tu getTemperature() {
        return new Tu(temperature);
    }

    @Override
    public void setTemperature(Tu tu) {
        temperature = tu.value();
    }

    @Override
    public ThermalMass getThermalMass() {
        return CoolingTowerTuning.MASS;
    }

    public IFluidHandler handler() {
        return basin;
    }

    public boolean formed() {
        return formed;
    }

    public int width() {
        return boxMax.getX() - boxMin.getX() + 1;
    }

    public int depth() {
        return boxMax.getZ() - boxMin.getZ() + 1;
    }

    public int height() {
        return boxMax.getY() - boxMin.getY() + 1;
    }

    public int water() {
        return basin.getFluidAmount();
    }

    /** Work a tick thrown away this tick. */
    public float rejected() {
        return rejected;
    }

    /** Whether a plain wall cell: any full cube, or one of the fittings that stand in a box machine's wall. */
    private static Boolean wall(net.minecraft.world.level.Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof SmelteryWalls.Fitting)
            return Boolean.TRUE;
        return !state.isAir() && state.isCollisionShapeFullBlock(level, pos) ? Boolean.TRUE : null;
    }

    private void rescan() {
        var face = getBlockState().getValue(CoolingTowerBlock.FACING);
        var box = BoxAssembler.scan(level, worldPosition.relative(face.getOpposite()), CoolingTowerTuning.MIN_SIDE, CoolingTowerTuning.MAX_SIDE,
                CoolingTowerTuning.MIN_HEIGHT, CoolingTowerTuning.MAX_HEIGHT, CoolingTowerBlockEntity::wall);
        formed = box.formed();
        if (formed) {
            boxMin = box.min();
            boxMax = box.max();
        }
    }

    public void tickServer() {
        if (!(level instanceof ServerLevel server))
            return;
        if (scanIn-- <= 0) {
            scanIn = 20;
            rescan();
        }
        Tu ambientTu = AmbientTable.at(server, worldPosition);
        float ambient = ambientTu.value();
        // Water placed in an ultra-warm dimension boils off at once.
        if (basin.getFluidAmount() > 0 && server.dimensionType().ultraWarm())
            basin.drain(basin.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
        boolean wet = basin.getFluidAmount() > 0;
        float humid = server.getBiome(worldPosition).value().hasPrecipitation() ? 1f : CoolingTowerTuning.DRY_BIOME_SHARE;
        float sink = wet ? ambient - CoolingTowerTuning.WET_DEPRESSION_TU * humid : ambient;
        int area = formed ? width() * depth() : 1;
        int height = formed ? height() : 1;
        float conduct = CoolingTowerTuning.CONDUCT_PER_AREA_ROOT_HEIGHT * area * (float) Math.sqrt(height);
        rejected = Math.max(0f, conduct * (temperature - sink));
        // The air's own drift to ambient, then the tower's draft on top of it.
        Heat.tick(this, ambientTu, ambientTu, false);
        if (rejected > 0f) {
            Heat.warm(this, -rejected);
            if (wet) {
                owedWater += rejected * CoolingTowerTuning.EVAP_SHARE / PetrochemTuning.BOILER_WORK_PER_MB_STEAM;
                int use = (int) owedWater;
                owedWater -= use;
                if (use > 0)
                    basin.drain(use, IFluidHandler.FluidAction.EXECUTE);
            }
            if (formed && server.getGameTime() % 10 == 0 && temperature > ambient + 20f)
                server.sendParticles(ParticleTypes.CLOUD, (boxMin.getX() + boxMax.getX()) / 2.0 + 0.5, boxMax.getY() + 1.2,
                        (boxMin.getZ() + boxMax.getZ()) / 2.0 + 0.5, 3, width() / 4.0, 0.1, depth() / 4.0, 0.02);
        }
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Temperature", temperature);
        tag.put("Basin", basin.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        basin.readFromNBT(registries, tag.getCompound("Basin"));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.lso;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Legendary Survival Overhaul's Heater and Cooler warm and chill only a player's body. Running, they are also sources on Feedback's model:
 * a weak heat, or a cold below the room, that vessels and items beside them read.
 *
 * <p>Taken from Legendary Survival Overhaul: the {@code AbstractThermalBlockEntity} and {@code CoolerBlockEntity} class names and
 * {@code isLit}. Rejected: its code and temperature figures.
 */
@Pseudo
@Mixin(targets = "sfiomn.legendarysurvivaloverhaul.common.blockentities.AbstractThermalBlockEntity", remap = false)
public abstract class ThermalBlockEntityMixin implements HeatSource {

    @Shadow
    public abstract boolean isLit();

    @Inject(method = "serverTick", at = @At("TAIL"), require = 0)
    private static void feedback$radiate(Level level, BlockPos pos, BlockState state, @Coerce BlockEntity self, CallbackInfo ci) {
        ForeignHeat.radiate(self);
    }

    /** The way the block faces: the upper half of the block itself stands where an upward source would put its full heat. */
    @Override
    public Direction heatFacing() {
        for (var property : ((BlockEntity) (Object) this).getBlockState().getProperties())
            if (property instanceof DirectionProperty facing && property.getName().equals("facing"))
                return ((BlockEntity) (Object) this).getBlockState().getValue(facing);
        return Direction.UP;
    }

    @Override
    public Tu getFireTu() {
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null)
            return new Tu(0f);
        Tu room = AmbientTable.at(level);
        if (!isLit())
            return room;
        ForeignHeat.took("Survival Overhaul heater or cooler");
        return self.getClass().getSimpleName().startsWith("Cooler") ? new Tu(room.value() - ForeignHeatTuning.LSO_COOLER_DROP_TU)
                : ForeignHeatTuning.LSO_HEATER_TU;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.twilightforest;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A fire jet burned creatures and nothing else. Here it is a {@link HeatSource} facing up while its flame is out, and at the room's
 * temperature the rest of the time.
 *
 * <p>Taken from Twilight Forest (4.8.3345): the class and method names and the {@code state} property's {@code flame} value.
 */
@Pseudo
@Mixin(targets = "twilightforest.block.entity.FireJetBlockEntity", remap = false)
public abstract class FireJetHeatMixin implements HeatSource {
    @Override
    public Tu getFireTu() {
        BlockEntity self = (BlockEntity) (Object) this;
        BlockState state = self.getBlockState();
        var phase = state.getBlock().getStateDefinition().getProperty("state");
        if (phase != null && state.getValue(phase).toString().equalsIgnoreCase("flame"))
            return ForeignHeatTuning.FIRE_JET_TU;
        return new Tu(self.getLevel() == null ? 20f : AmbientTable.at(self.getLevel(), self.getBlockPos()).value());
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private static void feedback$radiate(Level level, BlockPos pos, BlockState state, @Coerce BlockEntity self, CallbackInfo ci) {
        ForeignHeat.took("Twilight Forest fire jet");
        ForeignHeat.radiate(self);
    }
}

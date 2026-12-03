// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.botania;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Manatide Bellows pushes only vanilla furnaces. While it squeezes it also blows air into a Feedback fire it faces.
 *
 * <p>Taken from Botania: the class name, {@code commonTick} as an injection point and its {@code moving} stroke field. Rejected: its furnace
 * progress push for our fires.
 */
@Pseudo
@Mixin(targets = "org.violetmoon.botania.common.block.entity.mana.BellowsBlockEntity", remap = false)
public abstract class ManatideBellowsMixin {

    /** The stroke's travel this tick; above 0 while squeezing, to a full travel of {@code TRAVEL}. */
    @Shadow
    public float moving;

    private static final float TRAVEL = 0.9F;

    @Inject(method = "commonTick", at = @At("TAIL"), require = 0)
    private static void feedback$blow(Level level, BlockPos pos, BlockState state, @Coerce BlockEntity self, CallbackInfo ci) {
        float travel = ((ManatideBellowsMixin) (Object) self).moving;
        if (travel > 0f && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
            ForeignHeat.blow(level, pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING)),
                    new Mb(ForeignHeatTuning.MANATIDE_BELLOWS_AIR.value() * travel / TRAVEL), "Manatide Bellows");
    }
}

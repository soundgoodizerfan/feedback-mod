// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.aether;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Aether Incubator burns a torch for a timer and hatches an egg once the timer has run its length. Here the lit torch warms the incubator
 * towards a body heat that it keeps for a while after the torch is out; it is a {@link HeatSource} at that temperature, and an egg makes no
 * progress while the incubator is cooler than {@link ForeignHeatTuning#INCUBATOR_MIN_TU}. Fuel buys warmth, never progress.
 *
 * <p>Taken from the Aether: the class name, its {@code serverTick} and the container data it keeps (lit time and incubation progress at
 * slots 0 and 2). Rejected: its fixed incubation time as the only gate.
 */
@Pseudo
@Mixin(targets = "com.aetherteam.aether.blockentity.IncubatorBlockEntity", remap = false)
public abstract class IncubatorWarmMixin implements HeatSource, ForeignHeat.Stepped {

    @Shadow
    protected ContainerData dataAccess;

    /** The incubator's temperature now, or NaN before the first tick (the room). */
    @Unique
    private float feedback$tu = Float.NaN;

    @Unique
    private float feedback$room() {
        Level level = ((BlockEntity) (Object) this).getLevel();
        return level == null ? 20f : AmbientTable.at(level).value();
    }

    @Unique
    private float feedback$now() {
        return Float.isNaN(feedback$tu) ? feedback$room() : feedback$tu;
    }

    @Override
    public Tu getFireTu() {
        return new Tu(feedback$now());
    }

    @Override
    public void feedbackStep(boolean after) {
        ForeignHeat.took("Aether Incubator");
        if (!after) {
            float room = feedback$room(), now = feedback$now();
            boolean lit = dataAccess.get(0) > 0;
            float target = lit ? Math.max(room, ForeignHeatTuning.INCUBATOR_TU.value()) : room;
            float rate = target > now ? ForeignHeatTuning.INCUBATOR_RISE : ForeignHeatTuning.INCUBATOR_FALL;
            feedback$tu = now + (target - now) * rate;
        } else {
            // too cool to hatch: whatever progress the tick made is undone
            if (feedback$now() < ForeignHeatTuning.INCUBATOR_MIN_TU.value())
                dataAccess.set(2, 0);
            ForeignHeat.radiate((BlockEntity) (Object) this);
        }
    }

    @Inject(method = "serverTick", at = @At("HEAD"), require = 0)
    private static void feedback$before(Level level, BlockPos pos, BlockState state, @Coerce BlockEntity self, CallbackInfo ci) {
        ForeignHeat.step(self, false);
    }

    @Inject(method = "serverTick", at = @At("TAIL"), require = 0)
    private static void feedback$after(Level level, BlockPos pos, BlockState state, @Coerce BlockEntity self, CallbackInfo ci) {
        ForeignHeat.step(self, true);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"), require = 0)
    private void feedback$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (!Float.isNaN(feedback$tu))
            tag.putFloat("FeedbackTu", feedback$tu);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"), require = 0)
    private void feedback$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        feedback$tu = tag.contains("FeedbackTu") ? tag.getFloat("FeedbackTu") : Float.NaN;
    }
}

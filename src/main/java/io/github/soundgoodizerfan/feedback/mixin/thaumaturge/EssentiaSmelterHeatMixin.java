// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.thaumaturge;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.bellows.Blown;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.process.Fuel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The essentia smelters (basic, thaumium, void) burn fuel by its burn time and dissolve an item in a time that only bellows change. Here the
 * fuel stays inside and sets a temperature that rises towards the fuel's flame and falls to the room when it is out; the smelter is a
 * {@link HeatSource} at that temperature and takes air from any bellows facing it ({@link Blown}); it dissolves nothing below
 * {@link ForeignHeatTuning#SMELTER_MIN_TU} and works faster the hotter it runs. Fuel buys heat, never progress.
 *
 * <p>Taken from Thaumaturge: the class, field and method names ({@code igniteFuel}, {@code cookTimeFor}, {@code serverTick},
 * {@code fuelRemaining}) as injection points. Rejected: its bellows count, its fixed cook time and its fuel test.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.content.essentia.smeltery.BlockEntitySmelter", remap = false)
public abstract class EssentiaSmelterHeatMixin implements HeatSource, Blown {

    private static final int FUEL_SLOT = 1;

    @Shadow
    public int fuelRemaining;

    @Shadow
    public abstract ItemStackHandler itemSlots();

    /** The fire's temperature now, or NaN before the first tick (the room). */
    @Unique
    private float feedback$tu = Float.NaN;
    /** The flame temperature of the fuel burning. */
    @Unique
    private float feedback$burnTu;
    @Unique
    private float feedback$air;
    @Unique
    private float feedback$draught;
    @Unique
    private ItemStack feedback$lighting = ItemStack.EMPTY;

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
    public void addAir(Mb air) {
        feedback$air = Math.min(VesselTuning.FIREBOX_MAX_AIR.value(), feedback$air + air.value());
    }

    @Inject(method = "igniteFuel", at = @At("HEAD"), require = 0)
    private void feedback$readFuel(Level level, CallbackInfoReturnable<Boolean> cir) {
        feedback$lighting = itemSlots().getStackInSlot(FUEL_SLOT).copy();
    }

    @Inject(method = "igniteFuel", at = @At("RETURN"), require = 0)
    private void feedback$lit(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ())
            feedback$burnTu = Fuel.find(feedback$lighting).map(f -> f.temperature().value()).orElse(ForeignHeatTuning.SMELTER_PLAIN_FUEL_TU.value());
        feedback$lighting = ItemStack.EMPTY;
    }

    @Inject(method = "serverTick", at = @At("HEAD"), require = 0)
    private void feedback$burn(ServerLevel server, BlockPos pos, BlockState state, CallbackInfo ci) {
        ForeignHeat.took("Thaumaturge essentia smelter");
        float room = feedback$room(), now = feedback$now();
        if (fuelRemaining > 0) {
            feedback$draught = Math.min(feedback$air, VesselTuning.FIREBOX_AIR_PER_TICK.value());
            feedback$air -= feedback$draught;
            float blown = Mth.clamp(feedback$draught / VesselTuning.FIREBOX_AIR_PER_TICK.value(), 0f, 1f);
            // air multiplies the fuel's own flame, as in a firebox: a cool fuel blown hard is still a cool fire
            float target = Math.max(room, feedback$burnTu * Mth.lerp(blown, 1f, VesselTuning.FULL_AIR_TEMPERATURE_FACTOR));
            feedback$tu = now + (target - now) * ForeignHeatTuning.SMELTER_RISE;
        } else {
            feedback$draught = 0f;
            feedback$air = 0f;
            feedback$tu = Math.max(room, now - (now - room) * ForeignHeatTuning.SMELTER_FALL);
        }
    }

    @Inject(method = "serverTick", at = @At("TAIL"), require = 0)
    private void feedback$radiate(ServerLevel server, BlockPos pos, BlockState state, CallbackInfo ci) {
        ForeignHeat.radiate((BlockEntity) (Object) this);
    }

    /** The time to dissolve {@code points} of essentia: none below the least heat, the book's own at the reference heat, shorter hotter. */
    @Inject(method = "cookTimeFor", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$byHeat(int points, CallbackInfoReturnable<Integer> cir) {
        float now = feedback$now();
        if (now < ForeignHeatTuning.SMELTER_MIN_TU.value()) {
            cir.setReturnValue(Integer.MAX_VALUE / 4);
            return;
        }
        float base = points * 2f;
        cir.setReturnValue(Math.max(1, Math.round(base * ForeignHeatTuning.SMELTER_REFERENCE_TU.value() / now)));
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"), require = 0)
    private void feedback$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (!Float.isNaN(feedback$tu))
            tag.putFloat("FeedbackTu", feedback$tu);
        tag.putFloat("FeedbackBurnTu", feedback$burnTu);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"), require = 0)
    private void feedback$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        feedback$tu = tag.contains("FeedbackTu") ? tag.getFloat("FeedbackTu") : Float.NaN;
        feedback$burnTu = tag.contains("FeedbackBurnTu") ? tag.getFloat("FeedbackBurnTu") : ForeignHeatTuning.SMELTER_PLAIN_FUEL_TU.value();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.twilightforest;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.Fuel;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The cinder furnace smelts by recipe, faster and with extra output for every cinder log beside it. Here its fuel sets a temperature that
 * rises towards the flame and falls to the room when it is out, cinder logs beside it make the fire hotter, and the heat decides what it makes.
 *
 * <p>Taken from Twilight Forest (4.8.3345): the class and method names as injection points and its count of cinder logs. Rejected: speed and
 * output bought with logs.
 */
@Pseudo
@Mixin(targets = "twilightforest.block.entity.CinderFurnaceBlockEntity", remap = false)
public abstract class CinderFurnaceMixin extends AbstractFurnaceBlockEntity implements HeatSource, ForeignHeat.Stepped {
    protected CinderFurnaceMixin(BlockEntityType<?> type, BlockPos pos, BlockState state, RecipeType<? extends AbstractCookingRecipe> recipeType) {
        super(type, pos, state, recipeType);
    }

    @Shadow
    private int countNearbyLogs(Level level) {
        throw new AssertionError();
    }

    /** The furnace's temperature now, or NaN before the first tick (the room). */
    @Unique
    private float feedback$tu = Float.NaN;

    /** The flame temperature of the fuel burning. */
    @Unique
    private float feedback$burnTu = ForeignHeatTuning.SMELTER_PLAIN_FUEL_TU.value();

    @Unique
    private float feedback$room() {
        Level level = getLevel();
        return level == null ? 20f : AmbientTable.at(level, getBlockPos()).value();
    }

    @Unique
    private boolean feedback$lit() {
        return dataAccess.get(0) > 0;
    }

    @Unique
    private static float feedback$flame(ItemStack fuel) {
        return Fuel.find(fuel).map(f -> f.temperature().value()).orElse(ForeignHeatTuning.SMELTER_PLAIN_FUEL_TU.value());
    }

    @Override
    public Tu getFireTu() {
        return new Tu(Float.isNaN(feedback$tu) ? feedback$room() : feedback$tu);
    }

    @Override
    public void feedbackStep(boolean after) {
        if (after) {
            ForeignHeat.radiate(this);
            return;
        }
        ForeignHeat.took("Twilight Forest cinder furnace");
        float room = feedback$room(), now = getFireTu().value();
        if (feedback$lit()) {
            float target = Math.max(room, feedback$burnTu + ForeignHeatTuning.CINDER_LOG_TU * countNearbyLogs(getLevel()));
            feedback$tu = now + (target - now) * ForeignHeatTuning.SMELTER_RISE;
        } else {
            // what is in the fuel slot now is what the tick may light
            if (!getItem(1).isEmpty())
                feedback$burnTu = feedback$flame(getItem(1));
            feedback$tu = now + (room - now) * ForeignHeatTuning.SMELTER_FALL;
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private static void feedback$before(Level level, BlockPos pos, BlockState state, @Coerce BlockEntity self, CallbackInfo ci) {
        if (!level.isClientSide)
            ForeignHeat.step(self, false);
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private static void feedback$after(Level level, BlockPos pos, BlockState state, @Coerce BlockEntity self, CallbackInfo ci) {
        if (!level.isClientSide)
            ForeignHeat.step(self, true);
    }

    /** Burning, the furnace works what its heat works; out, it lights for whatever its fuel's flame could work, or it would never warm up. */
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"), require = 0)
    private static Optional<?> feedback$byHeat(RecipeManager recipes, RecipeType<?> type, RecipeInput input, Level level,
                                               Level tickLevel, BlockPos pos, BlockState state, @Coerce BlockEntity self) {
        CinderFurnaceMixin furnace = (CinderFurnaceMixin) (Object) self;
        Tu at = furnace.feedback$lit() ? furnace.getFireTu() : new Tu(furnace.feedback$burnTu);
        return ForeignHeat.smeltsAt(level, input.getItem(0), at, "Twilight Forest cinder furnace")
                .map(r -> new RecipeHolder<>(Feedback.id("heat_stand_in"), r));
    }

    /** Cinder logs give heat, never speed and never a second ingot. */
    @Inject(method = {"getCurrentMultiplier", "getCurrentMaxSmeltMultiplier"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$once(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(1);
    }

    // the cinder furnace does not declare these (the vanilla furnace does), so they are overridden here and call up
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!Float.isNaN(feedback$tu))
            tag.putFloat("FeedbackTu", feedback$tu);
        tag.putFloat("FeedbackBurnTu", feedback$burnTu);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        feedback$tu = tag.contains("FeedbackTu") ? tag.getFloat("FeedbackTu") : Float.NaN;
        if (tag.contains("FeedbackBurnTu"))
            feedback$burnTu = tag.getFloat("FeedbackBurnTu");
    }
}

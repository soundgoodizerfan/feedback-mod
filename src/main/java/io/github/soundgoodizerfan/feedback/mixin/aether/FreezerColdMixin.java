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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

/**
 * The Aether Freezer burns icestone for a timer and freezes at a fixed speed. Here the burning icestone chills the freezer towards a cold
 * below the room, which it keeps for a while after the icestone is out; the freezer is a {@link HeatSource} at that temperature (the cold
 * {@link HeatSource#coldAt} reads) and freezes nothing while it is warmer than the freezing point of water. Fuel buys cold, never progress.
 *
 * <p>Taken from the Aether: the class name and the vanilla furnace container data it keeps (lit time and cooking progress at slots 0 and 2).
 * Rejected: its fixed freezing time and its fuel as the only gate.
 */
@Pseudo
@Mixin(targets = "com.aetherteam.aether.blockentity.FreezerBlockEntity", remap = false)
public abstract class FreezerColdMixin extends AbstractFurnaceBlockEntity implements HeatSource, ForeignHeat.Stepped {

    protected FreezerColdMixin(BlockEntityType<?> type, BlockPos pos, BlockState state, RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> recipeType) {
        super(type, pos, state, recipeType);
    }

    /** The freezer's temperature now, or NaN before the first tick (the room). */
    @Unique
    private float feedback$tu = Float.NaN;

    @Unique
    private float feedback$room() {
        Level level = getLevel();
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
        ForeignHeat.took("Aether Freezer");
        if (!after) {
            float room = feedback$room(), now = feedback$now();
            boolean lit = dataAccess.get(0) > 0;
            float target = lit ? Math.min(room, ForeignHeatTuning.FREEZER_COLD_TU.value()) : room;
            float rate = target < now ? ForeignHeatTuning.FREEZER_CHILL : ForeignHeatTuning.FREEZER_WARM;
            feedback$tu = now + (target - now) * rate;
        } else {
            // too warm to freeze: whatever progress the tick made is undone
            if (feedback$now() > ForeignHeatTuning.FREEZES_TU.value())
                dataAccess.set(2, 0);
            ForeignHeat.radiate(this);
        }
    }

    // the freezer does not declare these (the vanilla furnace does), so they are overridden here and call up
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!Float.isNaN(feedback$tu))
            tag.putFloat("FeedbackTu", feedback$tu);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        feedback$tu = tag.contains("FeedbackTu") ? tag.getFloat("FeedbackTu") : Float.NaN;
    }
}

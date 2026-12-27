// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.thaumaturge;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The crucible heats over a tag of blocks, on or off. Here it heats when the temperature that reaches it boils water, faster
 * the hotter that is ({@link ForeignHeat#boilRate}).
 *
 * <p>Taken from Thaumaturge: the class and method names and its tag test and {@code heat} as injection points. Rejected: its code and the tag list.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.content.crucible.BlockEntityCrucible", remap = false)
public abstract class CrucibleHeatMixin extends BlockEntity {

    protected CrucibleHeatMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Steps of warming this tick: none, one or two, spread so they add up to the boiling rate. */
    @Unique
    private int feedback$beats;

    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"), require = 0)
    private boolean feedback$boils(BlockState below, TagKey<Block> tag) {
        ForeignHeat.took("Thaumaturge Crucible");
        if (level == null)
            return false;
        feedback$beats = ForeignHeat.beats(level.getGameTime(), ForeignHeat.boilRate(level, getBlockPos()));
        return ForeignHeat.boils(level, getBlockPos());
    }

    /** The read in {@code heat++}: the crucible adds its one after this, and 200 is its hottest. */
    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD",
            target = "Lcom/leclowndu93150/thaumaturge/content/crucible/BlockEntityCrucible;heat:S", opcode = Opcodes.GETFIELD, ordinal = 4), require = 0)
    private short feedback$warms(short heat) {
        return (short) Math.min(199, heat + feedback$beats - 1);
    }
}

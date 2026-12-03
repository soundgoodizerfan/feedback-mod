// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.thaumaturge;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The crucible heats over a tag of blocks, on or off. Here it heats when the temperature that reaches it boils water.
 *
 * <p>Taken from Thaumaturge: the class and method names and its tag test as an injection point. Rejected: its code and the tag list.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.content.crucible.BlockEntityCrucible", remap = false)
public abstract class CrucibleHeatMixin extends BlockEntity {

    protected CrucibleHeatMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"), require = 0)
    private boolean feedback$boils(BlockState below, TagKey<Block> tag) {
        ForeignHeat.took("Thaumaturge Crucible");
        return level != null && ForeignHeat.boils(level, getBlockPos());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.thaumaturge;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The Thaumatorium looks two blocks down for a tagged heat block. Here the temperature that reaches its lower block must boil water,
 * and it draws essentia and finishes its work faster the hotter that is ({@link ForeignHeat#boilRate}).
 *
 * <p>Taken from Thaumaturge: the class and method names and its tag test and the {@code work} call as injection points. Rejected: its code and the tag list.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.content.essentia.thaumatorium.BlockEntityThaumatorium", remap = false)
public abstract class ThaumatoriumHeatMixin extends BlockEntity {

    protected ThaumatoriumHeatMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Its own work turns so far: they come every few ticks, so the game clock would count them unevenly. */
    @Unique
    private long feedback$turns;

    @Redirect(method = "refresh", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"), require = 0)
    private boolean feedback$boils(BlockState below, TagKey<Block> tag) {
        ForeignHeat.took("Thaumatorium");
        return level != null && ForeignHeat.boils(level, getBlockPos().below());
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lcom/leclowndu93150/thaumaturge/content/essentia/thaumatorium/BlockEntityThaumatorium;work(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)V"), require = 0)
    private void feedback$works(@Coerce BlockEntity self, ServerLevel server, BlockPos pos, Operation<Void> original) {
        int beats = ForeignHeat.beats(++feedback$turns, ForeignHeat.boilRate(server, pos.below()));
        for (int i = 0; i < beats; i++)
            original.call(self, server, pos);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import io.github.soundgoodizerfan.feedback.vehicle.micro.Welds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every move between world and body (Lift, joints, salvage, a body splitting) goes through here; welds go too. */
@Mixin(value = SubLevelAssemblyHelper.class, remap = false)
public abstract class SubLevelAssemblyMixin {

    @Inject(method = "moveBlocks", at = @At("HEAD"))
    private static void feedback$moveWelds(ServerLevel level, SubLevelAssemblyHelper.AssemblyTransform transform,
            Iterable<BlockPos> blocks, CallbackInfo callback) {
        Welds.moved(level, transform, blocks);
        // Mounted instruments ride their blocks, turned as they are.
        java.util.Map<BlockPos, BlockPos> moves = new java.util.HashMap<>();
        for (BlockPos pos : blocks)
            moves.put(pos.immutable(), transform.apply(pos));
        io.github.soundgoodizerfan.feedback.fitting.mount.InstrumentStore.moved(level, transform.getLevel(), moves, transform.getRotation());
    }

    /** Prototype marks live in the chunk, and the chunks of a new body exist only once the blocks are in it. */
    @Inject(method = "moveBlocks", at = @At("RETURN"))
    private static void feedback$movePrototypes(ServerLevel level, SubLevelAssemblyHelper.AssemblyTransform transform,
            Iterable<BlockPos> blocks, CallbackInfo callback) {
        io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.moved(level, transform.getLevel(), blocks, transform::apply);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.jade;

import io.github.soundgoodizerfan.feedback.compat.Interop;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;

/**
 * Jade's mod name callback is asked for items only; a placed block or a creature takes its name straight from its registry id (read in
 * the 15.10 bytecode). So the two that skip the callback answer with the compat name here.
 */
@Pseudo
@Mixin(targets = "snownee.jade.util.ModIdentification", remap = false)
public abstract class ModNameMixin {

    @Inject(method = "getModName(Lnet/minecraft/world/level/block/Block;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true, require = 0)
    private static void feedback$compatBlock(Block block, CallbackInfoReturnable<String> cir) {
        String name = Interop.brand(block);
        if (name != null)
            cir.setReturnValue(name);
    }

    @Inject(method = "getModName(Lnet/minecraft/world/entity/Entity;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true, require = 0)
    private static void feedback$compatCreature(Entity entity, CallbackInfoReturnable<String> cir) {
        String name = Interop.brand(entity.getType());
        if (name != null)
            cir.setReturnValue(name);
    }
}

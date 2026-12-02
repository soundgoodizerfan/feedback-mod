// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import io.github.soundgoodizerfan.feedback.compat.goety.GoetyRituals;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Goety's ritual structure test, for the three craft types whose blocks Feedback replaced (forge, magic, geoturgy): it tests vanilla
 * classes ({@code FurnaceBlock}, {@code EnchantingTableBlock}, {@code SmithingTableBlock}) which Feedback's blocks do not extend. The
 * test is re-run over block tags ({@link GoetyRituals}); every other craft type is left to Goety. A mixin, not an {@code addRitualType}
 * call, so Goety's own types need no compile dependency and an addon overriding the same key cannot undo it.
 *
 * <p>Taken from Goety (MIT part): the counts and ranges of the three structure tests, and its lang keys for the failure messages.
 * Rejected: the vanilla-class tests, and its ritual type registry.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.ritual.RitualRequirements", remap = false)
public abstract class RitualStructuresMixin {

    @Shadow
    public static int range() {
        throw new AssertionError();
    }

    @Inject(method = "getStructures(Ljava/lang/String;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void feedback$structures(String craftType, @Nullable Player player, BlockPos pos, Level level, CallbackInfoReturnable<Boolean> cir) {
        Boolean answer = GoetyRituals.structures(craftType, player, pos, level, range());
        if (answer != null)
            cir.setReturnValue(answer);
    }
}

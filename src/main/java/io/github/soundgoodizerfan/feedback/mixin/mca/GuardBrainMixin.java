// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.mca;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import io.github.soundgoodizerfan.feedback.compat.mca.GuardGunBehavior;
import io.github.soundgoodizerfan.feedback.compat.mca.McaCompat;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCA's guard core behaviours: the Feedback gun behaviour goes in just ahead of its {@code BowTask}, at the same priority, so a guard
 * with a gun, a target and rounds shoots, and with none of those MCA's own tasks run as before.
 *
 * <p>Taken from MCA: {@code VillagerTasksMCA.getGuardCorePackage} and the {@code BowTask} class name (pinned to the 1.21.1 branch,
 * {@code require = 0} so a rename only loses the hook). Rejected: the rest of the package, its movement and melee tasks.
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.ai.brain.VillagerTasksMCA", remap = false)
public abstract class GuardBrainMixin {

    @Inject(method = "getGuardCorePackage", at = @At("RETURN"), cancellable = true, require = 0)
    private static void feedback$gun(@org.spongepowered.asm.mixin.injection.Coerce Object villager,
                                     CallbackInfoReturnable<ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>>> cir) {
        ImmutableList.Builder<Pair<Integer, ? extends BehaviorControl<? super Villager>>> out = ImmutableList.builder();
        boolean put = false;
        for (var p : cir.getReturnValue()) {
            if (!put && p.getSecond().getClass().getSimpleName().equals("BowTask")) {
                out.add(Pair.of(p.getFirst(), new GuardGunBehavior()));
                put = true;
            }
            out.add(p);
        }
        if (put) {
            McaCompat.applied("guard core package carries the gun behaviour");
            cir.setReturnValue(out.build());
        }
    }
}

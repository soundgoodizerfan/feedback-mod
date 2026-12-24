// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.townstead;

import java.util.ArrayList;
import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Townstead opens the Cook and the kitchens only when one of four named cooking mods is installed, and the climate stores only beside three
 * temperature mods. Feedback cooks and heats, so it joins both lists as they are built.
 *
 * <p>Taken from Townstead: the class and the order of its two lists (0.8.2; {@code require = 0} so a change only loses the hook). Rejected: gating by
 * mod id, which the lists keep for everyone else.
 */
@Pseudo
@Mixin(targets = "com.aetherianartificer.townstead.compat.ModCompat", remap = false)
public abstract class ProvidersMixin {

    @ModifyExpressionValue(method = "<clinit>", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/util/List;of(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/util/List;"))
    private static List<String> feedback$kitchen(List<String> original) {
        return feedback$join(original, "farmersdelight", "Feedback opens the kitchens and the Cook");
    }

    @ModifyExpressionValue(method = "<clinit>", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/util/List;of(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/util/List;"))
    private static List<String> feedback$climate(List<String> original) {
        return feedback$join(original, "cold_sweat", "Feedback opens the climate stores");
    }

    /** Adds Feedback when the list is the one expected (it names {@code marker}), so a reordered class changes nothing. */
    @Unique
    private static List<String> feedback$join(List<String> list, String marker, String what) {
        if (!list.contains(marker))
            return list;
        List<String> out = new ArrayList<>(list);
        out.add(Feedback.MOD_ID);
        TownsteadCompat.applied(what);
        return List.copyOf(out);
    }
}

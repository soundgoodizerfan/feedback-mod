// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.item.ItemStack;

/**
 * The colour of an attuned stack's glint: the average of the element colours of every attunement acting on it, each weighted by its
 * acting level, on the mirror side's colour where the level is negative. 0 for a stack nothing acts on (no glint of ours).
 */
public final class AttunedTint {

    private AttunedTint() {
    }

    /** Last design resolved, by identity: a hovered or held stack asks every frame, and a design's hash is deep. */
    private record Memo(Object key, int tint) {
    }

    private static volatile Memo memo = new Memo(null, 0);

    /** Forget the memo: the materials or effects it was worked out from were reloaded ({@link AttunementField#clear}). */
    public static void clear() {
        memo = new Memo(null, 0);
    }

    /** The glint colour (0xRRGGBB, never 0) of {@code stack}, or 0 when no attunement acts on it. */
    public static int of(ItemStack stack) {
        if (stack.isEmpty())
            return 0;
        var design = ModularStacks.build(stack);
        if (design != null) {
            Memo m = memo;
            if (m.key() == design)
                return m.tint();
            long[] sum = new long[4];
            for (var part : AttunementField.of(design).parts())
                add(sum, part.acting());
            int tint = colour(sum);
            memo = new Memo(design, tint);
            return tint;
        }
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (made == null || made.attuned().isEmpty())
            return 0;
        var materials = MaterialIngredient.materialsNow();
        long[] sum = new long[4];
        add(sum, AttunementField.single(made.attuned(), materials.get(made.material()), materials).acting());
        return colour(sum);
    }

    private static void add(long[] sum, Map<Attunements.Effect, Integer> acting) {
        for (Map.Entry<Attunements.Effect, Integer> e : acting.entrySet()) {
            int level = e.getValue();
            int rgb = e.getKey().element().colour(level < 0);
            int w = Math.abs(level);
            sum[0] += (long) (rgb >> 16 & 255) * w;
            sum[1] += (long) (rgb >> 8 & 255) * w;
            sum[2] += (long) (rgb & 255) * w;
            sum[3] += w;
        }
    }

    private static int colour(long[] sum) {
        if (sum[3] == 0)
            return 0;
        return (int) (sum[0] / sum[3]) << 16 | (int) (sum[1] / sum[3]) << 8 | (int) (sum[2] / sum[3]);
    }
}

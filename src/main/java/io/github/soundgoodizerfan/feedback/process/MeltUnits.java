// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * A melt amount as the pieces it would cast into: blocks, ingots, nuggets, then the mB left over, from the forms the melt's own
 * material has (the lookup the basin's block form uses), never a per-fluid table. A melt with no material, or no such forms, is
 * plain mB. No motes: a mote is a cut piece, not a cast one.
 */
public final class MeltUnits {

    private static final String[] FORMS = {"block", "ingot", "nugget"};

    private MeltUnits() {
    }

    /** {@code mb} of {@code fluid} as "1 block, 3 ingots, 4 nuggets, 8 mB", skipping parts that are zero. */
    public static Component of(Fluid fluid, int mb) {
        var melt = CastingTable.get().melt(new FluidStack(fluid, 1));
        var forms = melt.map(m -> m.material().items(m.id())).orElse(java.util.Map.of());
        MutableComponent out = null;
        int left = mb;
        for (int i = 0; i < FORMS.length; i++) {
            // Each form's volume from its form type, the one owner of it.
            var type = io.github.soundgoodizerfan.feedback.registry.FormItems.types().get(FORMS[i]);
            int size = type == null ? 0 : type.mb();
            if (size <= 0 || !forms.containsKey(FORMS[i]) || left < size)
                continue;
            int n = left / size;
            left -= n * size;
            out = join(out, Component.translatable("unit.feedback.melt." + FORMS[i] + (n == 1 ? "" : "s"), n));
        }
        if (left > 0 || out == null)
            out = join(out, Component.translatable("unit.feedback.melt.mb", left));
        return out;
    }

    private static MutableComponent join(MutableComponent to, Component part) {
        return to == null ? part.copy() : to.append(Component.translatable("unit.feedback.melt.sep")).append(part);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * How soft a telescope's view is: the baked blur, which is the objective's power against how strongly its material bends light.
 * One entry point for the haze, the camera and the planet study.
 */
public final class TelescopeFocus {

    private TelescopeFocus() {
    }

    /** The blur of {@code telescope} in {@code level}, 0 (sharp) to 1 (smudge). */
    public static float blur(ItemStack telescope, Level level) {
        ModularFigures f = ModularStacks.figures(telescope);
        return f == null ? 0f : f.get(Fig.TELESCOPE_BLUR);
    }
}

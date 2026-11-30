// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.combat.tether.PlantedPickBlock;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;

/**
 * The war pick: used on a wall's face it is driven in and left there, a step to stand on and an anchor a line can be
 * tied to ({@link PlantedPickBlock}). The wielder is without it until it is pulled out.
 */
public final class PlantedPickTrait implements ModularTrait {

    @Override
    public InteractionResult useOn(UseOnContext context, Params params) {
        return PlantedPickBlock.plant(context);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/** Something that holds food while it cooks (a skillet, a campfire, a kiln car, any heat vessel): what a Cook Probe reads, piece by piece. */
public interface CookingHolder {

    /** The pieces held now, empties included; none when the charge is out of reach (a shut lid). */
    List<ItemStack> cookingPieces();
}

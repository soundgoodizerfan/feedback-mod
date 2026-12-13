// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.upgrade;

import io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.world.item.ItemStack;

/**
 * A colour screen fitted to a Computer: its Desktop draws in the theme's full palette instead of one phosphor tint. One per Computer;
 * stateless, the holder persists a flag.
 */
public class ColourScreenFitting implements UpgradeFitting {

    @Override
    public ItemStack getPickItem() {
        return new ItemStack(FItems.COLOUR_SCREEN.get());
    }
}

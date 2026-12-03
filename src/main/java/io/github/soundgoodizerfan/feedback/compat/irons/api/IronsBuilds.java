// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;

import net.minecraft.world.item.ItemStack;

/** What Iron's has to put on a modular build each time it is written. Reached by method handle from {@code compat/irons/IronsGear}. */
public final class IronsBuilds {

    private IronsBuilds() {
    }

    public static void written(ItemStack stack, ModularDesign design) {
        IronsRelics.imbue(stack, design);
        IronsSpellGun.slot(stack);
        if (stack.getItem() instanceof IronsBook)
            IronsBook.fit(stack, design);
    }
}

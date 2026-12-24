// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import net.minecraft.tags.EntityTypeTags;

/** Bane of Arthropods, a proper name: {@code bane} on what strikes cuts deeper into them; at a machine see {@link MachineAura}. */
public final class BaneKinds {

    private BaneKinds() {
    }

    public static void register() {
        AttunementKinds.onStrike("bane", (event, a) -> {
            if (event.getEntity().getType().is(EntityTypeTags.ARTHROPOD))
                event.setAmount(event.getAmount() + a.level() * ModularTuning.PERK_DAMAGE_PER_LEVEL);
        });
    }
}

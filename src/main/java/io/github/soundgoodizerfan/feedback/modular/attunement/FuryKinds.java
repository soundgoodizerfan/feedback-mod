// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import net.minecraft.world.entity.LivingEntity;

/**
 * {@code fury} (Berserker's Fury, which spent health for strength): a blow struck with the part lands harder, and the wielder pays for it in
 * health. The cost is a flat share per level, never lethal (the wielder is left at least one point). The part is made brittle by the
 * row's flaw, the trade the effect stands for. On a machine head the same pull shows as a deeper cut that loads the machine more
 * ({@link MachineKinds}).
 */
public final class FuryKinds {

    /** Extra damage and the wielder's health cost per level (placeholders, invented). */
    private static final float DAMAGE_PER_LEVEL = 2f, COST_PER_LEVEL = 0.5f;

    private FuryKinds() {
    }

    public static void register() {
        onStrike("fury", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof LivingEntity wielder))
                return;
            event.setAmount(event.getAmount() + a.level() * DAMAGE_PER_LEVEL);
            float cost = a.level() * COST_PER_LEVEL;
            if (wielder.getHealth() > 1f)
                wielder.setHealth(Math.max(1f, wielder.getHealth() - cost));
        });
    }
}

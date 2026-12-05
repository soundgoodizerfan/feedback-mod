// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import net.minecraft.world.entity.LivingEntity;

/**
 * {@code temper} is its mirror: each blow lands softer and heals the holder a little.
 * {@code fury} (Berserker's Fury, which spent health for strength): a blow struck with the part lands harder, and the wielder pays for it in
 * health. The cost is a flat share per level, never lethal (the wielder is left at least one point). The part is made brittle by the
 * row's flaw, the trade the effect stands for. On a machine head the same pull shows as a deeper cut that loads the machine more
 * ({@link MachineKinds}).
 */
public final class FuryKinds {

    /** Extra damage and the wielder's health cost per level (placeholders, invented). */
    private static final float DAMAGE_PER_LEVEL = 2f, COST_PER_LEVEL = 0.5f;
    /** Temper, the flip: damage each level takes off a blow (never below a quarter of it), and the health it gives the holder back. */
    private static final float SOFTEN_PER_LEVEL = 2f, SOFTEN_FLOOR = 0.25f, MEND_PER_LEVEL = 0.5f;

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
        // Temper: the exact flip. Each blow lands softer and the holder is the better for it.
        onStrike("temper", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof LivingEntity wielder))
                return;
            event.setAmount(Math.max(event.getAmount() * SOFTEN_FLOOR, event.getAmount() - a.level() * SOFTEN_PER_LEVEL));
            if (wielder.getHealth() < wielder.getMaxHealth())
                wielder.heal(a.level() * MEND_PER_LEVEL);
        });
    }
}

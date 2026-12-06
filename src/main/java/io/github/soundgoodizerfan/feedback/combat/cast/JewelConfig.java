// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server settings of the ring and bangle casts (feedback-jewels.toml). */
public final class JewelConfig {

    private JewelConfig() {
    }

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue USE_MANA = B
            .comment("Whether a cast may be paid in mana instead of the wearer's experience, when Iron's Spells 'n Spellbooks or Ars Nouveau is installed.",
                    "The pool is the one Ars 'n Spells prefers (its mana_unification_mode: ars_primary bills Ars Nouveau, every other mode Iron's), else whichever of the two is installed.",
                    "A wearer short of mana pays in experience as before.")
            .define("useMana", true);

    public static final ModConfigSpec.IntValue MANA_PER_EXPERIENCE = B
            .comment("Mana a cast takes for each point of experience it would cost.")
            .defineInRange("manaPerExperience", 10, 1, 1000);

    public static final ModConfigSpec SPEC = B.build();
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.Transient;
import net.minecraft.server.level.ServerPlayer;
import java.util.Set;

/** Double Down (Heavy, always on): a big cast that misses or is blocked makes the next one stronger for a moment, and missing that one too staggers its fighter. */
final class DoubleDown {

    /** The casts that commit to one blow. */
    private static final Set<String> BIG = Set.of("uppercut", "slam", "home_run", "leave_it_in", "pile_driver");

    /** The tick each fighter's miss is owed until. Whether a running cast is doubled is the act's own ({@link Casts#doubled}), so no other press can end it. */
    private static final Transient<Long> OWED = Transient.create();

    private DoubleDown() {
    }

    /** Takes what {@code p} is owed for {@code cast}: null if nothing, else until when, for {@link #giveBack}. */
    static Long take(ServerPlayer p, String cast) {
        Long until = BIG.contains(cast) ? OWED.get(p.getUUID()) : null;
        if (until == null || p.level().getGameTime() >= until || !Skills.unlocked(p, SkillKey.DOUBLE_DOWN))
            return null;
        OWED.remove(p.getUUID());
        return until;
    }

    /** The cast {@link #take} was for was refused. */
    static void giveBack(ServerPlayer p, Long owed) {
        if (owed != null)
            OWED.put(p.getUUID(), owed);
    }

    /** {@code p}'s big cast, running now, hit nobody, or a guard. */
    static void missed(ServerPlayer p) {
        if (Casts.doubled(p))
            CombatTicker.hold(p, HeavyTuning.DOUBLE_STAGGER, ParryTuning.STAGGER_SLOW);
        else if (Skills.unlocked(p, SkillKey.DOUBLE_DOWN))
            OWED.put(p.getUUID(), p.level().getGameTime() + HeavyTuning.DOUBLE_TICKS);
    }
}

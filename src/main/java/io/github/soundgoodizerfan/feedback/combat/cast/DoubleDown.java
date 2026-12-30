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

    /** The tick each fighter's miss is owed until, and who has a doubled cast running. */
    private static final Transient<Long> OWED = Transient.create();
    private static final Transient<Boolean> DOUBLED = Transient.create();

    private DoubleDown() {
    }

    /** What {@code cast} is worth for {@code p} now. */
    static float power(ServerPlayer p, String cast) {
        Long until = OWED.get(p.getUUID());
        return until != null && BIG.contains(cast) && p.level().getGameTime() < until && Skills.unlocked(p, SkillKey.DOUBLE_DOWN) ? HeavyTuning.DOUBLE_POWER : 1f;
    }

    /** A big cast starts at {@code power}, from {@link #power}. */
    static void start(ServerPlayer p, String cast, float power) {
        if (!BIG.contains(cast))
            return;
        OWED.remove(p.getUUID());
        if (power > 1f) {
            DOUBLED.put(p.getUUID(), true);
            CastFx.pulse(p.serverLevel(), p.position().add(0, 1, 0), net.minecraft.world.phys.Vec3.ZERO, CastFx.GOLD, 1.2f, 6);
        } else {
            DOUBLED.remove(p.getUUID());
        }
    }

    static void landed(ServerPlayer p) {
        DOUBLED.remove(p.getUUID());
    }

    /** {@code p}'s big cast hit nobody, or a guard. */
    static void missed(ServerPlayer p) {
        if (DOUBLED.get(p.getUUID()) != null) {
            DOUBLED.remove(p.getUUID());
            CombatTicker.hold(p, HeavyTuning.DOUBLE_STAGGER, ParryTuning.STAGGER_SLOW);
        } else if (Skills.unlocked(p, SkillKey.DOUBLE_DOWN)) {
            OWED.put(p.getUUID(), p.level().getGameTime() + HeavyTuning.DOUBLE_TICKS);
        }
    }
}

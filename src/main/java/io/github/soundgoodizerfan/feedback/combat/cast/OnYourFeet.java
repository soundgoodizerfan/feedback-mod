// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** On Your Feet: ends the stagger of the ally looked at, or a grab or rope on them; with none in need, the fighter's own, for more stamina. */
final class OnYourFeet {

    private OnYourFeet() {
    }

    private static boolean down(LivingEntity e) {
        return CombatState.of(e).phase() == CombatPhase.STAGGER || e.hasData(FCombat.TETHERS) && Brace.roped(e);
    }

    static boolean act(ServerPlayer p) {
        LivingEntity who = Casts.friend(p, RallyTuning.FEET_REACH, e -> Allies.tends(p, e) && down(e));
        if (who == null) {
            who = p;
            if (!down(p))
                return Casts.refuse(p, "on_your_feet");
            if (Stamina.get(p) < RallyTuning.FEET_COST + RallyTuning.FEET_SELF || !Stamina.spend(p, RallyTuning.FEET_SELF))
                return Casts.refuse(p, "on_your_feet_tired");
        }
        if (who.hasData(FCombat.TETHERS))
            Brace.free(p, who);
        CombatTicker.rise(who);
        Vec3 at = who.position().add(0, 1, 0);
        CastFx.column(p.serverLevel(), who.position(), CastFx.GOLD, 1.8f, 8);
        CastFx.pulse(p.serverLevel(), at, Vec3.ZERO, CastFx.GOLD, 1.1f, 7);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_SURGE.get(), 0.9f, 1.3f);
        return true;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Exhaust Seal: a {@link Cauterize} on the thrusters' exhaust, for the hurt body the fighter may tend and looks at, else for themselves. Whoever is healed takes the burn. */
final class ExhaustSeal {

    private ExhaustSeal() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity friend = Casts.friend(p, RallyTuning.SEAL_REACH, e -> hurt(e) && Allies.tends(p, e));
        LivingEntity t = friend != null ? friend : p;
        if (!hurt(t))
            return Casts.refuse(p, "exhaust_seal_whole");
        if (!Exhaust.lights(p, SkillKey.EXHAUST_SEAL) || SuitServer.blast(p, RallyTuning.SEAL_BURN) <= 0f)
            return false;
        float heal = Cauterize.HEAL_SEAR * Casts.power(p);
        // The burn comes first, so a wound smaller than it still closes; a body it would kill is healed first.
        boolean weak = t.getHealth() <= HotContact.band(Exhaust.HEAT).damage;
        if (weak)
            t.heal(heal);
        HotContact.burn(t, Exhaust.HEAT);
        if (!weak)
            t.heal(heal);
        Vec3 at = t.getBoundingBox().getCenter();
        if (t != p)
            CastFx.streak(p.serverLevel(), p.position().add(0, 0.6, 0), at, CastFx.EMBER, 0.2f, 8);
        CastFx.gather(p.serverLevel(), at, CastFx.EMBER, 1f, 6);
        CastFx.column(p.serverLevel(), t.position(), CastFx.EMBER, 1.6f, 8);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_MEND.get(), 1f, 0.7f);
        return true;
    }

    /** Whether {@code e}'s wound is bigger than what the fire takes after it is closed, or sealing it would cost more than it gives. */
    private static boolean hurt(LivingEntity e) {
        return e.getMaxHealth() - e.getHealth() > (e.fireImmune() || e.hasEffect(MobEffects.FIRE_RESISTANCE) ? 0 : HotContact.band(Exhaust.HEAT).igniteSeconds);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.core.hazard.Hazards;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.machine.darkcell.MobFacts;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.CoilDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Jolt: the coil's cell let go through a body. It puts an ally back on their feet with their wind back; a foe it only shocks, and a wet one it staggers. */
final class Jolt {

    private Jolt() {
    }

    static boolean act(ServerPlayer p) {
        CoilDrive c = Coils.drive(p, SkillKey.JOLT, false);
        if (c == null)
            return false;
        if (!c.cell())
            return Casts.refuse(p, "coil_cell");
        LivingEntity ally = Casts.friend(p, CoilTuning.JOLT_REACH, e -> Allies.tends(p, e)
                && (OnYourFeet.down(e) || e instanceof ServerPlayer s && Stamina.get(s) < Stamina.max(s)));
        LivingEntity t = ally != null ? ally : Casts.ahead(p, CoilTuning.JOLT_REACH, 0.8);
        if (t == null || ally == null && Allies.tends(p, t) || !p.hasLineOfSight(t)) // one it would help, and who needs none, is not shocked
            return Casts.refuse(p, "coil_aim");
        c.run(p, CoilTuning.JOLT_EU);
        Vec3 at = t.getBoundingBox().getCenter();
        CastFx.bolt(p.serverLevel(), p.position().add(0, 1.2, 0), at, ally != null ? CastFx.GOLD : CastFx.ICE, 0.12f, 6);
        CastFx.sound(p.serverLevel(), at, FSounds.GUN_EGUN_SHOCK.get(), 0.9f, ally != null ? 1.4f : 1f);
        if (ally != null) {
            CombatTicker.rise(ally);
            if (ally instanceof ServerPlayer s)
                Stamina.gain(s, CoilTuning.JOLT_STAMINA);
            CastFx.column(p.serverLevel(), ally.position(), CastFx.GOLD, 1.8f, 8);
            return true;
        }
        if (t.getType().is(MobFacts.ELECTRIC_IMMUNE))
            return true;
        t.invulnerableTime = 0;
        t.hurt(Hazards.source(t.level(), Hazards.SHOCK, p), CoilTuning.JOLT_HURT * c.power() * Casts.power(p));
        if (Weakness.wet(t))
            Casts.stagger(p, t, new Work(CoilTuning.JOLT_WORK * Coils.mass(t)));
        return true;
    }
}

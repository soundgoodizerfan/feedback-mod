// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.DoserDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.fluids.FluidStack;

/** Needle: a whole bottle into a body that has not noticed the fighter, and does not notice this either. */
final class Needle {

    private Needle() {
    }

    static boolean act(ServerPlayer p) {
        if (!Dosers.ready(p, SkillKey.NEEDLE) || !Dosers.stocked(p))
            return false;
        LivingEntity t = StateMoves.target(p, SkillKey.NEEDLE, DoserTuning.NEEDLE_REACH);
        if (t == null)
            return false;
        if (Unmoved.on(t))
            return Casts.refuse(p, "doser_unmoved");
        if (!DoserDrive.run(p, DoserTuning.BOTTLE_EU))
            return false;
        FluidStack bottle = Vials.whole(p);
        Vials.inject(p, t, bottle, DoserTuning.NEEDLE_MOST);
        StateMoves.land(p, SkillKey.NEEDLE, t);
        if (t instanceof Mob m && m.isAlive())
            Evade.lose(m, p, DoserTuning.NEEDLE_UNNOTICED);
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.streak(p.serverLevel(), p.getEyePosition().add(p.getLookAngle().scale(0.6)), t.getBoundingBox().getCenter(), CastFx.STEEL, 0.03f, 6);
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_HUSH.get(), 0.3f, 1.4f);
        CastFx.heartbeat(p, 0.8f);
        Feedback.LOGGER.info("[needle] {} into {}: {} mB", p.getScoreboardName(), t.getName().getString(), bottle.getAmount());
        return true;
    }
}

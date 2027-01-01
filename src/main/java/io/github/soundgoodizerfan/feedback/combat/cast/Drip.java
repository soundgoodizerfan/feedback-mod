// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.potion.PotionTuning;
import io.github.soundgoodizerfan.feedback.suit.DoserDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.fluids.FluidStack;

/** Drip: until the fighter's combo drops, every hit gives them a sip from the bottle the dispenser has open. */
final class Drip {

    private static final Streak STREAK = new Streak(Drip::step, p -> CastFx.sound(p.serverLevel(), p.position(), SoundEvents.BOTTLE_EMPTY, 0.5f, 0.8f));

    private Drip() {
    }

    static boolean act(ServerPlayer p) {
        if (!Dosers.ready(p, SkillKey.DRIP) || !Dosers.stocked(p))
            return false;
        STREAK.start(p);
        CastFx.sound(p.serverLevel(), p.position(), SoundEvents.BOTTLE_FILL, 0.7f, 1.3f);
        return true;
    }

    private static boolean step(ServerPlayer p) {
        if (!Vials.has(p) || !DoserDrive.run(p, DoserTuning.SIP_EU))
            return false;
        FluidStack sip = Vials.draw(p, Math.ceilDiv(PotionTuning.BOTTLE_MB, DoserTuning.SIPS));
        Vials.inject(p, p, sip, 1f);
        CastFx.sound(p.serverLevel(), p.position(), SoundEvents.GENERIC_DRINK, 0.3f, 1.6f);
        Feedback.LOGGER.info("[drip] {}: {} mB", p.getScoreboardName(), sip.getAmount());
        return true;
    }
}

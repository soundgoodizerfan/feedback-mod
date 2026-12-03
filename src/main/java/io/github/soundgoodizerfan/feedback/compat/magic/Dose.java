// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import io.github.soundgoodizerfan.feedback.core.hazard.Radiation;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FEffects;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * Radiation a spell gives. A player takes it into their running dose, through their armour and whatever ward they have; a body with no
 * dose to keep gets a glowing sickness for as long as the dose is worth.
 */
public final class Dose {

    private Dose() {
    }

    public static void give(LivingEntity body, float dose) {
        float passes = Radiation.shield(body, MaterialTable.get().materials());
        if (body.hasEffect(FEffects.DECAY_WARD))
            return;
        if (body instanceof ServerPlayer player) {
            if (player.isCreative() || player.isSpectator())
                return;
            passes *= io.github.soundgoodizerfan.feedback.potion.Ward.passes(player, io.github.soundgoodizerfan.feedback.potion.Ward.Hazard.RADIATION);
            player.setData(FCombat.RADIATION_DOSE, player.getData(FCombat.RADIATION_DOSE) + dose * passes);
        } else
            sicken(body, Math.round(dose * passes * MagicTuning.SICK_TICKS_PER_DOSE));
    }

    /** Makes a body briefly radioactive: it glows and wastes. A longer sickness already on it stays. */
    public static void sicken(LivingEntity body, int ticks) {
        if (ticks >= 20 && !body.hasEffect(FEffects.DECAY_WARD))
            body.addEffect(new MobEffectInstance(FEffects.IRRADIATED, ticks, 0, false, true));
    }

    /** Washes {@code amount} of dose out of a body, and any spell sickness. */
    public static void purge(LivingEntity body, float amount) {
        body.removeEffect(FEffects.IRRADIATED);
        if (body instanceof ServerPlayer player)
            player.setData(FCombat.RADIATION_DOSE, Math.max(0f, player.getData(FCombat.RADIATION_DOSE) - amount));
    }
}

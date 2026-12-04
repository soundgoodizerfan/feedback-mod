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
        if (body instanceof Raised raised) {
            raised.soak(dose);
            return;
        }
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
        if (ticks >= 20 && !(body instanceof Raised) && !body.hasEffect(FEffects.DECAY_WARD))
            body.addEffect(new MobEffectInstance(FEffects.IRRADIATED, ticks, 0, false, true));
    }

    /** Draws up to {@code most} of a player's running dose out of them and returns it; a creative player yields all of it from nothing. */
    public static float take(LivingEntity body, float most) {
        if (!(body instanceof ServerPlayer player))
            return 0f;
        if (player.isCreative())
            return most;
        float held = player.getData(FCombat.RADIATION_DOSE);
        float taken = Math.min(held, most);
        player.setData(FCombat.RADIATION_DOSE, held - taken);
        return taken;
    }

    /** Washes {@code amount} of dose out of a body, and any spell sickness. */
    public static void purge(LivingEntity body, float amount) {
        body.removeEffect(FEffects.IRRADIATED);
        if (body instanceof ServerPlayer player)
            player.setData(FCombat.RADIATION_DOSE, Math.max(0f, player.getData(FCombat.RADIATION_DOSE) - amount));
    }
}

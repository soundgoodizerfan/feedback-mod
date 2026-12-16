// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.weapon.GunCondition;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Thermal fit: a sleeve shrunk onto the barrel. Cold it sits loose and the group opens ({@code cold_spread});
 * as the barrel heats the sleeve closes on it and the group tightens to {@code tight_spread} at {@code fit_at}
 * (a share of the way from the room to the round's ignition); past {@code bind_at} it grips the bore and squeezes
 * the chamber's rating down to {@code bind_rating} at cook-off. Read live off the stack, so the client predicts
 * the shot. The sleeve closes as fast as its metal takes up the barrel's heat ({@link HandlingPhysics#sleeveFollow}).
 */
public class GunThermalFit implements ModularTrait {

    @Override
    public GunFigures gunAimed(Player shooter, ItemStack gun, GunFigures f, Params p) {
        float ambient = AmbientTable.at(shooter.level(), shooter.blockPosition()).value();
        float heat = Math.max(0f, (GunCondition.temperature(gun, shooter.level()).value() - ambient)
                / (FTuning.GUN_PROPELLANT_IGNITION_TU - ambient));
        heat *= HandlingPhysics.sleeveFollow(GunFitting.of(gun, "thermal_sleeve"));
        float fitAt = p.get("fit_at", 0.4f), bindAt = p.get("bind_at", 0.7f);
        float spread = heat < fitAt
                ? Mth.lerp(heat / fitAt, p.get("cold_spread", 1.3f), p.get("tight_spread", 0.6f))
                : p.get("tight_spread", 0.6f);
        f = f.withSpread(spread);
        if (heat > bindAt)
            f = f.withRating(Mth.lerp(Math.min(1f, (heat - bindAt) / (1f - bindAt)), 1f, p.get("bind_rating", 0.8f)));
        return f;
    }
}

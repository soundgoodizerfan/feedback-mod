// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;

/**
 * Fan: slaps the hammer and dumps the cylinder along the look, a rate no cycle limit gives, paid in spread, kick and a
 * hot cylinder ({@link GunShots#fan}).
 */
final class Fan {

    /** [OPEN] stand-in: ticks between rounds. */
    private static final int BEAT = 3;

    private Fan() {
    }

    static boolean act(ServerPlayer p) {
        ItemStack gun = p.getMainHandItem();
        int rounds = Features.revolver(gun) ? GunAmmo.count(gun) : 0;
        if (rounds < 1)
            return false;
        for (int i = 0; i < rounds; i++)
            later(p, i * BEAT, () -> {
                ItemStack held = p.getMainHandItem();
                if (p.isAlive() && Features.revolver(held) && GunAmmo.count(held) > 0)
                    GunShots.fan(p.serverLevel(), p, held, p.getYRot(), p.getXRot(), System.currentTimeMillis(), InteractionHand.MAIN_HAND);
            });
        return true;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Return Salvo: just after a parry, every mounted gun fires at the one you parried. */
public final class ReturnSalvo {

    private static final Transient<LivingEntity> PARRIED = Transient.create(FightTuning.SALVO_AFTER);

    private ReturnSalvo() {
    }

    /** {@code defender} parried {@code attacker}'s blow or shot; Parrying tells this. */
    public static void parried(LivingEntity defender, Entity attacker) {
        if (defender instanceof ServerPlayer p && attacker instanceof LivingEntity foe && foe != p)
            PARRIED.put(p.getUUID(), foe);
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = PARRIED.get(p.getUUID());
        if (t == null || !t.isAlive() || t.level() != p.level())
            return Casts.refuse(p, "return_salvo");
        if (!SuitServer.live(p))
            return Casts.refuse(p, "power");
        if (SuitMounts.salvo(p, i -> t.getBoundingBox().getCenter()) < 0)
            return Casts.refuse(p, "mounts");
        PARRIED.remove(p.getUUID());
        Feedback.LOGGER.info("[return_salvo] {} answers {}", p.getScoreboardName(), t.getScoreboardName());
        return true;
    }
}

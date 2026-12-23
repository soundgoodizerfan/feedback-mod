// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;

/** Vault: spring over the body in front and come down behind it, facing its back; a creature loses you. */
final class Vault {

    /** STAND-INS: how far off the body may be, the tallest that can be cleared, how far behind it you land, and ticks it loses you. */
    private static final double REACH = 4, TALLEST = 3, BEHIND = 1.8;
    private static final int LOST = 60;
    /** What gravity takes a tick, and the share of sideways speed the air leaves. */
    private static final double GRAVITY = 0.08, AIR = 0.91;

    private Vault() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = ahead(p, REACH, 0.5);
        if (t == null || t.getBbHeight() > TALLEST)
            return false;
        Vec3 over = t.position().subtract(p.position()).multiply(1, 0, 1);
        if (over.lengthSqr() < 1e-6)
            return false;
        double rise = Math.max(0.3, t.getY() + t.getBbHeight() + 0.4 - p.getY());
        double up = Math.sqrt(2 * GRAVITY * rise) * 1.05;
        int air = (int) Math.ceil(2 * up / GRAVITY);
        double along = (over.length() + BEHIND) * (1 - AIR) / (1 - Math.pow(AIR, air));
        over = over.normalize();
        p.setDeltaMovement(over.x * along, up, over.z * along);
        p.hurtMarked = true;
        StateMoves.land(p, "vault", t);
        if (t instanceof Mob m)
            Evade.lose(m, p, Casts.span(p, LOST));
        later(p, air, () -> land(p, t));
        ServerLevel lv = p.serverLevel();
        Vec3 shoulders = t.position().add(0, t.getBbHeight(), 0);
        CastFx.pulse(lv, shoulders, Vec3.ZERO, CastFx.SHADOW, 1f, 6);
        CastFx.trail(lv, p, new Vec3(0, 0.5, 0), CastFx.SHADOW, 0.12f, air);
        CastFx.sound(lv, shoulders, FSounds.CAST_WHOOSH.get(), 0.8f, 1.3f);
        CombatCues.everyone(p, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 1.1f);
        return true;
    }

    /** Down again: turned to the body just cleared, and the leap itself costs no fall. */
    private static void land(ServerPlayer p, LivingEntity t) {
        p.fallDistance = 0f;
        Vec3 face = t.position().subtract(p.position());
        if (!t.isAlive() || t.level() != p.level() || face.lengthSqr() > REACH * REACH * 2)
            return;
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), (float) (Mth.atan2(-face.x, face.z) * Mth.RAD_TO_DEG), p.getXRot(),
                Set.of(RelativeMovement.X, RelativeMovement.Y, RelativeMovement.Z));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * "Cast at impact" for magic that only knows how to leave a caster: the shooter is stood at the point of impact, facing along the
 * round's path, for the instant the spell is cast, and put back. Server side only and within one call, so nobody sees them move. A
 * spell that exists to move its caster leaves them where the impact put them.
 */
public final class ImpactCast {

    private ImpactCast() {
    }

    /** The feet position that puts {@code caster}'s eye a little short of {@code impact}. */
    public static Vec3 stance(SpellImpact impact, double eyeHeight) {
        return impact.at().subtract(impact.direction().scale(SpellGunTuning.CAST_BACK_OFF)).subtract(0, eyeHeight, 0);
    }

    public static float yaw(Vec3 direction) {
        return (float) (Mth.atan2(-direction.x, direction.z) * Mth.RAD_TO_DEG);
    }

    public static float pitch(Vec3 direction) {
        return (float) (-Mth.atan2(direction.y, direction.horizontalDistance()) * Mth.RAD_TO_DEG);
    }

    /**
     * Runs {@code cast} with {@code shooter} stood at the impact.
     *
     * @param moves a movement spell: the shooter is left there.
     */
    public static void run(ServerPlayer shooter, SpellImpact impact, boolean moves, Runnable cast) {
        if (shooter.level() != impact.level())
            return;
        Vec3 was = shooter.position();
        float yaw = shooter.getYRot(), pitch = shooter.getXRot(), head = shooter.getYHeadRot();
        Vec3 stance = stance(impact, shooter.getEyeHeight());
        shooter.setPos(stance);
        shooter.setYRot(yaw(impact.direction()));
        shooter.setXRot(pitch(impact.direction()));
        shooter.setYHeadRot(yaw(impact.direction()));
        try {
            cast.run();
        } finally {
            shooter.setYRot(yaw);
            shooter.setXRot(pitch);
            shooter.setYHeadRot(head);
            // A spell that teleported the caster itself has moved them off the stance: that is where it put them.
            if (!moves && shooter.position().distanceToSqr(stance) < 1.0E-4)
                shooter.setPos(was);
            else
                shooter.connection.teleport(shooter.getX(), shooter.getY(), shooter.getZ(), yaw, pitch);
        }
    }
}

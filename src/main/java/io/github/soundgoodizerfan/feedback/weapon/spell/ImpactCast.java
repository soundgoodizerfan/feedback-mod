// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import javax.annotation.Nullable;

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

    /** A place near the impact a body fits, for a spell that leaves its caster there; null when there is none. */
    @Nullable
    private static Vec3 room(ServerPlayer shooter, SpellImpact impact) {
        Vec3 back = impact.at().subtract(impact.direction().scale(0.9));
        for (Vec3 feet : new Vec3[] {back, back.add(0, 0.6, 0), back.add(0, 1.2, 0), back.add(0, -0.9, 0), back.add(0, -1.8, 0),
                impact.at().subtract(impact.direction().scale(2))})
            if (fits(shooter, feet))
                return feet;
        return null;
    }

    private static boolean fits(ServerPlayer shooter, Vec3 feet) {
        return shooter.level().noCollision(shooter, shooter.getBoundingBox().move(feet.subtract(shooter.position())).deflate(0.01));
    }

    /**
     * Runs {@code cast} with {@code shooter} stood at the impact.
     *
     * @param moves a movement spell: the shooter is stood where a body fits near the impact (the spell is lost if none does) and left there.
     */
    public static void run(ServerPlayer shooter, SpellImpact impact, boolean moves, Runnable cast) {
        if (shooter.level() != impact.level())
            return;
        Vec3 stance = moves ? room(shooter, impact) : stance(impact, shooter.getEyeHeight());
        if (stance == null)
            return;
        Vec3 was = shooter.position();
        float yaw = shooter.getYRot(), pitch = shooter.getXRot(), head = shooter.getYHeadRot();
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
            // A spell that teleported the caster itself has moved them off the stance: that is where it put them. Never inside a wall.
            boolean moved = moves || shooter.position().distanceToSqr(stance) >= 1.0E-4;
            if (!moved || !fits(shooter, shooter.position()))
                shooter.setPos(was);
            else
                shooter.connection.teleport(shooter.getX(), shooter.getY(), shooter.getZ(), yaw, pitch);
        }
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Backblast: a burst of exhaust all round. What was flying at you flies back and is yours; who stands close is thrown off and set alight. */
final class Backblast {

    private Backblast() {
    }

    static boolean act(ServerPlayer p) {
        if (SuitServer.blast(p, FightTuning.BACKBLAST_BURST) <= 0f)
            return Casts.refuse(p, "thrust");
        Vec3 mid = p.getBoundingBox().getCenter();
        int turned = GunShots.turnBack(p, FightTuning.BACKBLAST_SHOTS);
        for (Projectile shot : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(FightTuning.BACKBLAST_SHOTS))) {
            Vec3 v = shot.getDeltaMovement();
            if (shot.getOwner() == p || shot.getOwner() instanceof LivingEntity by && Allies.of(p, by) || v.lengthSqr() < 0.04
                    || v.dot(mid.subtract(shot.position())) <= 0 || shot.position().distanceTo(mid) > FightTuning.BACKBLAST_SHOTS)
                continue;
            if (shot instanceof AbstractArrow arrow)
                CatchField.own(arrow, p);
            else
                shot.setOwner(p);
            shot.setDeltaMovement(v.scale(-1));
            shot.hasImpulse = true;
            shot.hurtMarked = true;
            turned++;
        }
        int burnt = 0;
        for (LivingEntity e : Casts.near(p, p.position(), Casts.burst(p, FightTuning.BACKBLAST_BODIES))) {
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            Casts.push(e, away.x * FightTuning.BACKBLAST_PUSH, 0.35, away.z * FightTuning.BACKBLAST_PUSH);
            if (Grabbing.sear(p, e, new Tu(FightTuning.BACKBLAST_TU)))
                e.igniteForSeconds(FightTuning.BACKBLAST_BURNS);
            burnt++;
        }
        var lv = p.serverLevel();
        lv.sendParticles(ParticleTypes.FLAME, mid.x, mid.y, mid.z, 60, 0.4, 0.4, 0.4, 0.25);
        lv.sendParticles(ParticleTypes.CLOUD, mid.x, mid.y, mid.z, 20, 0.6, 0.4, 0.6, 0.1);
        CastFx.pulse(lv, mid, Vec3.ZERO, CastFx.EMBER, (float) FightTuning.BACKBLAST_BODIES, 8);
        CastFx.sound(lv, mid, FSounds.CAST_SURGE.get(), 1f, 0.7f);
        Feedback.LOGGER.info("[backblast] {} turns {} shots, burns {}", p.getScoreboardName(), turned, burnt);
        return true;
    }
}

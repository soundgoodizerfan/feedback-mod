// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.parry.Parrying;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Friendly Fire: a blow or shot you dodge goes on and lands on whoever is behind you, as its owner's own. */
public final class FriendlyFire {

    private static boolean passing;

    private FriendlyFire() {
    }

    /** {@code p} has dodged {@code amount} of {@code source}. */
    public static void dodged(ServerPlayer p, DamageSource source, float amount) {
        Entity direct = source.getDirectEntity();
        if (passing || direct == null || !Skills.unlocked(p, SkillKey.FRIENDLY_FIRE) || !Parrying.parryable(source))
            return;
        boolean shot = direct instanceof Projectile || io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet();
        Vec3 way = (direct instanceof Projectile ? direct.getDeltaMovement() : p.position().subtract(direct.position())).multiply(1, 0, 1);
        if (way.lengthSqr() < 1e-6)
            return;
        way = way.normalize();
        double reach = shot ? DefenceTuning.PAST_SHOT : DefenceTuning.PAST_BLOW, best = reach;
        LivingEntity t = null;
        for (LivingEntity e : Casts.near(p, p.position().add(0, 1, 0), reach)) {
            Vec3 to = e.position().subtract(p.position()).multiply(1, 0, 1);
            double d = to.length();
            if (e == source.getEntity() || e instanceof ArmorStand || d > best || to.dot(way) < d * DefenceTuning.PAST_LINE || !p.hasLineOfSight(e))
                continue;
            best = d;
            t = e;
        }
        if (t == null)
            return;
        passing = true;
        try {
            t.setLastHurtByPlayer(p); // what it drops is the dodger's
            t.invulnerableTime = 0;
            t.hurt(source, amount);
        } finally {
            passing = false;
        }
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.streak(p.serverLevel(), p.position().add(0, 1, 0), c, CastFx.CRIMSON, 0.12f, 6);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_PUNCH.get(), 0.8f, 1.2f);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.parry.Parrying;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Friendly Fire: a blow or shot you dodge goes on and lands on whoever is behind you, as its owner's own. */
public final class FriendlyFire {

    private static boolean passing;
    /** What has just struck through: a body you keep touching strikes every tick, and only the first goes on. */
    private static final Transient<Boolean> THROUGH = Transient.create(DefenceTuning.PAST_EVERY);

    private FriendlyFire() {
    }

    /** One key for {@code p} and {@code other} together, so that one fighter's dodge does not use up another's. */
    public static UUID pair(ServerPlayer p, Entity other) {
        UUID a = p.getUUID(), b = other.getUUID();
        return new UUID(a.getMostSignificantBits() ^ b.getMostSignificantBits(), a.getLeastSignificantBits() ^ b.getLeastSignificantBits());
    }

    /** Whether a blow is going on into somebody it was not meant for. */
    static boolean passing() {
        return passing;
    }

    /** {@code source}'s blow goes on into {@code t} by {@code p}'s doing: it is still its owner's, so nothing of {@code p}'s weapon is spent. @return whether it landed. */
    static boolean carry(ServerPlayer p, LivingEntity t, DamageSource source, float amount) {
        boolean outer = passing;
        passing = true;
        try {
            t.setLastHurtByPlayer(p); // what it drops is the fighter's
            t.invulnerableTime = 0;
            return t.hurt(source, amount);
        } finally {
            passing = outer;
        }
    }

    /** {@code p} has dodged {@code amount} of {@code source}. */
    public static void dodged(ServerPlayer p, DamageSource source, float amount) {
        Entity direct = source.getDirectEntity();
        if (passing || direct == null || THROUGH.get(pair(p, direct)) != null || !Skills.unlocked(p, SkillKey.FRIENDLY_FIRE) || !Parrying.parryable(source))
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
        THROUGH.put(pair(p, direct), true);
        if (!carry(p, t, source, amount))
            return;
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.streak(p.serverLevel(), p.position().add(0, 1, 0), c, CastFx.CRIMSON, 0.12f, 6);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_PUNCH.get(), 0.8f, 1.2f);
    }
}

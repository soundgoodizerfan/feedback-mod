// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.Comparator;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Chain Gang: the foe looked at is tied to the foe nearest it. Neither gets farther from the other than the line, what throws one drags the other,
 * and Spread passes along it ({@link #partner}). A tie holds nobody still, so it pins nobody. A tied player who strikes the other end cuts it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class ChainGang {

    private ChainGang() {
    }

    static boolean act(ServerPlayer p) {
        WinchDrive w = Lines.drive(p, SkillKey.CHAIN_GANG);
        if (w == null)
            return false;
        LivingEntity a = Casts.ahead(p, LineTuning.REACH * w.line(), LineTuning.AIM);
        if (a == null || !p.hasLineOfSight(a) || a.isPassenger())
            return Casts.refuse(p, "winch_nobody");
        LivingEntity b = Casts.near(p, a.position(), LineTuning.CHAIN_NEAR).stream()
                .filter(e -> e != a && !e.isPassenger() && e.distanceTo(a) <= LineTuning.CHAIN_NEAR && a.hasLineOfSight(e)).min(Comparator.comparingDouble(a::distanceToSqr)).orElse(null);
        if (b == null)
            return Casts.refuse(p, "chain_gang");
        if (!WinchDrive.run(p, LineTuning.CHAIN_WIND))
            return false;
        int span = a instanceof Player || b instanceof Player ? LineTuning.CHAIN_PLAYER : Disorder.lasts(p, Casts.span(p, LineTuning.CHAIN_TICKS));
        Lines.out(new Tie(p, a, b, span), new Tether.Anchor.OnEntity(b.getId()), LineTuning.CHAIN_ROPE);
        CastFx.streak(p.serverLevel(), a.getBoundingBox().getCenter(), b.getBoundingBox().getCenter(), CastFx.SHADOW, 0.1f, 10);
        CastFx.sound(p.serverLevel(), a.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.8f);
        return true;
    }

    /** The body {@code e} is tied to, in sight of it, or null. */
    static LivingEntity partner(LivingEntity e) {
        for (Lines.Line l : Lines.all())
            if (l instanceof Tie t && (t.body == e || t.other == e))
{
                LivingEntity far = t.body == e ? t.other : t.body;
                return e.hasLineOfSight(far) ? far : null;
            }
        return null;
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof Player who))
            return;
        for (Lines.Line l : Lines.all())
            if (l instanceof Tie t && (t.body == who && t.other == event.getEntity() || t.other == who && t.body == event.getEntity()))
                Lines.cut(t.by);
    }

    static final class Tie extends Lines.Line {
        private final LivingEntity other;
        private final int span;

        Tie(ServerPlayer p, LivingEntity a, LivingEntity b, int span) {
            super(p, a);
            this.other = b;
            this.span = span;
        }

        @Override
        boolean tick() {
            if (ticks >= span || !other.isAlive() || other.isRemoved() || other.level() != body.level())
                return false;
            Vec3 way = other.position().subtract(body.position());
            double gap = way.length(), over = gap - LineTuning.CHAIN_ROPE;
            if (over <= 0)
                return true;
            way = way.scale(1 / gap);
            // Taut: the speed they part with is shared out by their masses, and the line draws them back.
            double ma = Lines.mass(body), mb = Lines.mass(other);
            Vec3 va = going(body), vb = going(other);
            double pull = Math.max(0, vb.subtract(va).dot(way)) + Math.min(1, over * LineTuning.CHAIN_PULL);
            boolean fastA = Unmoved.on(body), fastB = Unmoved.on(other);
            double sa = fastB ? 1 : mb / (ma + mb), sb = fastA ? 1 : ma / (ma + mb);
            tug(body, va.add(way.scale(pull * sa)));
            tug(other, vb.subtract(way.scale(pull * sb)));
            return true;
        }

        @Override
        float kind() {
            return Tether.TIE;
        }

        /** A player's own client moves them, and the server's speed for them is stale. */
        private static Vec3 going(LivingEntity e) {
            return e instanceof Player ? e.getKnownMovement() : e.getDeltaMovement();
        }

        private static void tug(LivingEntity e, Vec3 v) {
            Casts.fling(e, v.x, v.y, v.z);
        }
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.cast.Combo.Kind;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Medley: the last kinds of hit in the {@link Combo}, played back once each in the order they came. What you put in is what comes out. */
final class Medley {

    /** STAND-INS: ticks between strikes, each one's share of a full blow, how far each kind reaches, the kinds that launch, and how hard. */
    private static final int EVERY = 5, LAUNCH_AT = 3;
    private static final float SHARE = 0.5f;
    private static final double ARM = 4, POINT = 6.5, SHOT = 16, SWEEP = 2.5, LAUNCH = 0.8;

    private Medley() {
    }

    static boolean act(ServerPlayer p) {
        List<Kind> kinds = Combo.kinds(p);
        if (kinds.size() < 2)
            return Casts.refuse(p, "medley");
        LivingEntity t = ahead(p, kinds.stream().mapToDouble(Medley::reach).max().orElse(ARM), 0.5);
        if (t == null || !p.hasLineOfSight(t))
            return false;
        Combo.forget(p);
        for (int i = 0; i < kinds.size(); i++) {
            int n = i;
            later(p, i * EVERY, () -> strike(p, t, kinds.get(n), n, n == kinds.size() - 1, kinds.size() >= LAUNCH_AT));
        }
        return true;
    }

    /** The note of each strike in turn, climbing: root, third, fifth, octave, as playback pitch. */
    private static final float[] NOTES = {1f, 1.26f, 1.5f, 2f};

    private static int colour(Kind k) {
        return switch (k) {
            case CUT -> CastFx.STEEL;
            case PIERCE -> CastFx.ICE;
            case BLUNT -> CastFx.EMBER;
            case FIST -> CastFx.CRIMSON;
            case KICK -> 0x6BD968;
            case SHOT -> CastFx.GOLD;
        };
    }

    private static double reach(Kind k) {
        return switch (k) {
            case SHOT -> SHOT;
            case PIERCE -> POINT;
            default -> ARM;
        };
    }

    private static void strike(ServerPlayer p, LivingEntity t, Kind kind, int n, boolean last, boolean launch) {
        if (!t.isAlive() || t.level() != p.level())
            return;
        ServerLevel lv = p.serverLevel();
        Vec3 c = t.getBoundingBox().getCenter(), hand = p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.3, 0);
        p.swing(n % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
        if (t.distanceTo(p) > reach(kind) + 1)
            return; // out of that strike's reach: it whiffs and the rest play on
        float full = Casts.blow(p) * SHARE;
        Vec3 away = t.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        switch (kind) {
            case CUT -> {
                CastFx.slash(lv, c, p.getLookAngle(), colour(kind), 2.2f, 6);
                for (LivingEntity e : near(p, c, SWEEP))
                    if (e != t)
                        hurt(p, e, full);
                hurt(p, t, full);
            }
            case PIERCE -> {
                CastFx.streak(lv, hand, c, colour(kind), 0.06f, 5);
                hurt(p, t, full);
            }
            case BLUNT -> {
                hurt(p, t, full);
                stagger(p, t, new Work(full * ParryTuning.WORK_PER_DAMAGE));
            }
            case FIST -> {
                hurt(p, t, full / 2);
                later(p, 2, () -> hurt(p, t, full / 2));
            }
            case KICK -> {
                hurt(p, t, full);
                if (!last)
                    Casts.push(t, away.x * 0.4, 0.1, away.z * 0.4);
            }
            case SHOT -> {
                CastFx.streak(lv, hand, c, colour(kind), 0.035f, 5);
                hurt(p, t, full);
            }
        }
        CastFx.shards(lv, c, colour(kind), 0.7f + n * 0.3f, 6);
        CastFx.pulse(lv, c, p.getLookAngle(), colour(kind), 0.9f + n * 0.3f, 6);
        CastFx.sound(lv, c, SoundEvents.NOTE_BLOCK_GUITAR.value(), 1f, NOTES[Math.min(n, NOTES.length - 1)]);
        CastFx.sound(lv, c, kind == Kind.CUT || kind == Kind.PIERCE ? FSounds.CAST_SLASH.get() : FSounds.CAST_PUNCH.get(), 1f, 0.9f + n * 0.12f);
        if (!last)
            return;
        if (stagger(p, t, new Work(Casts.blow(p) * ParryTuning.WORK_PER_DAMAGE)))
            StateMoves.land(p, "medley", t);
        if (launch && !Unmoved.on(t)) {
            Casts.fling(t, away.x * 0.15, LAUNCH, away.z * 0.15);
            FightStates.put(t, FightState.AIRBORNE, FightStates.DEFAULT_TICKS, p);
        }
        CastFx.pulse(lv, t.position().add(0, 0.1, 0), Vec3.ZERO, CastFx.GOLD, 2.6f, 9);
        CastFx.sound(lv, c, FSounds.CAST_SLAM.get(), 0.9f, 1.1f);
    }

    /** One strike of the playback: it keeps the combo alive but is no new hit in it. */
    private static void hurt(ServerPlayer p, LivingEntity t, float damage) {
        t.invulnerableTime = 0;
        Combo.replay(() -> t.hurt(p.damageSources().playerAttack(p), damage));
        Combo.breathe(p);
    }
}

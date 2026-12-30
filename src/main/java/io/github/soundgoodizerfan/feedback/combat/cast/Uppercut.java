// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.core.unit.Work;

import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Uppercut: a short crouch, then a rising blow with whatever is held that throws a body high into the air, and a crouched fighter up beside it. */
final class Uppercut {

    /** Blocks a tick a body is launched up: about seven blocks of height. */
    private static final double LAUNCH = 1.25;

    /** Ticks of the whole clip and of the windup before the fist lands; Better Combat's uppercut is drawn on the off-hand slot for a fist. */
    private static final float CLIP = 16f;
    private static final int WINDUP = 6;

    private Uppercut() {
    }

    /** Uppercut: after a quick windup, one blow (seven for a bare fist, a weapon its own damage) that launches a body about seven blocks up. A miss leaves you staggered for a moment. */
    static boolean act(ServerPlayer p) {
        strike(p, rising(p), () -> { });
        return true;
    }

    /** What an Uppercut pressed now does for its fighter once it lands: crouched, they go up beside the body. */
    static Consumer<LivingEntity> rising(ServerPlayer p) {
        boolean crouched = p.isShiftKeyDown();
        return t -> {
            if (crouched)
                Dive.rise(p, LAUNCH);
        };
    }

    /** The windup and the blow. {@code landed} runs on the body it struck, once that is launched; a miss, or a blow that did not land, runs {@code missed}, the latter first. */
    static void strike(ServerPlayer p, Consumer<LivingEntity> landed, Runnable missed) {
        CastFx.clip(p, "one_handed_uppercut_right", CastFx.OFF, CLIP, WINDUP);
        later(p, WINDUP, () -> {
            if (!p.isAlive())
                return;
            ServerLevel lv = p.serverLevel();
            Vec3 hand = p.getEyePosition().add(p.getLookAngle().scale(0.8)).add(0, -0.3, 0);
            LivingEntity t = ahead(p, 3.2, 0.5);
            if (t == null) {
                CombatTicker.hold(p, 15, ParryTuning.STAGGER_SLOW);
                DoubleDown.missed(p);
                CastFx.streak(lv, hand, hand.add(0, 1.2, 0), CastFx.STEEL, 0.03f, 5);
                CastFx.sound(lv, hand, FSounds.CAST_WHOOSH.get(), 0.8f, 1.1f);
                missed.run();
                return;
            }
            float dmg = Casts.blow(p);
            if (!Casts.commit(p, t, dmg))
                missed.run();
            Casts.fling(t, t.getDeltaMovement().x, LAUNCH, t.getDeltaMovement().z);
            landed.accept(t);
            StateMoves.land(p, "uppercut", t);
            stagger(p, t, new Work(dmg * ParryTuning.WORK_PER_DAMAGE));
            Vec3 c = t.getBoundingBox().getCenter();
            CastFx.streak(lv, c.add(0, -0.6, 0), c.add(0, 2.2, 0), 0xFFFFFF, 0.05f, 6);
            CastFx.shards(lv, c, CastFx.GOLD, 1.3f, 7);
            CastFx.sound(lv, c, FSounds.CAST_PUNCH.get(), 1f, 0.8f);
            CastFx.sound(lv, c, FSounds.CAST_WHOOSH.get(), 0.7f, 1.3f);
        });
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerLevel;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Reckoning: the energy of the last parried blow, sent back through the weapon as one strike scaled by that blow only, or let into the ground (Discharge). Both spend the one blow held. */
final class Reckoning {

    private Reckoning() {
    }

    /** The last parried blow's damage, and when it was parried (a new parry replaces it; nothing adds up). */
    private static final io.github.soundgoodizerfan.feedback.core.Transient<float[]> BANK = io.github.soundgoodizerfan.feedback.core.Transient.create();

    /** A parry landed on {@code p} for {@code amount}: it is the blow Reckoning will send back. */
    static void bank(ServerPlayer p, float amount) {
        if (!Skills.unlocked(p, SkillKey.RECKONING) && !Skills.unlocked(p, SkillKey.DISCHARGE))
            return;
        long now = p.level().getGameTime();
        float[] bank = BANK.computeIfAbsent(p.getUUID(), k -> new float[]{0, now});
        bank[0] = Math.min(CastTuning.RECKON_MAX, amount);
        bank[1] = now;
        // the blow is visible in the weapon: sparks drawn into the hand, the pitch climbing with its weight
        ServerLevel lv = p.serverLevel();
        Vec3 hand = p.getEyePosition().add(p.getLookAngle().scale(0.7)).add(0, -0.5, 0);
        CastFx.gather(lv, hand, CastFx.GOLD, 1.2f, 6);
        CastFx.charge(p, CastFx.GOLD, bank[0] / CastTuning.RECKON_MAX, CastTuning.RECKON_TICKS); // and it stays lit while it is held
        CastFx.sound(lv, hand, FSounds.CAST_SURGE.get(), 0.9f, Math.min(1.4f, 0.8f + bank[0] * 0.03f));
    }

    /** The parried blow still held, 0 for none. */
    private static float held(ServerPlayer p) {
        float[] bank = BANK.get(p.getUUID());
        return bank == null || p.level().getGameTime() - (long) bank[1] > CastTuning.RECKON_TICKS ? 0f : bank[0];
    }

    /** The held blow is let go, and the weapon goes dark. */
    private static void spend(ServerPlayer p) {
        BANK.remove(p.getUUID());
        CastFx.charge(p, 0, 0f, 1);
    }

    /** Discharge: the same blow, let into the ground instead: it hurts little and staggers everyone near. */
    static boolean discharge(ServerPlayer p) {
        float held = held(p);
        if (held <= 0 || !p.onGround())
            return false;
        spend(p);
        double radius = Casts.burst(p, CastTuning.DISCHARGE_REACH) + Stats.of(p, Stat.GROUND_REACH);
        for (LivingEntity e : Casts.near(p, p.position(), radius)) {
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), held * CastTuning.DISCHARGE_SHARE);
            if (stagger(p, e, new Work(held * ParryTuning.WORK_PER_DAMAGE * 2f)))
                StateMoves.land(p, "discharge", e);
        }
        ServerLevel lv = p.serverLevel();
        Vec3 at = p.position().add(0, 0.1, 0);
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.clip(p, "two_handed_slash_vertical_right", CastFx.TWO, 16, 4);
        CastFx.smash(lv, at, 500, held > 10);
        CastFx.pulse(lv, at, Vec3.ZERO, CastFx.GOLD, (float) radius, 9);
        CastFx.sound(lv, at, FSounds.CAST_SLAM.get(), 1f, 1.1f);
        CastFx.sound(lv, at, FSounds.CAST_SURGE.get(), 0.7f, 0.8f);
        return true;
    }

    /** Reckoning: one full blow at what you face, with the last parried blow's energy on top of it. */
    static boolean act(ServerPlayer p) {
        float held = held(p);
        if (held <= 0)
            return false;
        LivingEntity t = ahead(p, 5, 0.6);
        if (t == null)
            return false;
        float damage = Casts.blow(p) + held * CastTuning.RECKON_SHARE;
        spend(p);
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().playerAttack(p), damage);
        if (stagger(p, t, new Work(held * ParryTuning.WORK_PER_DAMAGE * 2f)))
            StateMoves.land(p, "reckoning", t);
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.clip(p, "two_handed_slash_vertical_left", CastFx.TWO, 16, 4);
        ServerLevel lv = p.serverLevel();
        Vec3 from = p.getEyePosition().add(0, -0.4, 0), to = t.getBoundingBox().getCenter();
        CastFx.streak(lv, from, to, 0xFFFFFF, 0.05f, 5);
        CastFx.bolt(lv, from, to, CastFx.GOLD, 0.03f, 6);
        CastFx.slash(lv, to, to.subtract(from).normalize(), CastFx.GOLD, 2f, 8);
        CastFx.shards(lv, to, 0xFFFFFF, damage > 16 ? 3.2f : 2.4f, 10);
        CastFx.pulse(lv, t.position().add(0, 0.1, 0), Vec3.ZERO, CastFx.GOLD, 3.5f, 9);
        CastFx.column(lv, t.position(), CastFx.GOLD, 3f, 10);
        CastFx.sound(lv, to, FSounds.CAST_SLAM.get(), 1f, 0.9f);
        CastFx.sound(lv, to, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6f, 1.4f);
        CombatCues.everyone(p, FSounds.FEEL_HEAVY.get(), FeelTuning.HEAVY_VOLUME, 0.8f);
        return true;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.hit.GripStrain;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Flurry: quick blows with bare hands or any melee weapon, more the faster it swings, the last a stagger. With a gun or a bow in hand it is {@link WalkingFire}'s three shots. */
final class Flurry {

    /** STAND-INS: blows, ticks between them, the share of a full blow each is, and the work of the last. */
    private static final int LEAST = 3, MOST = 8, EVERY = 2;
    /** Blows for each swing a second: a plain sword gives six. */
    private static final double PER_SWING = 3.5;
    private static final float SHARE = 0.25f, LAST_DAMAGE = 6f;

    private Flurry() {
    }

    static boolean act(ServerPlayer p) {
        var held = Stances.mainHand(p);
        if (held.getItem() instanceof GunItem || held.getItem() instanceof ProjectileWeaponItem)
            return Skills.unlocked(p, SkillKey.WALKING_FIRE) && WalkingFire.act(p);
        boolean bare = held.isEmpty();
        if (!bare && !Casts.melee(p))
            return false;
        float damage = Casts.blow(p) * SHARE;
        int blows = (int) Math.clamp(Math.round((bare ? GripStrain.bareSwings(p) : p.getAttributeValue(Attributes.ATTACK_SPEED)) * PER_SWING), LEAST, MOST);
        for (int i = 0; i < blows; i++) {
            int n = i;
            later(p, i * EVERY, () -> {
                if (!p.isAlive() || Stances.mainHand(p) != held && !(bare && Stances.mainHand(p).isEmpty()))
                    return;
                Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
                LivingEntity best = ahead(p, 3.5, 0.6);
                if (bare) {
                    p.swing(n % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
                    // a punch clip is drawn on the other arm than its hand slot says, so main-fist blows use OFF
                    CastFx.clip(p, "one_handed_punch", n % 2 == 0 ? CastFx.OFF : CastFx.MAIN, 8, 2);
                } else
                    p.swing(InteractionHand.MAIN_HAND, true);
                if (best == null)
                    return;
                best.invulnerableTime = 0;
                best.hurt(p.damageSources().playerAttack(p), damage);
                ServerLevel lv = p.serverLevel();
                Vec3 hit = best.getBoundingBox().getCenter().add((lv.random.nextDouble() - 0.5) * 0.5, (lv.random.nextDouble() - 0.5) * 0.4, (lv.random.nextDouble() - 0.5) * 0.5);
                // each blow leaves a streak and a spark; the pitch climbs a blow at a time
                CastFx.streak(lv, eye.add(look.scale(0.5)).add(0, -0.3, 0), hit, CastFx.GOLD, 0.03f, 4);
                CastFx.shards(lv, hit, CastFx.GOLD, 0.5f + n * 0.08f, 5);
                CastFx.sound(lv, hit, bare ? FSounds.CAST_PUNCH.get() : FSounds.CAST_SLASH.get(), 0.9f, 1.0f + n * 0.03f);
                if (n == blows - 1) {
                    if (stagger(p, best, new Work(LAST_DAMAGE * ParryTuning.WORK_PER_DAMAGE)))
                        StateMoves.land(p, "flurry", best);
                    CastFx.shards(lv, hit, 0xFFFFFF, 2.2f, 10);
                    CastFx.pulse(lv, best.position().add(0, 0.1, 0), Vec3.ZERO, CastFx.GOLD, 2.8f, 9);
                    CastFx.column(lv, best.position(), CastFx.GOLD, 2.6f, 9);
                    CastFx.sound(lv, hit, FSounds.CAST_SLAM.get(), 0.9f, 1.15f);
                }
                CombatCues.everyone(p, FSounds.FEEL_LIGHT.get(), FeelTuning.LIGHT_VOLUME, 1.1f);
            });
        }
        return true;
    }
}

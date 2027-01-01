// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.kick.Kicking;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Spring Heel: a worn spring keeps the height of the last fall for a while, and the cast lets it all go in one kick. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SpringHeel {

    /** The blocks of fall each fighter's spring holds. */
    private static final Transient<Float> KEPT = Transient.create(FightTuning.HEEL_KEEPS);

    private SpringHeel() {
    }

    /** After the moves that cancel a fall outright, so that what they take the spring does not get. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getDistance() <= FightTuning.HEEL_LEAST
                || !CastState.of(p).slots().contains(SkillKey.SPRING_HEEL)
                || !Skills.unlocked(p, SkillKey.SPRING_HEEL) || !Features.has(p, "spring_legs"))
            return;
        if (KEPT.get(p.getUUID()) != null)
            event.setDamageMultiplier(event.getDamageMultiplier() * FightTuning.HEEL_FALL);
        KEPT.put(p.getUUID(), Math.min(FightTuning.HEEL_MOST, event.getDistance()));
    }

    static boolean act(ServerPlayer p) {
        Float kept = KEPT.get(p.getUUID());
        if (kept == null)
            return Casts.refuse(p, "spring_heel");
        LivingEntity t = Casts.ahead(p, FightTuning.HEEL_REACH, 0.5);
        if (t == null || !p.hasLineOfSight(t))
            return Casts.refuse(p, "spring_heel_reach");
        KEPT.remove(p.getUUID());
        float damage = Kicking.damage(p) + kept * FightTuning.HEEL_PER;
        Vec3 way = t.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        p.swing(InteractionHand.MAIN_HAND, true);
        if (Casts.commit(p, t, damage)) {
            double speed = (FightTuning.HEEL_SPEED + kept * FightTuning.HEEL_SPEED_PER) * Casts.power(p);
            Casts.fling(t, way.x * speed, 0.25 + kept * 0.015, way.z * speed);
            if (Casts.stagger(p, t, new Work(damage * ParryTuning.WORK_PER_DAMAGE)))
                StateMoves.land(p, SkillKey.SPRING_HEEL, t);
        }
        Vec3 at = t.getBoundingBox().getCenter();
        CastFx.pulse(p.serverLevel(), at, way, CastFx.GOLD, 1f + kept * 0.1f, 8);
        CastFx.shards(p.serverLevel(), at, CastFx.GOLD, 1.5f, 8);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_PUNCH.get(), 1f, 0.8f);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_SLAM.get(), Math.min(1f, kept / 10f), 1.2f);
        Feedback.LOGGER.info("[spring_heel] {} kicks {} with {} blocks kept", p.getScoreboardName(), t.getScoreboardName(), kept);
        return true;
    }
}

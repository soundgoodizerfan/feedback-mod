// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Planted (Heavy, always on once owned): feet still for {@link #STILL_TICKS}, blows and shots land harder, and harder again while braced. What bracing
 * also steadies (an arrow, a hot gun's spread) is read by {@code BowCraft} and {@code GunFu}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Planted {

    /** STAND-INS: ticks of standing still it takes, the squared step that breaks it, and the share it adds plain and braced. */
    private static final int STILL_TICKS = 20;
    private static final double STEP_SQR = 0.02 * 0.02;
    private static final float ADD = 0.2f, BRACED_ADD = 0.4f;

    private record Stand(Vec3 at, long since) {
    }

    private static final Transient<Stand> STANDS = Transient.create();

    private Planted() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        Stand s = STANDS.get(p.getUUID());
        if ((p.level().getGameTime() + p.getId()) % 20 == 0) { // the skill lookup walks every style: once a second is plenty
            if (!Skills.unlocked(p, SkillKey.PLANTED))
                STANDS.remove(p.getUUID());
            else if (s == null)
                STANDS.put(p.getUUID(), new Stand(p.position(), p.level().getGameTime()));
            s = STANDS.get(p.getUUID());
        }
        if (s != null && (!p.onGround() || p.position().subtract(s.at()).horizontalDistanceSqr() > STEP_SQR))
            STANDS.put(p.getUUID(), new Stand(p.position(), p.level().getGameTime()));
    }

    /** Whether {@code p} stands planted now. */
    static boolean holds(ServerPlayer p) {
        Stand s = STANDS.get(p.getUUID());
        return s != null && p.onGround() && p.level().getGameTime() - s.since() >= STILL_TICKS && Skills.unlocked(p, SkillKey.PLANTED);
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onBlow(LivingIncomingDamageEvent event) {
        var source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer p) || source.getDirectEntity() != p && !(source.getDirectEntity() instanceof Projectile))
            return;
        Stand s = STANDS.get(p.getUUID());
        if (s != null && p.level().getGameTime() - s.since() >= STILL_TICKS && Skills.unlocked(p, SkillKey.PLANTED))
            io.github.soundgoodizerfan.feedback.combat.DamageResolver.add(event, FightStates.braced(p) ? BRACED_ADD : ADD);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.core.hazard.Hazards;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Steam burst: a hot weapon or gun barrel that strikes a wet body flashes the water off it, and everything near is scalded and blinded. */
public final class SteamBurst {

    /** STAND-INS: the burst's reach, its damage at {@link #FULL_TU} over the warm line or more, what it cools the weapon by, and ticks of blindness. */
    private static final double REACH = 3.5;
    private static final float DAMAGE = 8f, FULL_TU = 300f, COOL_TU = 80f;
    private static final int BLIND = 60;

    private SteamBurst() {
    }

    /** {@code p}'s blow is landing on {@code t}: bursts, a tick later, if the body is wet and what struck it is hot. */
    public static void struck(ServerPlayer p, LivingEntity t) {
        ItemStack held = p.getMainHandItem();
        if (held.isEmpty() || !Weakness.wet(t) || !Skills.unlocked(p, SkillKey.STEAM_BURST) || !Rearms.ready(p, SkillKey.STEAM_BURST))
            return;
        float over = ItemHeat.felt(held, p.level()).value() - ThermalTuning.WARM_TU.value();
        if (over <= 0f)
            return;
        ItemHeat.drain(held, p.level(), COOL_TU);
        Rearms.spend(p, SkillKey.STEAM_BURST);
        Weakness.dry(t);
        Casts.later(p, 1, () -> burst(p, t.getBoundingBox().getCenter(), DAMAGE * Math.min(1f, over / FULL_TU)));
    }

    private static void burst(ServerPlayer p, Vec3 c, float damage) {
        ServerLevel lv = p.serverLevel();
        for (LivingEntity e : Casts.near(p, c, REACH)) {
            e.invulnerableTime = 0; // the scald is its own hurt
            e.hurt(Hazards.source(lv, Hazards.SCALD, p), damage);
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Disorder.lasts(p, BLIND), 0, false, false));
            StateMoves.land(p, SkillKey.STEAM_BURST, e);
            Disorder.note(p, e, Disorder.Kind.BLINDED);
        }
        lv.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 50, REACH / 3, 0.6, REACH / 3, 0.08);
        CastFx.pulse(lv, c, Vec3.ZERO, 0xFFFFFF, (float) REACH, 8);
        CastFx.sound(lv, c, SoundEvents.FIRE_EXTINGUISH, 1f, 0.8f);
    }
}

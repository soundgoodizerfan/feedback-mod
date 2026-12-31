// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.machine.solar.SunField;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Sun Flash: a shield or a chestplate of bright metal turns the sun into the eyes of everyone ahead. It is the sun itself, so the undead burn in it, shaded or not. */
final class SunFlash {

    private SunFlash() {
    }

    static boolean act(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        float sun = SunField.sunAt(lv, BlockPos.containing(p.getEyePosition()));
        if (sun < BareTuning.FLASH_SUN)
            return Casts.refuse(p, SkillKey.SUN_FLASH);
        double reach = Casts.reach(p, Mth.lerp(sun, BareTuning.FLASH_NEAR, BareTuning.FLASH_FAR));
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), from = eye.add(look.scale(0.6)).add(0, -0.5, 0);
        for (LivingEntity e : Casts.near(p, eye, reach)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > reach + e.getBbWidth() / 2 || to.normalize().dot(look) < BareTuning.FLASH_CONE || !p.hasLineOfSight(e))
                continue;
            dazzle(p, e, BareTuning.FLASH_BLIND, BareTuning.FLASH_BLIND_PLAYER);
            StateMoves.land(p, SkillKey.SUN_FLASH, e);
            if (e.getType().is(EntityTypeTags.UNDEAD) && !e.fireImmune()) {
                e.setLastHurtByMob(p);
                e.igniteForSeconds(BareTuning.FLASH_BURN * Casts.power(p));
                Disorder.note(p, e, Disorder.Kind.BURNING);
            }
            CastFx.streak(lv, from, e.getEyePosition(), CastFx.GOLD, 0.25f, 8);
        }
        CastFx.pulse(lv, from, look, CastFx.GOLD, 2.2f, 8);
        CastFx.pulse(lv, from.add(look), look, 0xFFFFFF, 1.2f, 6);
        CastFx.sound(lv, from, FSounds.CAST_LOCK.get(), 1f, 1.7f);
        CastFx.sound(lv, from, FSounds.CAST_SURGE.get(), 0.6f, 1.8f);
        return true;
    }

    /** {@code e} sees nothing for a while: a creature also loses {@code p}. */
    static void dazzle(ServerPlayer p, LivingEntity e, int ticks, int playerTicks) {
        int lasts = Disorder.lasts(p, Casts.span(p, e instanceof Player ? playerTicks : ticks));
        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, lasts));
        if (e instanceof Mob m)
            Evade.lose(m, p, lasts);
        Disorder.note(p, e, Disorder.Kind.BLINDED);
    }
}

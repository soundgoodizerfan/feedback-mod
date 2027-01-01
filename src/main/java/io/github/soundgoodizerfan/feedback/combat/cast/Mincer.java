// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.DamageResolver;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitBlades;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Mincer: for a while every melee blow you land is followed by one from the suit's blades on the same body. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Mincer {

    /** When each fighter's run is over, if their combo has broken by then; and the cast's power. */
    private record Run(long until, float power) {
    }

    private static final Transient<Run> RUNS = Transient.create();
    /** A blade's own blow is landing: it is not followed. */
    private static boolean following;

    private Mincer() {
    }

    static boolean act(ServerPlayer p) {
        if (!SuitServer.live(p) || !SuitServer.draw(p, FightTuning.BLADE_EU))
            return Casts.refuse(p, "power");
        RUNS.put(p.getUUID(), new Run(p.level().getGameTime() + Casts.span(p, FightTuning.MINCER_TICKS), Casts.power(p)));
        CastFx.gather(p.serverLevel(), p.position().add(0, 1, 0), CastFx.STEEL, 1.2f, 8);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SLASH.get(), 0.9f, 1.5f);
        Feedback.LOGGER.info("[mincer] {} starts", p.getScoreboardName());
        return true;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (RUNS.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Run r = RUNS.get(p.getUUID());
        if (r != null && (p.level().getGameTime() >= r.until() && Combo.count(p) == 0 || !SuitServer.live(p)
                || !SuitBlades.fitted(SuitMounts.glove(p))))
            RUNS.remove(p.getUUID());
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (RUNS.size() == 0 || following || event.getNewDamage() <= 0f || DamageResolver.bullet()
                || !(event.getSource().getEntity() instanceof ServerPlayer p) || event.getSource().getDirectEntity() != p
                || !event.getSource().is(DamageTypes.PLAYER_ATTACK))
            return;
        LivingEntity t = event.getEntity();
        Run r = RUNS.get(p.getUUID());
        if (r == null || t == p || t.distanceTo(p) > FightTuning.MINCER_REACH)
            return;
        Casts.later(p, FightTuning.MINCER_AFTER, () -> follow(p, t, r.power()));
    }

    private static void follow(ServerPlayer p, LivingEntity t, float power) {
        ItemStack glove = SuitMounts.glove(p);
        if (!t.isAlive() || t.level() != p.level() || t.distanceTo(p) > FightTuning.MINCER_REACH + 1 || !SuitBlades.fitted(glove)
                || !SuitServer.live(p) || !SuitServer.draw(p, FightTuning.MINCER_EU))
            return;
        following = true;
        try {
            t.invulnerableTime = 0;
            // the blades' blow is no new hit of the combo
            Combo.replay(() -> t.hurt(p.damageSources().playerAttack(p), (FightTuning.BLADE_BASE + SuitBlades.damage(glove)) * power));
        } finally {
            following = false;
        }
        SuitBlades.struck(p, glove, t);
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.slash(p.serverLevel(), c, p.getLookAngle(), CastFx.STEEL, 1.2f, 5);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_SLASH.get(), 0.6f, 1.7f);
        Feedback.LOGGER.info("[mincer] {} cuts {}", p.getScoreboardName(), t.getScoreboardName());
    }
}

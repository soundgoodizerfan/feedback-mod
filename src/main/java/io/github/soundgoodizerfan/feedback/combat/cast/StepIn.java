// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Step In: a dash to the ally looked at, and the next blow meant for them lands on the fighter, who may parry, brace or dodge it as their own. */
public final class StepIn {

    /** Per ally: who stands in for them. */
    private static final Transient<ServerPlayer> GUARDS = Transient.create(RallyTuning.GUARD_TICKS);

    private StepIn() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity ally = Casts.friend(p, RallyTuning.STEP_REACH, e -> Allies.tends(p, e));
        if (ally == null)
            return Casts.refuse(p, "no_ally");
        GUARDS.put(ally.getUUID(), p);
        CastFx.ghost(p, CastFx.GOLD, 14);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.9, 0), CastFx.GOLD, 0.14f, RallyTuning.STEP_TICKS);
        CastFx.pulse(p.serverLevel(), ally.position().add(0, 0.1, 0), Vec3.ZERO, CastFx.GOLD, 1.2f, 10);
        CastFx.sound(p.serverLevel(), p.position().add(0, 1, 0), FSounds.CAST_WHOOSH.get(), 1f, 1.1f);
        dash(p, ally, RallyTuning.STEP_TICKS);
        return true;
    }

    private static void dash(ServerPlayer p, LivingEntity ally, int left) {
        Vec3 way = ally.position().subtract(p.position()).multiply(1, 0, 1);
        double gap = way.length() - RallyTuning.STEP_CLOSE;
        if (left <= 0 || gap <= 0 || !ally.isAlive() || ally.level() != p.level() || p.horizontalCollision || p.isPassenger())
            return;
        Vec3 step = way.normalize().scale(Math.min(RallyTuning.STEP_SPEED, gap));
        Casts.fling(p, step.x, p.getDeltaMovement().y, step.z);
        Casts.later(p, 1, () -> dash(p, ally, left - 1));
    }

    /** A player's blow is already scaled by the world's difficulty, and the guard's own hurt scales it again: the blow as it was struck. */
    private static float unscaled(LivingIncomingDamageEvent event) {
        float a = event.getAmount();
        if (!event.getSource().scalesWithDifficulty())
            return a;
        return switch (event.getEntity().level().getDifficulty()) {
            case EASY -> a <= 2f ? a : (a - 1f) * 2f; // vanilla: the lesser of a and a / 2 + 1
            case HARD -> a / 1.5f;
            default -> a;
        };
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity ally = event.getEntity();
        ServerPlayer p = GUARDS.get(ally.getUUID());
        if (p == null || event.getSource().getEntity() == null || Allies.of(p, event.getSource().getEntity())) // a fall or a fire was not aimed at them
            return;
        if (!p.isAlive() || p.isRemoved() || p.level() != ally.level() || p.distanceToSqr(ally) > RallyTuning.GUARD_REACH * RallyTuning.GUARD_REACH)
            return;
        if (ally.invulnerableTime > 10 && !event.getSource().is(DamageTypeTags.BYPASSES_COOLDOWN) && event.getAmount() <= ally.lastHurt)
            return; // just hit as hard: this one would not touch them
        GUARDS.remove(ally.getUUID());
        event.setCanceled(true);
        p.invulnerableTime = 0;
        p.hurt(event.getSource(), ally instanceof Player ? unscaled(event) : event.getAmount());
        Vec3 at = p.position().add(0, 1, 0);
        CastFx.streak(p.serverLevel(), ally.getBoundingBox().getCenter(), at, CastFx.GOLD, 0.12f, 8);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_GUARD.get(), 1f, 1f);
    }
}

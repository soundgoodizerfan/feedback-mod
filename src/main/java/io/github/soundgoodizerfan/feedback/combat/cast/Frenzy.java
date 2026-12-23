// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Frenzy: the whole {@link Combo} spent on fast hands, a second for each step. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Frenzy {

    /** STAND-INS: the speed it adds and the ticks each step buys. */
    private static final double SPEED = 0.8;
    private static final int TICKS_PER_STEP = 20;

    private static final ResourceLocation FAST = Feedback.id("frenzy");

    /** Ticks between heartbeats as it starts and as it ends. */
    private static final int SLOW_BEAT = 18, FAST_BEAT = 7;

    /** A frenzy: the game ticks it began and ends, and when the heart beats next. */
    private record Run(long from, long until, long beat) {
    }

    private static final Transient<Run> RUNS = Transient.create();

    private Frenzy() {
    }

    static boolean act(ServerPlayer p) {
        int steps = Combo.spend(p);
        if (steps == 0)
            return false;
        int ticks = Casts.span(p, steps * TICKS_PER_STEP);
        var speed = p.getAttribute(Attributes.ATTACK_SPEED);
        speed.removeModifier(FAST);
        speed.addTransientModifier(new AttributeModifier(FAST, SPEED, Operation.ADD_MULTIPLIED_TOTAL));
        long now = p.level().getGameTime();
        RUNS.put(p.getUUID(), new Run(now, now + ticks, now));
        CastFx.frenzy(p, CastFx.CRIMSON, ticks);
        CastFx.shards(p.serverLevel(), p.position().add(0, 1, 0), CastFx.CRIMSON, 1.8f, 8);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SURGE.get(), 0.7f, 1.0f);
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (RUNS.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Run run = RUNS.get(p.getUUID());
        if (run == null)
            return;
        long now = p.level().getGameTime();
        if (now >= run.until()) {
            RUNS.remove(p.getUUID());
            p.getAttribute(Attributes.ATTACK_SPEED).removeModifier(FAST);
        } else if (now >= run.beat()) { // the heart runs faster as the time runs out
            float gone = (now - run.from()) / (float) (run.until() - run.from());
            CastFx.heartbeat(p, 1f + 0.5f * gone);
            RUNS.put(p.getUUID(), new Run(run.from(), run.until(), now + Math.round(SLOW_BEAT + (FAST_BEAT - SLOW_BEAT) * gone)));
        }
    }
}

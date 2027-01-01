// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A cast that is switched on and then does something at every hit of the fighter's own, until their combo drops. One swing or one load of shot is one hit. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Streak {

    /** STAND-IN: ticks to land the first hit in. */
    private static final int FIRST = 100;

    private static final List<Streak> ALL = new ArrayList<>();

    private static final class Run {
        long until, hitAt = -1;
    }

    private final Transient<Run> runs = Transient.create();
    private final Predicate<ServerPlayer> step;
    private final Consumer<ServerPlayer> over;

    /** @param step what a hit does; false ends the streak. @param over told once it has ended. */
    Streak(Predicate<ServerPlayer> step, Consumer<ServerPlayer> over) {
        this.step = step;
        this.over = over;
        ALL.add(this);
    }

    void start(ServerPlayer p) {
        Run r = new Run();
        r.until = p.level().getGameTime() + FIRST;
        runs.put(p.getUUID(), r);
    }

    private void stop(ServerPlayer p) {
        runs.remove(p.getUUID());
        over.accept(p);
    }

    /** {@code p} landed a hit. */
    static void hit(ServerPlayer p) {
        long now = p.level().getGameTime();
        for (Streak s : ALL) {
            Run r = s.runs.get(p.getUUID());
            if (r == null || r.hitAt == now)
                continue;
            r.hitAt = now;
            r.until = now + Combo.WINDOW;
            if (!s.step.test(p))
                s.stop(p);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (ALL.isEmpty() || !(event.getEntity() instanceof ServerPlayer p))
            return;
        for (Streak s : ALL) {
            Run r = s.runs.size() == 0 ? null : s.runs.get(p.getUUID());
            // a combo that runs longer than the window, by a stat or a staggered body, holds the streak with it
            if (r != null && p.level().getGameTime() >= r.until && Combo.count(p) == 0)
                s.stop(p);
        }
    }
}

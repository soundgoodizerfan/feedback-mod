// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;

/** Pinball: for a while each wall kick is faster than the last, and wants neither a run-up nor a landing while there are walls. */
public final class Pinball {

    private static final class Run {
        int kicks;
    }

    private static final Transient<Run> ON = Transient.create(MoveTuning.PINBALL_TICKS);

    private Pinball() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p))
            return Casts.refuse(p, "move_barred");
        ON.put(p.getUUID(), new Run());
        // the rearm runs from when it ends
        Casts.later(p, 1, () -> Rearms.sooner(p, "pinball", -MoveTuning.PINBALL_TICKS));
        CastFx.pulse(p.serverLevel(), p.position().add(0, 0.2, 0), net.minecraft.world.phys.Vec3.ZERO, CastFx.GOLD, 1.2f, 8);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 0.8f, 1.6f);
        Feedback.LOGGER.info("[pinball] {} springs", p.getScoreboardName());
        return true;
    }

    public static boolean on(ServerPlayer p) {
        return ON.size() > 0 && ON.get(p.getUUID()) != null && Features.has(p, "spring_boots");
    }

    /** A wall kicked off under Pinball. @return what its speed is scaled by. */
    public static double kick(ServerPlayer p) {
        Run r = ON.get(p.getUUID());
        if (r == null)
            return 1;
        float scale = Math.min(MoveTuning.PINBALL_MOST, 1 + MoveTuning.PINBALL_STEP * r.kicks++);
        Moves.forgive(p);
        Feedback.LOGGER.info("[pinball] {} kick {} at {}", p.getScoreboardName(), r.kicks, scale);
        return scale;
    }
}

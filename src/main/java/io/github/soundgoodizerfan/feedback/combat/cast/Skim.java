// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/** Skim, held: fast enough, the fighter runs on the top of any liquid but lava, a little thrust holding them up. Slowed to a walk, they sink. */
final class Skim {

    static final Casts.Hold HOLD = new Casts.Hold(0f, Skim::tick, p -> end(p, "key"));

    private static final class Ride {
        ServerLevel level;
        Vec3 way;
        double speed;
        int on;
    }

    private static final Transient<Ride> HELD = Transient.create();

    private Skim() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p))
            return Casts.refuse(p, "move_barred");
        if (CombatState.of(p).phase() != CombatPhase.SLIDE && Moves.speed(p) < MoveTuning.RUN)
            return Casts.refuse(p, "skim_slow");
        if (!Exhaust.lights(p, SkillKey.SKIM))
            return false;
        Ride r = new Ride();
        r.level = p.serverLevel();
        r.way = Moves.way(p);
        r.speed = Moves.speed(p);
        HELD.put(p.getUUID(), r);
        Feedback.LOGGER.info("[skim] {} ready, speed {}", p.getScoreboardName(), r.speed);
        return true;
    }

    /** The height of the top of a liquid that is not lava right at {@code p}'s feet, or NaN. */
    private static double surface(ServerPlayer p) {
        for (double down : new double[] {-0.05, 0.5}) {
            BlockPos at = BlockPos.containing(p.getX(), p.getY() - down, p.getZ());
            FluidState f = p.level().getFluidState(at);
            if (f.isEmpty() || f.is(FluidTags.LAVA) || !p.level().getFluidState(at.above()).isEmpty())
                continue;
            double top = at.getY() + f.getHeight(p.level(), at);
            if (p.getY() >= top - 0.6 && p.getY() <= top + 0.4)
                return top;
        }
        return Double.NaN;
    }

    private static boolean tick(ServerPlayer p) {
        Ride r = HELD.get(p.getUUID());
        if (r == null)
            return false;
        if (Moves.barred(p) || p.serverLevel() != r.level || !SuitServer.live(p) || !Features.has(p, "thrust")) {
            end(p, "broken off");
            return false;
        }
        double top = surface(p);
        if (Double.isNaN(top) || r.speed < MoveTuning.WALK) {
            r.on = 0;
            r.way = Moves.way(p);
            r.speed = Moves.speed(p);
            return true;
        }
        if (r.on % MoveTuning.SKIM_BURN_EVERY == 0 && SuitServer.lift(p) <= 0f) {
            end(p, "no thrust");
            return false;
        }
        r.speed *= MoveTuning.SKIM_KEEP;
        if (r.on++ > 6 && Moves.speed(p) < r.speed / 2)
            r.speed = Moves.speed(p);
        r.way = Moves.steer(r.way, p, MoveTuning.SKIM_TURN);
        Moves.go(p, new Vec3(r.way.x * r.speed, Mth.clamp((top + MoveTuning.SKIM_RIDE - p.getY()) * 0.5, -0.2, 0.3), r.way.z * r.speed));
        if (p.tickCount % 2 == 0)
            r.level.sendParticles(ParticleTypes.SPLASH, p.getX() - r.way.x, top + 0.05, p.getZ() - r.way.z, 8, 0.25, 0.02, 0.25, 0.1);
        return true;
    }

    private static void end(ServerPlayer p, String why) {
        if (HELD.get(p.getUUID()) == null)
            return;
        HELD.remove(p.getUUID());
        Feedback.LOGGER.info("[skim] {} off: {}", p.getScoreboardName(), why);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.combat.skill.Style;
import io.github.soundgoodizerfan.feedback.combat.skill.Styles;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A move's place among the fight states: what it needs (any one of them), leaves and consumes, read from its node. The three readers below are the
 * single place a modifier rewrites the state grid; acts ask them, never the node. Also the chain payoff, the stamina rebate.
 */
public final class StateMoves {

    /** STAND-INS: how recently your own move must have left the state for the rebate, and the share of the cast's cost it refunds. */
    public static final int REBATE_TICKS = 100;
    public static final float REBATE_SHARE = 0.5f;

    private StateMoves() {
    }

    public static Optional<Style.Skill> skill(String move) {
        List<Styles.Unlocker> us = Styles.get().unlockers(move);
        return us.isEmpty() ? Optional.empty() : Optional.of(us.get(0).skill());
    }

    public static List<FightState> needs(ServerPlayer p, String move) {
        return skill(move).map(Style.Skill::needs).orElse(List.of());
    }

    public static List<FightState> leaves(ServerPlayer p, String move) {
        return skill(move).map(Style.Skill::leaves).orElse(List.of());
    }

    public static boolean consumes(ServerPlayer p, String move) {
        return skill(move).map(Style.Skill::consumes).orElse(false);
    }

    /** The first needed state {@code t} has, if any. */
    private static Optional<FightState> met(List<FightState> needs, LivingEntity t) {
        return needs.stream().filter(s -> FightStates.has(t, s)).findFirst();
    }

    /** No state needed, or {@code t} has one of them. */
    public static boolean ready(ServerPlayer p, String move, LivingEntity t) {
        List<FightState> need = needs(p, move);
        return need.isEmpty() || met(need, t).isPresent();
    }

    /** The body within {@code reach} that has the needed state, nearest the look; for a move that needs none, the nearest body in front. */
    public static @Nullable LivingEntity target(ServerPlayer p, String move, double reach) {
        List<FightState> need = needs(p, move);
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double bestDot = 0.3;
        for (LivingEntity e : Casts.near(p, p.position(), reach)) {
            if (!need.isEmpty() && met(need, e).isEmpty() || e.getBoundingBox().distanceToSqr(eye) > reach * reach || !p.hasLineOfSight(e))
                continue;
            double dot = e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (dot > bestDot) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }

    /** The move landed on {@code t}: spend what it consumed (paying the rebate if your own move left it lately), then leave what it leaves. */
    public static void land(ServerPlayer p, String move, LivingEntity t) {
        Optional<FightState> need = met(needs(p, move), t);
        if (need.isPresent() && consumes(p, move)) {
            FightState s = need.get();
            long since = FightStates.since(t, s);
            if (FightStates.source(t, s).filter(p.getUUID()::equals).isPresent() && since >= 0 && t.level().getGameTime() - since <= REBATE_TICKS) {
                var cast = Casts.find(move);
                if (cast != null)
                    Stamina.gain(p, cast.cost() * REBATE_SHARE);
            }
            FightStates.spend(t, s);
        }
        for (FightState s : leaves(p, move))
            FightStates.put(t, s, s == FightState.STAGGERED ? 0 : FightStates.DEFAULT_TICKS, p);
    }
}

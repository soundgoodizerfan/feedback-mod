// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import io.github.soundgoodizerfan.feedback.core.Later;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A gamma beam held open: each beat it pours for the beat's length, dragging toward the look a little a tick, and the caster's own dose
 * climbs with every beat held without a break. State is the server's alone and is dropped with the caster.
 */
public final class HeldBeam {

    private HeldBeam() {
    }

    private static final int BEAT = 10, GAP = 15;

    private static final class Held {
        Vec3 way;
        long last = Long.MIN_VALUE / 2;
        int beats;
    }

    private static final Map<LivingEntity, Held> HELD = new WeakHashMap<>();

    public static void beat(Work w) {
        LivingEntity caster = w.caster();
        long now = w.level().getGameTime();
        Held held = HELD.computeIfAbsent(caster, c -> new Held());
        if (now - held.last > GAP) {
            held.way = caster.getLookAngle();
            held.beats = 0;
        }
        held.last = now;
        Dose.give(caster, MagicTuning.HELD_SELF_DOSE * (1 + MagicTuning.HELD_SELF_GROWTH * held.beats++));
        NuclearWorks.gammaLance(w, held.way, w.damage(), MagicTuning.HELD_BEAM_DOSE);
        for (int tick = 1; tick < BEAT; tick++) {
            boolean draw = tick % 2 == 0;
            Later.in(tick, () -> {
                if (!caster.isAlive())
                    return;
                held.way = turn(held.way, caster.getLookAngle());
                if (draw)
                    NuclearWorks.beamTrail(w, held.way);
            });
        }
    }

    private static Vec3 turn(Vec3 from, Vec3 to) {
        Vec3 off = to.subtract(from);
        double far = off.length();
        return far <= MagicTuning.HELD_TURN ? to : from.add(off.scale(MagicTuning.HELD_TURN / far)).normalize();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The staging of every jewel cast, one hook from {@link JewelCasts#fire}: keyed by the effect's element (its attunement file) and its
 * side, never by the effect. A ring draws a tracer from the wearer's hand to what was aimed at (a streak on the + side, a jagged bolt on
 * the - side) and a spark at the end; a bangle draws rings at the burst's own radius, expanding on the + side and closing in on the
 * - side. Both open with a small flourish at the wearer. Pure show over the {@link CastFx} procedural effects: one small payload each.
 */
final class JewelFx {

    private static final int FALLBACK = CastFx.STEEL;
    private static final double MAX_RING = 32;

    private JewelFx() {
    }

    /** Where an aimed cast points: the creature in front (chest height), the block looked at, or the end of the reach. */
    static Vec3 aim(JewelEffects.Ctx c) {
        LivingEntity t = JewelEffects.aimedAt(c);
        if (t != null)
            return t.position().add(0, t.getBbHeight() * 0.6, 0);
        BlockHitResult hit = JewelEffects.aimedBlock(c, false);
        return hit != null ? hit.getLocation() : c.p().getEyePosition().add(c.p().getLookAngle().scale(JewelTuning.AIM_RANGE));
    }

    /** The colour of one side of an effect's element. */
    static int colour(JewelCasts.Spec spec) {
        Attunements.Effect e = Attunements.known().get(Feedback.id(spec.effect()));
        AttunementElement el = e == null ? null : e.element();
        return el == null ? FALLBACK : el.colour(spec.mirror());
    }

    /** Draws a cast that happened; {@code aim} is {@link #aim} taken before it ran (null for a burst). */
    static void show(JewelEffects.Ctx c, JewelCasts.Spec spec, Vec3 aim) {
        if (!(c.p().level() instanceof ServerLevel l))
            return;
        int rgb = colour(spec);
        Vec3 look = c.p().getLookAngle(), eye = c.p().getEyePosition();
        if (spec.burst()) {
            float r = (float) Math.min(MAX_RING, c.radius());
            Vec3 feet = c.p().position().add(0, 0.1, 0), chest = c.p().position().add(0, c.p().getBbHeight() * 0.6, 0);
            if (spec.mirror()) {
                CastFx.gather(l, feet, rgb, r, 12);
                CastFx.gather(l, chest, rgb, r, 12);
            } else {
                CastFx.pulse(l, feet, Vec3.ZERO, rgb, r, 10);
                CastFx.pulse(l, chest, Vec3.ZERO, rgb, r, 14);
            }
            CastFx.shards(l, chest, rgb, 0.7f, 5);
            return;
        }
        // a held cast comes from the worn stone (the glasses sit at the eyes), a ring from the hand
        Vec3 hand = spec.held() ? eye.add(look.scale(0.3)) : eye.add(look.scale(0.6)).add(0, -0.3, 0);
        if (aim == null)
            aim = eye.add(look.scale(JewelTuning.AIM_RANGE));
        if (spec.mirror())
            CastFx.bolt(l, hand, aim, rgb, 0.1f, 6);
        else
            CastFx.streak(l, hand, aim, rgb, 0.12f, 5);
        CastFx.gather(l, hand, rgb, 0.5f, 6);
        CastFx.shards(l, aim, rgb, 0.6f, 6);
    }
}

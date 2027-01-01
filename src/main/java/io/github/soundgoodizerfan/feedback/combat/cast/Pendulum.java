// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Pendulum, held: the winch's line catches a block overhead and the fighter swings on it. Their client runs the swing; letting go keeps it. */
final class Pendulum {

    static final Casts.Hold HOLD = new Casts.Hold(0f, Pendulum::tick, Pendulum::letGo);

    private static final Transient<Swing> HELD = Transient.create();

    private Pendulum() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p))
            return Casts.refuse(p, "move_barred");
        WinchDrive w = Lines.drive(p, SkillKey.PENDULUM);
        if (w == null)
            return false;
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(LineTuning.REACH * w.line()));
        BlockHitResult hit = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.MISS || hit.getLocation().y < eye.y + MoveTuning.PENDULUM_ABOVE || !WinchDrive.run(p, 1))
            return Casts.refuse(p, "pendulum_block");
        Swing s = new Swing(p, hit.getBlockPos());
        double length = hit.getLocation().distanceTo(p.position().add(0, p.getBbHeight() * 0.5, 0));
        Lines.out(s, new Tether.Anchor.AtPoint(hit.getLocation()), length);
        HELD.put(p.getUUID(), s);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.2f);
        Feedback.LOGGER.info("[pendulum] {} on {} at {}", p.getScoreboardName(), hit.getBlockPos().toShortString(), length);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Swing s = HELD.get(p.getUUID());
        if (s == null)
            return false;
        if (Lines.of(p) != s) {
            HELD.remove(p.getUUID());
            return false;
        }
        return true;
    }

    private static void letGo(ServerPlayer p) {
        Swing s = HELD.get(p.getUUID());
        if (s == null)
            return;
        HELD.remove(p.getUUID());
        if (Lines.of(p) == s)
            Lines.cut(p);
    }

    private static final class Swing extends Lines.Line {
        private final net.minecraft.core.BlockPos hold;

        Swing(ServerPlayer p, net.minecraft.core.BlockPos hold) {
            super(p, p);
            this.hold = hold;
        }

        @Override
        float kind() {
            return Tether.SWING;
        }

        @Override
        boolean tick() {
            if (Lines.busy(by) || by.level().getBlockState(hold).isAir() || !WinchDrive.run(by, 1))
                return false;
            by.resetFallDistance();
            return true;
        }
    }
}

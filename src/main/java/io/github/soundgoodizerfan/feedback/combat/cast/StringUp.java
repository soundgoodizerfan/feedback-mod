// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** String Up: the line goes over whatever is above a marked body and hoists it. It hangs there, helpless, in reach of a blade, and then it falls. */
final class StringUp {

    private StringUp() {
    }

    static boolean act(ServerPlayer p) {
        WinchDrive w = Lines.drive(p, SkillKey.STRING_UP);
        if (w == null)
            return false;
        LivingEntity t = Weakness.look(p);
        if (t == null || !Weakness.marked(p, t.getUUID()) || t.distanceTo(p) > LineTuning.STRING_REACH * w.line()
                || Allies.of(p, t)
                || t instanceof Player other && !p.canHarmPlayer(other) || Unmoved.on(t) || t.isPassenger() || t.isVehicle())
            return Casts.refuse(p, "string_up_mark");
        Vec3 top = t.position().add(0, t.getBbHeight(), 0);
        var hit = p.level().clip(new ClipContext(top, top.add(0, LineTuning.STRING_ABOVE, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, t));
        if (hit.getType() != HitResult.Type.BLOCK)
            return Casts.refuse(p, "string_up_roof");
        if (!WinchDrive.run(p, 10))
            return false;
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.9f);
        if (Lines.mass(t) > w.force() * LineTuning.HOIST) {
            CombatTicker.stagger(t, LineTuning.STRING_TRIP, ParryTuning.STAGGER_SLOW);
            Casts.push(t, 0, 0.2, 0);
            return true;
        }
        BlockPos beam = hit.getBlockPos();
        double roof = hit.getLocation().y - t.getBbHeight() - 0.1;
        int span = t instanceof Player ? LineTuning.STRING_PLAYER : Disorder.lasts(p, Casts.span(p, LineTuning.STRING_TICKS));
        Lines.out(new Hang(p, t, beam, roof, Lines.rate(w, t), span), new Tether.Anchor.OnBlock(beam), hit.getLocation().y - top.y);
        StateMoves.land(p, SkillKey.STRING_UP, t);
        return true;
    }

    private static final class Hang extends Lines.Line {
        private final BlockPos beam;
        private final double x, z, high, roof, speed;
        private final int span;

        Hang(ServerPlayer p, LivingEntity t, BlockPos beam, double roof, double speed, int span) {
            super(p, t);
            this.beam = beam;
            this.roof = roof;
            this.high = Math.min(t.getY() + LineTuning.STRING_HIGH, roof);
            this.speed = speed;
            this.span = span;
            this.x = t.getX();
            this.z = t.getZ();
        }

        @Override
        boolean tick() {
            if (ticks >= span || Unmoved.on(body) || body.level().getBlockState(beam).getCollisionShape(body.level(), beam).isEmpty())
                return false;
            // In reach of a blade until the last moment, then hauled up to the beam, and let go.
            double to = span - ticks <= LineTuning.STRING_HAUL ? roof : high;
            Casts.fling(body, Mth.clamp((x - body.getX()) * 0.3, -0.3, 0.3), Mth.clamp(to - body.getY(), -0.3, speed), Mth.clamp((z - body.getZ()) * 0.3, -0.3, 0.3));
            body.resetFallDistance();
            CombatTicker.hold(body, 2, ParryTuning.STAGGER_SLOW);
            return true;
        }

        @Override
        void end() {
            CombatTicker.steady(body);
        }
    }
}

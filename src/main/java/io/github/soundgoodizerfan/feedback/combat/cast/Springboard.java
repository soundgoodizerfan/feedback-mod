// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Springboard, held crouched with the shield overhead: an ally who lands on your head, or jumps from it, is thrown high the way they were going. */
final class Springboard {

    static final Casts.Hold HOLD = new Casts.Hold(TeamTuning.SPRING_DRAIN, Springboard::tick, p -> Springboard.UP.remove(p.getUUID()));

    private record Board(Level level, Set<UUID> thrown) {
    }

    private static final Transient<Board> UP = Transient.create();

    private Springboard() {
    }

    static boolean act(ServerPlayer p) {
        if (!p.isShiftKeyDown() || !p.onGround())
            return Casts.refuse(p, "springboard");
        UP.put(p.getUUID(), new Board(p.level(), new HashSet<>()));
        CastFx.shield(p, CastFx.GOLD, 1.4f, 20);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_GUARD.get(), 0.8f, 1.2f);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Board b = UP.get(p.getUUID());
        if (b == null || b.level() != p.level() || !p.isAlive() || !p.isShiftKeyDown() || p.isPassenger() || !Features.has(p, "shield")) {
            UP.remove(p.getUUID());
            return false;
        }
        double top = p.getY() + p.getBbHeight();
        AABB head = new AABB(p.getX() - 1.5, top - 1, p.getZ() - 1.5, p.getX() + 1.5, top + 2, p.getZ() + 1.5);
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, head, e -> e != p && e.isAlive() && !e.isSpectator())) {
            double over = e.getY() - top, side = Math.hypot(e.getX() - p.getX(), e.getZ() - p.getZ());
            if (b.thrown().size() >= TeamTuning.SPRING_ALLIES || e.onGround() || e.isPassenger() || e.isShiftKeyDown() || side > TeamTuning.SPRING_NEAR
                    || over < -TeamTuning.SPRING_BELOW || over > TeamTuning.SPRING_ABOVE || !Allies.of(p, e) || Unmoved.on(e) || !b.thrown().add(e.getUUID()))
                continue;
            Vec3 going = e.getKnownMovement();
            Casts.fling(e, going.x, TeamTuning.SPRING_UP, going.z);
            TeamFlight.fly(e);
            Vec3 at = new Vec3(p.getX(), top, p.getZ());
            CastFx.pulse(p.serverLevel(), at, Vec3.ZERO, CastFx.GOLD, 1.5f, 7);
            CastFx.sound(p.serverLevel(), at, FSounds.CAST_WHOOSH.get(), 1f, 1.3f);
            CastFx.trail(p.serverLevel(), e, new Vec3(0, 0.5, 0), CastFx.GOLD, 0.15f, 12);
            Feedback.LOGGER.info("[springboard] {} throws {}", p.getScoreboardName(), e.getScoreboardName());
        }
        return true;
    }
}

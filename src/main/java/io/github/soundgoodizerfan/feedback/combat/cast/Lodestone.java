// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.CoilDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Lodestone: the coil draws every foe in magnetic metal to the fighter, harder the more they wear, and draws the fighter to one that outweighs them. */
final class Lodestone {

    private Lodestone() {
    }

    static boolean act(ServerPlayer p) {
        CoilDrive c = Coils.drive(p, SkillKey.LODESTONE, false);
        if (c == null)
            return false;
        List<LivingEntity> taken = Casts.near(p, p.position(), Casts.reach(p, CoilTuning.LODE_REACH * c.reach()));
        taken.removeIf(e -> Unmoved.on(e) || Coils.magnetic(e) <= 0f);
        if (taken.isEmpty())
            return Casts.refuse(p, "coil_nobody");
        c.run(p, CoilTuning.LODE_EU);
        LivingEntity heavy = null;
        for (LivingEntity e : taken) {
            PickOnMe.pick(p, e);
            e.setLastHurtByMob(p);
            CastFx.streak(p.serverLevel(), e.getBoundingBox().getCenter(), p.position().add(0, 1, 0), CastFx.STEEL, 0.08f, 8);
            if (Coils.mass(e) > Coils.mass(p) && (heavy == null || e.distanceToSqr(p) < heavy.distanceToSqr(p)))
                heavy = e;
            Feedback.LOGGER.info("[lodestone] {} takes {}: grip {}, {} Mu against {}", p.getScoreboardName(), e.getName().getString(), Coils.magnetic(e), Coils.mass(e), Coils.mass(p));
        }
        LivingEntity anchor = heavy;
        taken.removeIf(e -> Coils.mass(e) > Coils.mass(p));
        CastFx.gather(p.serverLevel(), p.position().add(0, 1, 0), CastFx.STEEL, (float) (CoilTuning.LODE_REACH * c.reach()), 10);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SURGE.get(), 1f, 0.7f);
        draw(p, taken, anchor, c.pull() * Casts.power(p), 0);
        return true;
    }

    private static void draw(ServerPlayer p, List<LivingEntity> taken, LivingEntity anchor, float pull, int tick) {
        taken.removeIf(e -> !e.isAlive() || e.level() != p.level() || e instanceof Player && tick >= CoilTuning.LODE_PLAYER || !haul(e, p, pull * Coils.magnetic(e)));
        LivingEntity to = anchor != null && anchor.isAlive() && anchor.level() == p.level() && !Lines.busy(p) && haul(p, anchor, pull * Coils.magnetic(anchor)) ? anchor : null;
        if (tick < CoilTuning.LODE_TICKS && (to != null || !taken.isEmpty()))
            Casts.later(p, 1, () -> draw(p, taken, to, pull, tick + 1));
    }

    /** Draws {@code e} a tick toward {@code end}. @return false once it is there */
    private static boolean haul(LivingEntity e, LivingEntity end, float grip) {
        Vec3 way = end.position().subtract(e.position());
        double near = CoilTuning.LODE_NEAR + end.getBbWidth() / 2;
        if (grip <= 0f)
            return false;
        if (way.length() <= near) {
            Casts.fling(e, 0, Math.min(0, e.getDeltaMovement().y), 0);
            return false;
        }
        Lines.draw(e, end.position().subtract(way.normalize().scale(near - 0.3)), Math.clamp(CoilTuning.LODE_TOP * grip, CoilTuning.LODE_LEAST, CoilTuning.LODE_TOP));
        return true;
    }
}

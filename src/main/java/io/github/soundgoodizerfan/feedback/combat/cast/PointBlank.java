// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Point blank, always on once owned: a bullet, arrow or bolt landing close staggers by its own work over the target's mass. */
public final class PointBlank {

    /** STAND-IN: blocks from the shooter that count as close. */
    private static final double RANGE = 4;

    private PointBlank() {
    }

    /** A shot of {@code p}'s carrying {@code work} has hurt {@code t}. */
    public static void hit(ServerPlayer p, LivingEntity t, Work work) {
        if (t == p || p.distanceTo(t) > RANGE || t.isDeadOrDying() || !Skills.unlocked(p, SkillKey.POINT_BLANK) || !Rearms.ready(p, SkillKey.POINT_BLANK)
                || !Casts.stagger(p, t, work))
            return;
        Rearms.spend(p, SkillKey.POINT_BLANK);
        StateMoves.land(p, SkillKey.POINT_BLANK, t);
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.pulse(p.serverLevel(), c, p.getLookAngle().scale(-1), 0xFFFFFF, 0.9f, 6);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_PUNCH.get(), 0.9f, 1.3f);
    }
}

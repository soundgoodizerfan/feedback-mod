// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Human shield, always on once owned: the body in your hands takes what was meant for you, until it dies or you let go. */
public final class HumanShield {

    private HumanShield() {
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        LivingEntity body = Grabbing.held(p);
        if (body == null || !body.isAlive() || !Skills.unlocked(p, SkillKey.HUMAN_SHIELD))
            return;
        if (event.getSource().getEntity() == null || event.getSource().getEntity() == body) // a fall or a fire was not aimed at you
            return;
        event.setCanceled(true);
        body.invulnerableTime = 0;
        body.hurt(event.getSource(), event.getAmount());
        Vec3 c = body.getBoundingBox().getCenter();
        CastFx.shards(p.serverLevel(), c, CastFx.STEEL, 0.9f, 5);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_PUNCH.get(), 0.8f, 1f);
    }
}

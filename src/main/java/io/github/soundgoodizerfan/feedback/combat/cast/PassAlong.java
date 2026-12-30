// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Pass Along: the blow you parry goes on into the body you look at. Its owner is staggered as ever. */
public final class PassAlong {

    private PassAlong() {
    }

    /** {@code p} has parried a melee blow of {@code foe}'s, {@code amount} of damage and {@code impact} of work. */
    public static void on(ServerPlayer p, LivingEntity foe, float amount, float impact) {
        if (!Skills.unlocked(p, SkillKey.PASS_ALONG))
            return;
        LivingEntity t = Casts.friend(p, DefenceTuning.PASS_ALONG_REACH,
                e -> e != foe && !(e instanceof ArmorStand) && !Allies.of(p, e) && !(e instanceof Player other && !p.canHarmPlayer(other)));
        if (t == null)
            return;
        t.setLastHurtByPlayer(p);
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().mobAttack(p), amount); // no strike of the weapon: it spends no riposte and adds to no combo
        if (Casts.stagger(p, t, new Work(impact)))
            StateMoves.land(p, SkillKey.PASS_ALONG, t);
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.bolt(p.serverLevel(), p.getEyePosition().add(p.getLookAngle()), c, CastFx.GOLD, 0.12f, 7);
        CastFx.shards(p.serverLevel(), c, CastFx.GOLD, 1f, 6);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_PUNCH.get(), 1f, 0.9f);
    }
}

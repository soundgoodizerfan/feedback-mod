// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Follow-through: a kill by hand readies the next swing at once and quickens the feet for a moment. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class FollowThrough {

    /** [OPEN] stand-in: ticks of speed. */
    private static final int BOOST = 40;

    private FollowThrough() {
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer p && event.getSource().getDirectEntity() == p
                && Skills.unlocked(p, SkillKey.FOLLOW_THROUGH)) {
            // A tick later, so the blow that killed does not reset the swing again after this.
            Casts.later(p, 1, () -> {
                p.attackStrengthTicker = (int) Math.ceil(p.getCurrentItemAttackStrengthDelay());
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundEntityEventPacket(p, (byte) 0));
            });
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, BOOST));
        }
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.UUID;

/** Pick on Me: whoever you hit lately strikes everyone but you more softly. The last fighter to hit a body is the one it is taken with. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class PickOnMe {

    private static final Transient<UUID> PICKED = Transient.create(DefenceTuning.PICK_TICKS);

    private PickOnMe() {
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity t = event.getEntity();
        if (event.getNewDamage() <= 0f || !(event.getSource().getEntity() instanceof ServerPlayer p) || p == t || !t.isAlive() || Allies.of(p, t) || !Skills.unlocked(p, SkillKey.PICK_ON_ME))
            return;
        pick(p, t);
    }

    /** {@code t} is {@code p}'s now, as if they had hit it; nothing without the skill. */
    static void pick(ServerPlayer p, LivingEntity t) {
        if (!Skills.unlocked(p, SkillKey.PICK_ON_ME))
            return;
        if (!p.getUUID().equals(PICKED.get(t.getUUID())))
            CastFx.shards(p.serverLevel(), t.getBoundingBox().getCenter().add(0, t.getBbHeight() * 0.6, 0), CastFx.STEEL, 0.8f, 6);
        PICKED.put(t.getUUID(), p.getUUID());
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (PICKED.size() == 0 || FriendlyFire.passing() || event.getSource().getEntity() == null || event.getSource().getEntity() == event.getEntity())
            return;
        UUID by = PICKED.get(event.getSource().getEntity().getUUID());
        if (by != null && !by.equals(event.getEntity().getUUID()))
            event.setAmount(event.getAmount() * (1f - DefenceTuning.PICK_CUT));
    }
}

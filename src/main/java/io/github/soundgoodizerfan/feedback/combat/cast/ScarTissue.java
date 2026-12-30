// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Scar Tissue: each blow of one kind in a row (a bite, an arrow, a blast) lands softer than the last. A blow of another kind starts again. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ScarTissue {

    private record Scar(String kind, int blows, long at) {
    }

    private static final Transient<Scar> SCARS = Transient.create(RallyTuning.SCAR_TICKS);

    private ScarTissue() {
    }

    /** Run by {@code DamageResolver}, on the defender's side of its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().getEntity() == null || !Skills.unlocked(p, SkillKey.SCAR_TISSUE))
            return;
        Scar s = SCARS.get(p.getUUID());
        if (s == null || !s.kind().equals(event.getSource().getMsgId()))
            return;
        int before = s.at() == p.level().getGameTime() ? s.blows() - 1 : s.blows(); // a volley in one tick is one lesson
        if (before > 0)
            event.setAmount(event.getAmount() * (1f - Math.min(RallyTuning.SCAR_MAX, before * RallyTuning.SCAR_STEP)));
    }

    /** Only a blow that hurt leaves a scar. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0f || !(event.getEntity() instanceof ServerPlayer p) || event.getSource().getEntity() == null || !Skills.unlocked(p, SkillKey.SCAR_TISSUE))
            return;
        String kind = event.getSource().getMsgId();
        long now = p.level().getGameTime();
        Scar s = SCARS.get(p.getUUID());
        boolean same = s != null && s.kind().equals(kind);
        SCARS.put(p.getUUID(), new Scar(kind, !same ? 1 : s.at() == now ? s.blows() : s.blows() + 1, now));
        if (same && s.at() != now)
            CastFx.shards(p.serverLevel(), p.position().add(0, 1, 0), 0xC98A7A, 0.6f, 4);
    }
}

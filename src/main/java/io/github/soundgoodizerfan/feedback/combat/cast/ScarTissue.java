// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Scar Tissue: each blow of one kind in a row (a bite, an arrow, a blast) lands softer than the last. A blow of another kind starts again. */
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
        String kind = event.getSource().getMsgId();
        long now = p.level().getGameTime();
        Scar s = SCARS.get(p.getUUID());
        int before = s != null && s.kind().equals(kind) ? s.blows() : 0;
        if (s == null || before == 0 || s.at() != now) // a volley in one tick is one lesson
            SCARS.put(p.getUUID(), new Scar(kind, before + 1, now));
        if (before == 0)
            return;
        event.setAmount(event.getAmount() * (1f - Math.min(RallyTuning.SCAR_MAX, before * RallyTuning.SCAR_STEP)));
        CastFx.shards(p.serverLevel(), p.position().add(0, 1, 0), 0xC98A7A, 0.6f, 4);
    }
}

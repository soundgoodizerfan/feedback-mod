// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.DamageResolver;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.hit.Wielding;
import io.github.soundgoodizerfan.feedback.core.Transient;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Can Opener (Heavy, always on): a full blow dents the armour it lands on, which then protects less for a while. The deepest dent counts; they do not add up. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class CanOpener {

    private record Dent(float share, long until) {
    }

    private static final Transient<Dent> DENTS = Transient.create();

    private CanOpener() {
    }

    /** The share of its armour {@code body} still has the use of. */
    public static float left(LivingEntity body) {
        Dent d = DENTS.size() == 0 ? null : DENTS.get(body.getUUID());
        return d == null || body.level().getGameTime() >= d.until() ? 1f : 1f - d.share();
    }

    /** After the blow: a dent helps the next one, not the one that made it. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity body = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getSource().getDirectEntity() != p || body == p || DamageResolver.bullet()
                || body.getAttributeValue(Attributes.ARMOR) <= 0 || event.getOriginalDamage() < (Casts.acting(p) ? Casts.blow(p) : p.getAttributeValue(Attributes.ATTACK_DAMAGE)) * HeavyTuning.DENT_BLOW || !Skills.unlocked(p, SkillKey.CAN_OPENER))
            return;
        float heavy = p.getMainHandItem().isEmpty() ? 0f : Wielding.heaviness(p.getMainHandItem());
        float share = Math.max(HeavyTuning.DENT + HeavyTuning.DENT_HEAVY * heavy, 1f - left(body));
        DENTS.put(body.getUUID(), new Dent(share, body.level().getGameTime() + HeavyTuning.DENT_TICKS));
        CastFx.shards(p.serverLevel(), body.getBoundingBox().getCenter(), CastFx.STEEL, 0.8f, 5);
    }
}

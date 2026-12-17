// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Backstab (Veil's root): a melee blow with a quiet weapon on a creature that has not noticed, or has its back turned,
 * lands {@link #MULT} times as hard, more from a crouch. A worn collar takes its share of the extra ({@code Collar}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Backstabs {

    /** [OPEN] stand-ins. */
    private static final float MULT = 2f, SNEAK_MULT = 1.3f;

    /** The target of the last multiplied blow and by how much, so a worn collar can cut the bonus. */
    private static LivingEntity lastTarget;
    private static float lastMult;

    private Backstabs() {
    }

    /** The multiplier of the backstab {@code target} is taking now (1 for none), taking it: a collar reads it once. */
    public static float take(LivingEntity target) {
        if (lastTarget != target)
            return 1f;
        lastTarget = null;
        return lastMult;
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getSource().getDirectEntity() != p)
            return;
        LivingEntity target = event.getEntity();
        if (!(Weakness.unaware(target) || Weakness.backTurned(p, target))
                || WeaponProfile.meleeOf(p).stealth() < QuietHand.HUSH_KILL_STEALTH || !Skills.unlocked(p, SkillKey.BACKSTAB))
            return;
        lastMult = p.isShiftKeyDown() ? MULT * SNEAK_MULT : MULT;
        lastTarget = target;
        event.setAmount(event.getAmount() * lastMult);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.combat.cast.Combo;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Quick switch: the weapon swap that keeps a {@link Combo} going. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MeleeStances {

    private MeleeStances() {
    }

    /** What was held, and what kind of weapon it reads as: its family and the way it would rather strike. */
    private record Held(ItemStack stack, String family) {
    }

    private static final io.github.soundgoodizerfan.feedback.core.Transient<Held> HELD = io.github.soundgoodizerfan.feedback.core.Transient.create();

    /**
     * Quick switch: while a combo runs, swapping to a weapon of a different baked family or way of striking gives the swing back at once, where vanilla
     * would restart the recharge. Spent on the clock, so it is once in a while, not a way to double the swing rate.
     */
    @SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        if (Combo.count(p) == 0) { // only a running combo can be switched in
            HELD.remove(p.getUUID());
            return;
        }
        ItemStack now = p.getMainHandItem();
        Held prev = HELD.get(p.getUUID());
        if (prev != null && !ItemStack.matches(prev.stack(), now)) {
            String fam = kind(now);
            if (fam != null && prev.family() != null && !fam.equals(prev.family()) && Skills.unlocked(p, SkillKey.QUICK_SWITCH)
                    && Rearms.ready(p, SkillKey.QUICK_SWITCH)) {
                p.attackStrengthTicker = (int) Math.ceil(p.getCurrentItemAttackStrengthDelay());
                Rearms.spend(p, SkillKey.QUICK_SWITCH);
            }
        }
        if (prev == null || !ItemStack.matches(prev.stack(), now))
            HELD.put(p.getUUID(), new Held(now.copy(), kind(now)));
    }

    private static String kind(ItemStack stack) {
        var family = io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning.family(stack);
        if (family == null)
            return null;
        // the skill tables are keyed by the old two-way split: a line delivery is a STAB, anything else a SWING
        var preferred = Strike.preferred(stack);
        return family + (preferred != null && preferred.style().delivery() == StrikeStyle.Delivery.LINE ? "STAB" : "SWING");
    }
}

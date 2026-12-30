// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

/** What the levels a fighter has climbed add up to. */
@net.neoforged.fml.common.EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Stats {

    private static final Stat[] ALL = Stat.values();

    private Stats() {
    }

    /** The sum of {@code who}'s levels for {@code stat}, 0 for none and for anything but a player. */
    public static float of(LivingEntity who, Stat stat) {
        if (!(who instanceof Player p))
            return 0f;
        float sum = 0f;
        SkillPools pools = null;
        for (Styles.Raise r : Styles.get().raising(stat)) {
            if (pools == null)
                pools = SkillPools.of(p);
            if (pools.level(r.style()) >= r.level())
                sum += r.amount();
        }
        return sum;
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onHeal(net.neoforged.neoforge.event.entity.living.LivingHealEvent event) {
        float more = of(event.getEntity(), Stat.HEALING_TAKEN);
        if (more > 0f)
            event.setAmount(event.getAmount() * (1 + more));
        if (event.getEntity() instanceof ServerPlayer p)
            event.setAmount(Modifiers.lifeline(p, event.getAmount()));
    }

    /**
     * Brings the vanilla attributes in line with the levels; run at login and respawn and once a second. The modifiers are saved with the
     * player, or the health over the plain twenty would be cut off at every load.
     */
    static void refresh(ServerPlayer p) {
        for (Stat s : ALL) {
            if (s.attribute == null)
                continue;
            var id = Feedback.id("skill_" + s.getSerializedName());
            var attribute = p.getAttribute(s.attribute);
            float want = of(p, s);
            AttributeModifier now = attribute.getModifier(id);
            if ((now == null ? 0 : now.amount()) == want)
                continue;
            attribute.removeModifier(id);
            if (want != 0f)
                attribute.addPermanentModifier(new AttributeModifier(id, want, s.operation));
            if (s == Stat.HEALTH && p.getHealth() > p.getMaxHealth())
                p.setHealth(p.getMaxHealth());
        }
    }
}

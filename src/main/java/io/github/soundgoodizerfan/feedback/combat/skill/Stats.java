// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

/** What a fighter's bought attribute nodes add up to. */
public final class Stats {

    private static final Stat[] ALL = Stat.values();

    private Stats() {
    }

    /** The sum of {@code who}'s bought nodes for {@code stat}, 0 for none and for anything but a player. */
    public static float of(LivingEntity who, Stat stat) {
        if (!(who instanceof Player p))
            return 0f;
        float sum = 0f;
        SkillPools pools = null;
        for (SkillTrees.Unlocker u : SkillTrees.get().raising(stat)) {
            if (pools == null)
                pools = SkillPools.of(p);
            if (pools.has(u.tree(), u.node().id()))
                sum += u.node().effect().amount();
        }
        return sum;
    }

    /**
     * Brings the vanilla attributes in line with the bought nodes; run at login and respawn and once a second. The modifiers are saved with the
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

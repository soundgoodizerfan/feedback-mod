// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.tether;

import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.gear.WornLoad;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import net.minecraft.world.entity.Entity;

/**
 * The mass stand-in for a living thing: bounding-box volume times a density, for want of a mass on
 * mobs (plan 5.18). The parry's stagger computes the same figure inline in {@code Parrying#result};
 * this is the shared form, for that site to call too.
 */
public final class BodyMass {

    private BodyMass() {
    }

    /** STAND-IN: Mu per armour point for a mob that wears no armour items (it has the attribute and no inventory). */
    public static final float ARMOUR_MU_PER_POINT = 2.5f;

    /** STAND-IN: Mu of muscle and callus with each point of health a style's levels give; no other health weighs anything. */
    public static final float MU_PER_HEALTH = 4f;

    /** Mu of everything {@code e} wears, armour and curios, by each piece's real mass ({@link WornLoad#mass}). */
    public static float worn(net.minecraft.world.entity.LivingEntity e) {
        return WornLoad.mass(e);
    }

    /** What worn armour leaves of the speed a heave gives {@code e}: the same work moves more mass. */
    public static double drag(net.minecraft.world.entity.LivingEntity e) {
        float body = of(e);
        return Math.sqrt(body / (body + worn(e)));
    }

    /** STAND-IN: the armour attribute times {@link #ARMOUR_MU_PER_POINT}, for a wearer whose pieces carry no mass. */
    public static float standIn(net.minecraft.world.entity.LivingEntity e) {
        return (float) e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) * ARMOUR_MU_PER_POINT;
    }

    /** Stand-in mass in Mu. */
    public static float of(Entity e) {
        if (e instanceof net.minecraft.world.entity.player.Player p)
            return ParryTuning.PLAYER_MASS + Stats.of(p, Stat.HEALTH) * MU_PER_HEALTH;
        return e.getBbWidth() * e.getBbWidth() * e.getBbHeight() * ParryTuning.BBOX_DENSITY
                * (e.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD) ? ParryTuning.UNDEAD_DENSITY_SHARE : 1f);
    }
}

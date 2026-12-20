// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Hauberk (spec 5.4, armour): rings catch a cutting edge, so a blow from a bladed weapon (a modular
 * blade, or anything in the sword or axe tags) does {@code slash_mult} of its damage; but a blow
 * from a crushing one (a modular maul, or the mace-enchantable tag) goes through the rings and the
 * padding at {@code blunt_mult}. Everything else is unchanged. Worn: counts once.
 */
public final class Mail implements ModularTrait {

    @Override
    public void onWornHurt(LivingIncomingDamageEvent event, LivingEntity wearer, ItemStack piece, Params params) {
        boolean bolt = event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE);
        // A point finds the rings: an arrow or bolt through mail, or a spear's thrust, opens a wound that bleeds.
        if (bolt)
            Billhook.open(wearer, event.getSource().getEntity(), params.get("pierce_bleed_seconds", 4f), params.get("pierce_bleed_damage", 1f));
        if (!(event.getSource().getDirectEntity() instanceof LivingEntity attacker))
            return;
        ItemStack weapon = io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource.weapon(attacker, event.getSource());
        String family = io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile.shape(weapon);
        // A built weapon's blow class is its strike style's; anything else falls to its shape.
        var style = io.github.soundgoodizerfan.feedback.combat.hit.Strike.of(attacker, weapon);
        var blow = style == null ? null : style.style().blow();
        boolean edged = blow == null ? "blade".equals(family) : blow == io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle.Blow.SLASH;
        if (blow == io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle.Blow.PIERCE)
            Billhook.open(wearer, attacker, params.get("pierce_bleed_seconds", 4f), params.get("pierce_bleed_damage", 1f));
        else if (blow == io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle.Blow.BLUNT || blow == null && ("hammer".equals(family) || (family == null && weapon.is(ItemTags.MACE_ENCHANTABLE))))
            event.setAmount(event.getAmount() * bluntMult(params));
        else if (edged || (family == null && (weapon.is(ItemTags.SWORDS) || weapon.is(ItemTags.AXES))))
            event.setAmount(event.getAmount() * slashMult(params));
    }

    /** The share of a blunt blow's damage the wearer takes ({@link #onWornHurt}; over 1 for rings against a crushing blow). */
    public static float bluntMult(Params params) {
        return params.get("blunt_mult", 1.3f);
    }

    /** The share of a slash's damage the wearer takes. */
    public static float slashMult(Params params) {
        return params.get("slash_mult", 0.75f);
    }
}

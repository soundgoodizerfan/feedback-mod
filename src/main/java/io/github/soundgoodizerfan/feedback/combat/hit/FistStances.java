// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.combat.DamageResolver;


import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.modular.trait.Billhook;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What worn fists add to a barehanded blow: plated gauntlets their weight, suit blades their edge, claws a bleed. */
public final class FistStances {

    private FistStances() {
    }

    private static boolean unarmed(ServerPlayer p) {
        return Stances.mainHand(p).isEmpty();
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        var source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer p) || source.getDirectEntity() != p
                || !source.is(DamageTypes.PLAYER_ATTACK) || DamageResolver.bullet() || !unarmed(p)
                || StrikeSource.hand(source) != InteractionHand.MAIN_HAND && !Stances.bare(p))
            return;
        LivingEntity target = event.getEntity();
        // Worn gauntlets add to every barehanded swing, at the swing's charge like vanilla's own scaling. A cast's blow has them in it already (Casts.blow).
        float fist = io.github.soundgoodizerfan.feedback.combat.cast.Casts.acting(p) ? 0f : CombatGear.of(p).fist();
        if (fist > 0) {
            float charge = p.getAttackStrengthScale(0.5f);
            event.setAmount(event.getAmount() + fist * (0.2f + charge * charge * 0.8f));
        }
        // Mantis blades out on the empty hand add their edge to the blow, at the same charge, and the glove wears by what they met.
        var blades = io.github.soundgoodizerfan.feedback.suit.SuitBlades.striking(p);
        if (!blades.isEmpty()) {
            float charge = p.getAttackStrengthScale(0.5f);
            event.setAmount(event.getAmount() + io.github.soundgoodizerfan.feedback.suit.SuitBlades.damage(blades) * (0.2f + charge * charge * 0.8f));
            io.github.soundgoodizerfan.feedback.suit.SuitBlades.struck(p, blades, target);
        }
        var glove = CombatGear.platedGlove(p);
        io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.wetUse(glove, p);
        var plate = ModularGlove.plateParams(glove);
        if (plate.containsKey("bleed_damage")) {
            Billhook.open(target, p, plate.getOrDefault("bleed_seconds", 5f), plate.get("bleed_damage"), glove);
        }
    }
}

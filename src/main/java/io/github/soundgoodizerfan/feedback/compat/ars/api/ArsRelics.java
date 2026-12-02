// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractCaster;
import com.hollingsworth.arsnouveau.api.spell.EntitySpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.IWrappedCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.LivingCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.PlayerCaster;

import io.github.soundgoodizerfan.feedback.modular.type.Modular;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * The Enchanter's Sword converted: the blade relic made from it keeps the spell scribed on it (the {@code ars_nouveau:spell_caster} component rides
 * the converted stack), and a blow that lands with such a modular weapon in the main hand casts that spell on the target, as the sword's own
 * {@code hurtEnemy} does. The spell is cast by Ars's resolver as for the original, so its mana cost is Ars's. The shield (no ability beyond a plain
 * shield) and the gauntlet (a cast on use, scribed at a spell book) are not converted: neither has a use a Feedback part would keep.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): that {@code EnchantersSword.hurtEnemy} resolves the
 * scribed spell on the struck entity with {@code SpellResolver.onCastOnEntity}, the caster registry lookup and the wrapped-caster classes.
 * Rejected: its item classes, models and mana discount.
 */
final class ArsRelics {

    private ArsRelics() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(ArsRelics::hit);
    }

    private static void hit(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || !(attacker.level() instanceof ServerLevel level)
                || event.getSource().getDirectEntity() != event.getSource().getEntity())
            return;
        ItemStack stack = attacker.getMainHandItem();
        if (!(stack.getItem() instanceof Modular))
            return;
        AbstractCaster<?> caster = SpellCasterRegistry.from(stack);
        if (caster == null || caster.getSpell().isEmpty())
            return;
        IWrappedCaster wrapped = attacker instanceof Player player ? new PlayerCaster(player) : new LivingCaster(attacker);
        SpellContext context = new SpellContext(level, caster.modifySpellBeforeCasting(level, attacker, InteractionHand.MAIN_HAND, caster.getSpell()), attacker, wrapped, stack);
        SpellResolver resolver = attacker instanceof Player ? new SpellResolver(context) : new EntitySpellResolver(context);
        resolver.onCastOnEntity(stack, new EntityHitResult(event.getEntity()).getEntity(), InteractionHand.MAIN_HAND);
    }
}

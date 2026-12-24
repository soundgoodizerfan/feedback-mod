// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.hollingsworth.arsnouveau.api.event.ScribesTableInteractEvent;
import com.hollingsworth.arsnouveau.api.item.ICasterTool;
import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractCaster;
import com.hollingsworth.arsnouveau.api.spell.EntitySpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.IWrappedCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.LivingCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.PlayerCaster;
import com.hollingsworth.arsnouveau.api.spell.SpellCaster;
import com.hollingsworth.arsnouveau.common.items.SpellBook;
import com.hollingsworth.arsnouveau.common.items.SpellParchment;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;

/**
 * The Enchanter's Sword converted or crafted: a build with the blade relic is scribed at a Scribe's Table, and keeps the spell scribed on it (the {@code ars_nouveau:spell_caster} component rides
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
        NeoForge.EVENT_BUS.addListener(ArsRelics::scribe);
    }

    private static final ResourceLocation BLADE = Feedback.id("enchanters_sword");

    /** A modular build with the enchanter blade on a Scribe's Table takes a spell as the sword does, by the sword's own scribing rules. */
    private static void scribe(ScribesTableInteractEvent event) {
        // Read as a container: the tile's own class drags in its animation library, which we do not compile against.
        if (!(event.level.getBlockEntity(event.pos) instanceof Container tile))
            return;
        ItemStack table = tile.getItem(0), held = event.player.getItemInHand(event.hand);
        if (event.hand != InteractionHand.MAIN_HAND || !(held.getItem() instanceof SpellBook || held.getItem() instanceof SpellParchment
                || held.getItem() == ItemsRegistry.MANIPULATION_ESSENCE.asItem()))
            return;
        GearBuild design = table.getItem() instanceof Modular ? ModularStacks.build(table) : null;
        boolean blade = design != null && design.fills().stream().anyMatch(part -> BLADE.equals(GearBake.main(part, GearData.known())));
        if (!blade && !reactive(table, event.player))
            return;
        if (!event.level.isClientSide) {
            if (!table.has(DataComponentRegistry.SPELL_CASTER))
                table.set(DataComponentRegistry.SPELL_CASTER, new SpellCaster());
            boolean took = ((ICasterTool) ItemsRegistry.ENCHANTERS_SWORD.get()).onScribe(event.level, event.pos, event.player, event.hand, table);
            Feedback.LOGGER.debug("Scribing an enchanter blade build at {}: {}", event.pos, took);
            tile.setChanged();
            var state = event.level.getBlockState(event.pos);
            event.level.sendBlockUpdated(event.pos, state, state, 2);
        }
        event.setCanceled(true);
    }

    private static boolean reactive(ItemStack stack, LivingEntity holder) {
        return ArsReactive.level(stack, "reactive", holder) + ArsReactive.level(stack, "reactive_wielder", holder)
                + ArsReactive.level(stack, "reactive_attacker", holder)
                + ArsReactive.level(stack, "bed_reactive", holder) > 0;
    }

    private static void hit(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || !(attacker.level() instanceof ServerLevel level)
                || event.getSource().getDirectEntity() != event.getSource().getEntity())
            return;
        ItemStack stack = attacker.getMainHandItem();
        // A Reactive build casts its one spell by the word's own rules (ArsReactive), not twice.
        if (!(stack.getItem() instanceof Modular) || reactive(stack, attacker))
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

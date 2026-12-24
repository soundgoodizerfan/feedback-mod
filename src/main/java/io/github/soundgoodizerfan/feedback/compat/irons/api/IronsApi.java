// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;

import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Everything of Feedback's that names an Iron's Spells 'n Spellbooks type, loaded only through {@link #init} (called by reflection from
 * {@code Feedback} when {@code irons_spellbooks} is loaded; this package is compile-only against a local copy of the Iron's jar).
 * A staggered or silenced fighter cannot start a cast and loses the one they are in; and the ward gauge reads the mana pool through {@link #fill}.
 * Casting costs no stamina and no stamina meter is read or written here.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons and datapacks that use it as a dependency are permitted by its licence):
 * the public events {@code SpellPreCastEvent} (cancellable), the player's {@code MagicData} (mana), {@code Utils.serverSideCancelCast} and the
 * {@code MAX_MANA} attribute. Rejected: its code, assets, spell values and its mana economy (Feedback keeps stamina as the only combat meter and
 * converts nothing between the two).
 */
public final class IronsApi {

    private IronsApi() {
    }

    public static void init(IEventBus modBus) {
        IronsSchool.register(modBus);
        IronsSpells.register(modBus);
        IronsEntities.register(modBus);
        IronsSpellGun.init();
        IronsItems.register(modBus);
        IronsStaff.init();
        NeoForge.EVENT_BUS.addListener(IronsApi::preCast);
        NeoForge.EVENT_BUS.addListener(IronsApi::tick);
        NeoForge.EVENT_BUS.addListener(IronsApi::mobTick);
        IronsRelics.init();
    }

    /** Staggered, or silenced by a quelled part. */
    private static boolean staggered(Player player) {
        return CombatState.of(player).phase() == CombatPhase.STAGGER || !player.level().isClientSide && io.github.soundgoodizerfan.feedback.modular.attunement.QuellKinds.silenced(player);
    }

    /** A staggered or silenced fighter cannot begin a cast. */
    private static void preCast(SpellPreCastEvent event) {
        if (staggered(event.getEntity()))
            event.setCanceled(true);
    }

    /** A cast already running is broken by the blow that staggers or silences the caster. */
    private static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && MagicData.getPlayerMagicData(player).isCasting() && staggered(player))
            Utils.serverSideCancelCast(player);
    }

    /** The same for Iron's own casters, which fire no cast event. */
    private static void mobTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (event.getEntity() instanceof io.redspace.ironsspellbooks.api.entity.IMagicEntity caster && caster.isCasting()
                && event.getEntity() instanceof net.minecraft.world.entity.LivingEntity mob && !mob.level().isClientSide
                && io.github.soundgoodizerfan.feedback.modular.attunement.QuellKinds.silenced(mob))
            caster.cancelCast();
    }

    /** Whether the player's Iron's pool holds {@code mana}; takes it too when {@code take}. */
    public static boolean spend(Player player, float mana, boolean take) {
        MagicData data = MagicData.getPlayerMagicData(player);
        if (data.getMana() < mana)
            return false;
        if (take)
            data.addMana(-mana);
        return true;
    }

    /** Puts {@code mana} into the pool (negative takes), never past empty or full; returns the change made. */
    public static float add(Player player, float mana) {
        MagicData data = MagicData.getPlayerMagicData(player);
        float before = data.getMana();
        float max = (float) player.getAttributeValue(AttributeRegistry.MAX_MANA);
        data.setMana(Math.max(0f, Math.min(max, before + mana)));
        return data.getMana() - before;
    }

    /** The share of the player's Iron's mana pool that is full, 0 to 1. */
    public static float fill(Player player) {
        float max = (float) player.getAttributeValue(AttributeRegistry.MAX_MANA);
        return max <= 0f ? 0f : Math.min(1f, MagicData.getPlayerMagicData(player).getMana() / max);
    }
}

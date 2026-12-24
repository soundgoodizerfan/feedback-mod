// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.JewelMana;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The mana words, only with Ars Nouveau or Iron's Spells: Hollow and Well shrink or swell a mana pool, Siphon and Font slow or speed its
 * filling. Quell on the wearer holds the pool at nothing and Kindle gives a little of both. Only players have pools. Attributes are reached by
 * id, the pools through {@link JewelMana}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ManaKinds {

    /** Per level: Ars's own Mana Boost and Mana Regen figures; Iron's regeneration is a share of its pool. */
    private static final double WELL_MANA = 25, KINDLE_MANA = 10, FONT_REGEN = 2, KINDLE_REGEN = 1;
    private static final double FONT_SHARE = 0.05, KINDLE_SHARE = 0.02;
    /** Mana a level of Siphon or Font moves on a blow. [OPEN] until played */
    private static final float MOVED = 10;
    /** Ticks a level of Hollow or Well changes a struck pool, and how long a night in an attuned bed changes one. [OPEN] until played */
    private static final int BLOW_TICKS = 60, NIGHT_TICKS = 12000;
    private static final String SHIFT = "feedback_mana_shift", SHIFT_UNTIL = "feedback_mana_shift_until";

    private static final ResourceLocation MAX = Feedback.id("word_max_mana"), REGEN = Feedback.id("word_mana_regen"),
            QUELLED = Feedback.id("word_mana_quelled");

    private ManaKinds() {
    }

    public static void register() {
        AttunementKinds.onStrike("hollow", (event, a) -> shift(event.getEntity(), -a.level(), BLOW_TICKS * a.level()));
        AttunementKinds.onStrike("well", (event, a) -> shift(event.getEntity(), a.level(), BLOW_TICKS * a.level()));
        AttunementKinds.onStruck("hollow_attacker", (attacker, a) -> shift(attacker, -a.level(), BLOW_TICKS * a.level()));
        AttunementKinds.onStruck("well_attacker", (attacker, a) -> shift(attacker, a.level(), BLOW_TICKS * a.level()));
        AttunementKinds.onStrike("siphon", (event, a) -> move(event.getEntity(), event.getSource().getEntity(), MOVED * a.level()));
        AttunementKinds.onStrike("font", (event, a) -> move(event.getSource().getEntity(), event.getEntity(), MOVED * a.level()));
        AttunementKinds.onAnswer("siphon_attacker", (attacker, wearer, a) -> move(attacker, wearer, MOVED * a.level()));
        AttunementKinds.onAnswer("font_attacker", (attacker, wearer, a) -> move(wearer, attacker, MOVED * a.level()));
    }

    /** {@code who}'s pool is {@code levels} of Well bigger (negative: smaller) for {@code ticks}; the latest touch wins. */
    private static void shift(LivingEntity who, int levels, int ticks) {
        if (!(who instanceof Player))
            return;
        who.getPersistentData().putInt(SHIFT, levels);
        who.getPersistentData().putLong(SHIFT_UNTIL, who.level().getGameTime() + ticks);
    }

    /** Up to {@code mana} leaves one pool and arrives in another; a body with no pool gives nothing and takes nothing. */
    private static void move(Entity from, Entity to, float mana) {
        if (from instanceof ServerPlayer giver && to instanceof ServerPlayer taker)
            JewelMana.add(taker, -JewelMana.add(giver, -mana));
    }

    /** What an attuned bed does for the sleeper's pool. */
    static void wake(ServerPlayer player, int well, int font, int siphon) {
        if (well != 0)
            shift(player, well, NIGHT_TICKS);
        if (siphon > 0)
            JewelMana.drain(player);
        else if (font > 0)
            JewelMana.fill(player);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0)
            return;
        boolean ars = ModList.get().isLoaded("ars_nouveau"), irons = ModList.get().isLoaded("irons_spellbooks");
        if (!ars && !irons)
            return;
        // With Ars 'n Spells the two pools are one, and Iron's attributes are the ones it reads.
        if (ars && ModList.get().isLoaded("ars_n_spells"))
            ars = false;
        int kindle = TideKinds.carried(player, "kindle_wielder");
        int shifted = player.getPersistentData().getLong(SHIFT_UNTIL) > player.level().getGameTime() ? player.getPersistentData().getInt(SHIFT) : 0;
        int pool = TideKinds.carried(player, "well_wielder") - TideKinds.carried(player, "hollow_wielder") + shifted;
        int flow = TideKinds.carried(player, "font_wielder") - TideKinds.carried(player, "siphon_wielder");
        boolean quelled = TideKinds.carried(player, "quell_wielder") > 0;
        if (irons) {
            sync(player, "irons_spellbooks", "max_mana", MAX, WELL_MANA * pool + KINDLE_MANA * kindle, Operation.ADD_VALUE);
            sync(player, "irons_spellbooks", "mana_regen", REGEN, FONT_SHARE * flow + KINDLE_SHARE * kindle, Operation.ADD_MULTIPLIED_BASE);
            quell(player, "irons_spellbooks", "max_mana", quelled);
        }
        if (ars) {
            sync(player, "ars_nouveau", "ars_nouveau.perk.max_mana", MAX, WELL_MANA * pool + KINDLE_MANA * kindle, Operation.ADD_VALUE);
            sync(player, "ars_nouveau", "ars_nouveau.perk.mana_regen", REGEN, FONT_REGEN * flow + KINDLE_REGEN * kindle, Operation.ADD_VALUE);
            quell(player, "ars_nouveau", "ars_nouveau.perk.max_mana", quelled);
        }
        if (quelled)
            JewelMana.drain(player);
    }

    private static void quell(Player player, String mod, String attribute, boolean quelled) {
        sync(player, mod, attribute, QUELLED, quelled ? -1 : 0, Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void sync(Player player, String mod, String path, ResourceLocation id, double amount, Operation operation) {
        Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath(mod, path)).orElse(null);
        if (attribute != null)
            TideKinds.sync(player, attribute, id, amount, operation);
    }
}

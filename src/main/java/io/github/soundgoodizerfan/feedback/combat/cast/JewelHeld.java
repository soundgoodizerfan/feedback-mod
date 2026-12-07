// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * The amulet's held casts: the aimed form of an attuned stone's effect, run while the cast key is down. A <b>charge</b> effect gathers
 * while held and fires once on release, at the stone's level plus the levels the hold earned ({@link JewelTuning#AMULET_LEVEL_BONUS} over
 * {@link JewelTuning#AMULET_CHARGE_TICKS}), paying its experience then; a blow taken while charging breaks it and pays nothing. A
 * <b>channel</b> effect re-runs every {@link JewelTuning#CHANNEL_PULSE} ticks for {@link JewelTuning#CHANNEL_XP_SHARE} of a cast's
 * experience a pulse, and ends on release, with no experience left or with nothing to act on; its cooldown starts when it ends. The
 * wear of a channel is a whole cast's worth for every {@link JewelTuning#CHANNEL_PULSES_PER_CAST} pulses. Held through {@link Casts.Hold};
 * one hold at a time per player, so one small record per holder and no per-tick allocation.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class JewelHeld {

    /** The effects (attunement file name, with {@code _mirror}) that channel; every other side charges. Whole families by prefix below. */
    private static final Set<String> CHANNELS = Set.of("heat", "heat_mirror", "rile", "rile_mirror", "gleam", "gleam_mirror", "sponge", "sponge_mirror",
            "tide", "charge", "charge_mirror", "impulse", "impulse_mirror", "scatter_mirror", "mend", "mend_mirror", "hunger", "hunger_mirror",
            "bloom", "fury", "fury_mirror");

    /** Whether a side of an effect channels (else it charges). */
    static boolean channels(String effect, boolean mirror) {
        String key = effect + (mirror ? "_mirror" : "");
        return CHANNELS.contains(key) || effect.startsWith("ward_") || effect.startsWith("dowse_");
    }

    private static final class State {
        final String id;
        final JewelCasts.Spec spec;
        final boolean channel;
        int age;
        int pulses;

        State(String id, JewelCasts.Spec spec) {
            this.id = id;
            this.spec = spec;
            this.channel = channels(spec.effect(), spec.mirror());
        }
    }

    private static final Map<UUID, State> HELD = new HashMap<>();

    private JewelHeld() {
    }

    /** The press: starts the hold when the technique is ready and a whole curio grants it. Nothing is paid until it fires. */
    static boolean begin(ServerPlayer p, String id, JewelCasts.Spec spec) {
        if (JewelCasts.granting(p, id).isEmpty() || !JewelCasts.ready(p, id))
            return false;
        HELD.put(p.getUUID(), new State(id, spec));
        Feedback.LOGGER.debug("amulet cast {}: {} begins", id, HELD.get(p.getUUID()).channel ? "channel" : "charge");
        return true;
    }

    /** Each tick of the hold: false once it has ended itself (taken off, broken off by a blow, or a channel with nothing left to do). */
    static boolean tick(ServerPlayer p) {
        State s = HELD.get(p.getUUID());
        if (s == null)
            return false;
        List<ItemStack> curios = JewelCasts.granting(p, s.id);
        if (curios.isEmpty()) {
            HELD.remove(p.getUUID());
            return false;
        }
        if (s.channel) {
            if (s.age % JewelTuning.CHANNEL_PULSE == 0) {
                boolean wears = s.pulses % JewelTuning.CHANNEL_PULSES_PER_CAST == 0;
                if (!JewelCasts.fire(p, s.id, s.spec, curios, 0, JewelTuning.CHANNEL_XP_SHARE, wears, false)) {
                    finish(p, s);
                    HELD.remove(p.getUUID());
                    return false;
                }
                s.pulses++;
            }
        } else if (s.age % 5 == 0 && p.level() instanceof ServerLevel l) {
            // the gather ring at the stone grows with the charge
            float charge = Math.min(1f, s.age / (float) JewelTuning.AMULET_CHARGE_TICKS);
            Vec3 chest = p.position().add(0, p.getBbHeight() * 0.7, 0);
            CastFx.gather(l, chest, JewelFx.colour(s.spec), 0.4f + 0.8f * charge, 6);
        }
        s.age++;
        return true;
    }

    /** The key let go: a charge fires at what it gathered, a channel ends. */
    static void letGo(ServerPlayer p) {
        State s = HELD.remove(p.getUUID());
        if (s == null)
            return;
        if (s.channel) {
            finish(p, s);
            return;
        }
        int bonus = Math.round(Math.min(1f, s.age / (float) JewelTuning.AMULET_CHARGE_TICKS) * JewelTuning.AMULET_LEVEL_BONUS);
        List<ItemStack> curios = JewelCasts.granting(p, s.id);
        Feedback.LOGGER.debug("amulet cast {}: released after {} ticks, +{} levels", s.id, s.age, bonus);
        if (!curios.isEmpty())
            JewelCasts.fire(p, s.id, s.spec, curios, bonus, 1f, true, true);
    }

    /** A channel that landed at least once starts its cooldown now. */
    private static void finish(ServerPlayer p, State s) {
        if (s.pulses == 0)
            return;
        JewelEffects.Effect effect = JewelEffects.get(s.spec.effect(), s.spec.mirror());
        if (effect != null)
            Rearms.spendFor(p, s.id, effect.tier().cooldown);
        Feedback.LOGGER.debug("amulet cast {}: channel ended after {} pulses", s.id, s.pulses);
    }

    /** A blow taken breaks a charge off: nothing is paid, nothing fires. A channel carries on. */
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        State s = HELD.get(p.getUUID());
        if (s != null && !s.channel && event.getNewDamage() > 0) {
            HELD.remove(p.getUUID());
            p.displayClientMessage(Component.translatable("gui.feedback.cast.fail.broken").withStyle(net.minecraft.ChatFormatting.RED), true);
        }
    }
}

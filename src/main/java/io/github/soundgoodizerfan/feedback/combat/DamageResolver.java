// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Brace;
import io.github.soundgoodizerfan.feedback.combat.cast.GritTeeth;
import io.github.soundgoodizerfan.feedback.combat.cast.HumanShield;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelCharms;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelStates;
import io.github.soundgoodizerfan.feedback.combat.cast.MarkAndFire;
import io.github.soundgoodizerfan.feedback.combat.cast.Pavise;
import io.github.soundgoodizerfan.feedback.combat.cast.RisingTempo;
import io.github.soundgoodizerfan.feedback.combat.cast.StaffGuard;
import io.github.soundgoodizerfan.feedback.combat.hit.FistStances;
import io.github.soundgoodizerfan.feedback.combat.hit.MeleeStances;
import io.github.soundgoodizerfan.feedback.combat.hit.Momentum;
import io.github.soundgoodizerfan.feedback.combat.hit.Strike;
import io.github.soundgoodizerfan.feedback.combat.parry.Parrying;
import io.github.soundgoodizerfan.feedback.combat.roll.Rolling;
import io.github.soundgoodizerfan.feedback.combat.skill.Backstabs;
import io.github.soundgoodizerfan.feedback.combat.skill.BowCraft;
import io.github.soundgoodizerfan.feedback.combat.skill.QuietHand;
import io.github.soundgoodizerfan.feedback.combat.skill.Tipping;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.combat.tether.Tethers;

import java.util.List;
import java.util.function.Consumer;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The one place the combat side of {@link LivingIncomingDamageEvent} is ordered. Each combat contributor is a plain {@code public static} method and is
 * listed here in a {@link Phase}; this class holds the only subscribers for them, one per phase at that phase's event priority, and runs a phase's
 * contributors in the order of its list. A cancelled event ends the run (the bus would not deliver it to the next subscriber either). Add a contributor by
 * adding it to its phase's list; do not subscribe to the event from combat code.
 * <p>
 * The phases, in order: {@link Phase#AVOID} (the blow is cancelled: roll, staff guard, charm, parry), {@link Phase#REDIRECT} (the blow is moved or
 * absorbed: shields, braces, marks, weakness, the parry's answer), {@link Phase#BLOW} (attacker and defender multipliers and flats, then the floor),
 * {@link Phase#AFTER} (jewel states) and {@link Phase#LAST} (what must see the final amount). Anything outside combat (modular traits, attunements,
 * potions, suits) keeps its own subscribers and runs around these by event priority; {@code ArmourCurve} stays its own subscriber on the armour reduction.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class DamageResolver {

    /** A phase of resolution; the event priority it runs at is fixed so it sits in the same place among the non-combat subscribers. */
    public enum Phase {
        AVOID(EventPriority.HIGHEST), REDIRECT(EventPriority.HIGH), BLOW(EventPriority.NORMAL), AFTER(EventPriority.LOW), LAST(EventPriority.LOWEST);

        public final EventPriority priority;

        Phase(EventPriority priority) {
            this.priority = priority;
        }
    }

    private static final List<Consumer<LivingIncomingDamageEvent>> AVOID = List.of(Rolling::onIncoming, StaffGuard::onIncoming, Parrying::onIncoming,
            JewelCharms::onHurt);
    private static final List<Consumer<LivingIncomingDamageEvent>> REDIRECT = List.of(HumanShield::onIncoming, Brace::onBraced, MarkAndFire::onDamage,
            Pavise::onIncoming, Weakness::onDamage, Parrying::onAnswer);
    private static final List<Consumer<LivingIncomingDamageEvent>> BLOW = List.of(Strike::onIncoming, Momentum::onDamage, FistStances::onIncoming,
            MeleeStances::onIncoming, RisingTempo::onBlow, Backstabs::onIncoming, BowCraft::onIncoming, Tipping::onBlow, Tethers::onIncomingDamage,
            WitherCore::onDamage, GritTeeth::onIncoming, Parrying::onRiposte);
    private static final List<Consumer<LivingIncomingDamageEvent>> AFTER = List.of(JewelStates::onIncoming);
    private static final List<Consumer<LivingIncomingDamageEvent>> LAST = List.of(QuietHand::onBlow);

    private DamageResolver() {
    }

    private static void run(List<Consumer<LivingIncomingDamageEvent>> phase, LivingIncomingDamageEvent event) {
        for (Consumer<LivingIncomingDamageEvent> contributor : phase) {
            if (event.isCanceled())
                return;
            contributor.accept(event);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void avoid(LivingIncomingDamageEvent event) {
        run(AVOID, event);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void redirect(LivingIncomingDamageEvent event) {
        run(REDIRECT, event);
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void blow(LivingIncomingDamageEvent event) {
        run(BLOW, event);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void after(LivingIncomingDamageEvent event) {
        run(AFTER, event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void last(LivingIncomingDamageEvent event) {
        run(LAST, event);
    }
}

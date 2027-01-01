// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat;

import io.github.soundgoodizerfan.feedback.combat.cast.MarkAndFire;
import io.github.soundgoodizerfan.feedback.combat.cast.Unmoved;
import io.github.soundgoodizerfan.feedback.combat.cast.Planted;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Bind;
import io.github.soundgoodizerfan.feedback.combat.cast.Brace;
import io.github.soundgoodizerfan.feedback.combat.cast.Catching;
import io.github.soundgoodizerfan.feedback.combat.cast.GritTeeth;
import io.github.soundgoodizerfan.feedback.combat.cast.HeatSink;
import io.github.soundgoodizerfan.feedback.combat.cast.HumanShield;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelCharms;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelStates;
import io.github.soundgoodizerfan.feedback.combat.cast.PickOnMe;
import io.github.soundgoodizerfan.feedback.combat.cast.ScarTissue;
import io.github.soundgoodizerfan.feedback.combat.cast.StaffGuard;
import io.github.soundgoodizerfan.feedback.combat.cast.StepIn;
import io.github.soundgoodizerfan.feedback.combat.cast.Toro;
import io.github.soundgoodizerfan.feedback.combat.hit.FistStances;
import io.github.soundgoodizerfan.feedback.combat.hit.Strike;
import io.github.soundgoodizerfan.feedback.combat.parry.Parrying;
import io.github.soundgoodizerfan.feedback.combat.roll.Rolling;
import io.github.soundgoodizerfan.feedback.combat.roll.Sliding;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.combat.tether.Tethers;
import io.github.soundgoodizerfan.feedback.machine.creeper.CreeperEvents;
import io.github.soundgoodizerfan.feedback.modular.attunement.BlendKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.ChargeKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.ConductKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.EdgeKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.ElementWard;
import io.github.soundgoodizerfan.feedback.modular.attunement.HeatKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.ImpulseKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.MarkKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.PiezoKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.QuellKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.RingKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.WardKinds;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.combat.BladeCharge;
import io.github.soundgoodizerfan.feedback.modular.combat.Hammer;
import io.github.soundgoodizerfan.feedback.modular.combat.RangedDispatch;
import io.github.soundgoodizerfan.feedback.modular.combat.ShieldHeat;
import io.github.soundgoodizerfan.feedback.modular.item.ArmourSplit;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCurio;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.potion.HeatWard;
import io.github.soundgoodizerfan.feedback.potion.ImbueEvents;
import io.github.soundgoodizerfan.feedback.potion.Stoneskin;
import io.github.soundgoodizerfan.feedback.potion.WardEvents;
import io.github.soundgoodizerfan.feedback.process.BuffEvents;
import io.github.soundgoodizerfan.feedback.suit.SuitModules;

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
 * The phases, in order: {@link Phase#AVOID} (the blow is cancelled: roll, slide, bind, staff guard, parry, catch, charm), {@link Phase#REDIRECT} (the blow is moved or
 * absorbed: shields, braces, the parry's answer), {@link Phase#BLOW} (the attacker's flats, then the attacker's multipliers and armour-through, then the defender's side),
 * {@link Phase#AFTER} (jewel states) and {@link Phase#LAST} (what must see the final amount). The non-combat contributors (modular traits, attunements,
 * perks, potions, suit modules, buffs, the creeper carrier) are in the same lists after the combat ones, in the phase of the priority they had; {@code ArmourCurve}
 * stays its own subscriber on the armour reduction.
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

    private static final List<Consumer<LivingIncomingDamageEvent>> AVOID = List.of(Rolling::onIncoming, Sliding::onIncoming, Bind::onIncoming, StaffGuard::onIncoming, Toro::onIncoming, Parrying::onIncoming,
            Catching::onIncoming, HeatSink::onIncoming,
            JewelCharms::onHurt);
    private static final List<Consumer<LivingIncomingDamageEvent>> REDIRECT = List.of(StepIn::onIncoming, HumanShield::onIncoming, Brace::onBraced, MarkAndFire::onDamage,
            Unmoved::onIncoming, Parrying::onAnswer);
    /**
     * The blow, in three groups whose order is the rule (multipliers commute, flats and the armour-through ones do not): first what the attacker
     * adds to the blow as flat damage (fist, charge, weapon attunements and perks, weapon and bow traits), as vanilla adds Sharpness before the
     * critical multiplier; then the attacker's multipliers (where the strike landed, speed, openings, stance, riposte, the stab; the skills' and modifiers' shares are added up by {@link #add} into one) and the
     * armour-through ones, which recompute the whole blow against armour; then everything on the defender's side (states, wards, cuts, soaks),
     * so a defender's cut scales the whole blow that arrives. Within a group order does not change the figure.
     */
    private static final List<Consumer<LivingIncomingDamageEvent>> BLOW = List.of(
            // the attacker's flats
            FistStances::onIncoming,
            ChargeKinds::onHit,
            MaterialPerks::onHurt,
            ModularTraits::onHurt,
            RangedDispatch::onArrowHit,
            ImbueEvents::onStrike,
            // the attacker's multipliers, then armour-through
            Strike::onIncoming, Weakness::onDamage, Planted::onBlow,
            Parrying::onRiposte,
            io.github.soundgoodizerfan.feedback.combat.skill.Modifiers::onBlow,
            DamageResolver::onBonuses, // after everything that calls add
            BladeCharge.Events::onStab,
            BuffEvents::onDamage,
            Hammer::onIncoming,
            // the defender's side
            PickOnMe::onIncoming, Tethers::onIncomingDamage, WitherCore::onDamage, GritTeeth::onIncoming, ScarTissue::onIncoming,
            CreeperEvents::onCarrierHurt,
            BlendKinds::onRub,
            ConductKinds::onDamage,
            EdgeKinds::onDeflect,
            EdgeKinds::onCatch,
            ElementWard::onIncoming,
            HeatKinds::onFire,
            ImpulseKinds::onKickHit,
            ImpulseKinds::onReflect,
            ImpulseKinds::onDrawIn,
            ImpulseKinds::onDamp,
            MarkKinds::onMarked,
            PiezoKinds::onWornHit,
            QuellKinds::onDamage,
            RingKinds::onHurt,
            WardKinds::onGive,
            WardKinds::onIncoming,
            MaterialPerks::onWornHit,
            ShieldHeat::onFire,
            ArmourSplit::onPierce,
            HeatWard::onDamage,
            Stoneskin::onDamage,
            WardEvents::onDamage,
            SuitModules::onIncoming);
    private static final List<Consumer<LivingIncomingDamageEvent>> AFTER = List.of(JewelStates::onIncoming,
            ModularCurio::onHurt,
            ModularTraits::onWornHurt);
    private static final List<Consumer<LivingIncomingDamageEvent>> LAST = List.of(ModularCurio::onSoaked);

    private DamageResolver() {
    }

    /**
     * Whether the blow being resolved is a gun's bullet (or a pulse's hit): a contributor that means only melee, or only a thrown or cast thing, asks this and
     * nowhere else, so the one switch into the weapon code sits here.
     */
    public static boolean bullet() {
        return io.github.soundgoodizerfan.feedback.weapon.GunShots.inBullet();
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

    /** The shares the attacker's skills and modifiers have added to the blow resolving now. */
    private static float bonus;

    /**
     * A skill or modifier makes the blow {@code share} harder (0.5: half again). Gains from different skills add up instead of multiplying each other;
     * a loss (a negative share) cuts the blow at once, so a trade's price is always felt whole.
     */
    public static void add(LivingIncomingDamageEvent event, float share) {
        if (share < 0f)
            event.setAmount(event.getAmount() * (1f + share));
        else
            bonus += share;
    }

    private static void onBonuses(LivingIncomingDamageEvent event) {
        if (bonus > 0f)
            event.setAmount(event.getAmount() * (1f + bonus));
        Weakness.settle(bonus);
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void blow(LivingIncomingDamageEvent event) {
        float outer = bonus; // a contributor may itself hurt something
        bonus = 0f;
        try {
            run(BLOW, event);
        } finally {
            bonus = outer;
        }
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

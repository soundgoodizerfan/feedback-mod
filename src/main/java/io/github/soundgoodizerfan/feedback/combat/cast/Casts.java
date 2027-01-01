// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.entity.ai.attributes.Attributes;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunBludgeon;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Modifier;
import io.github.soundgoodizerfan.feedback.combat.skill.Modifiers;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.Style.Rearm;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.weapon.CoinShot;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Cast techniques: the moves a fighter slots to a cast key and pops on purpose (the skill kit's set pieces, as
 * against the stem payoffs that ride an action already happening). A cast needs the unlock, a rearmed technique
 * and its stamina, and each one reads a figure the world already carries: the gun's cycle and heat, the body's mass
 * and fall, the weapon's damage, a held item's temperature. The cast's {@code rearm} is the node's, so a clock can be
 * time, a landed blow, a stagger or a parry.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Casts {

    /** A cast: its unlock id, stamina cost, display order, the act (true if it happened), and its hold, if it is held. */
    public record Cast(String id, float cost, boolean rearms, Predicate<ServerPlayer> act, Hold hold) {
        Cast(String id, float cost, boolean rearms, Predicate<ServerPlayer> act) {
            this(id, cost, rearms, act, null);
        }

        Cast(String id, float cost, Predicate<ServerPlayer> act) {
            this(id, cost, true, act, null);
        }

        Cast(String id, float cost, Predicate<ServerPlayer> act, Hold hold) {
            this(id, cost, true, act, hold);
        }
    }

    /**
     * A held cast: once the act has started it, each tick {@code tick} runs (false once the cast has ended itself) and
     * {@code drain} stamina is spent; letting go of the key, or an empty bar, calls {@code letGo}.
     */
    public record Hold(float drain, Predicate<ServerPlayer> tick, java.util.function.Consumer<ServerPlayer> letGo) {
    }

    /** A hold under way: the slot whose key is down, and its cast. */
    private record Holding(int slot, Cast cast) {
    }

    private static final java.util.Map<UUID, Holding> HOLDING = new java.util.HashMap<>();

    /** A Wind-up charge under way: the slot whose key is down, its cast and the tick it began. */
    private record Winding(int slot, Cast cast, long since) {
    }

    private static final java.util.Map<UUID, Winding> WINDING = new java.util.HashMap<>();

    /** The act running now (server thread only): whose it is, the cast, its strength, whether every body it hurts is staggered, and the share Banked adds. Delayed beats carry it ({@link #later}). */
    private record Act(UUID who, String id, float power, boolean stagger, float bank, boolean doubled) {
    }

    private static Act ACT;

    /** Casts whose own code already plays the feel of their impact. */
    private static final java.util.Set<String> OWN_FEEL = java.util.Set.of("kick", "grab", "throw");
    /** STAND-IN: how hard a cast that staggers without hurting feels, from 0 to 1. */
    private static final float STAGGER_FEEL = 0.4f;
    /** The last impact felt: whose, when and how hard, so a cast that lands on many bodies at once is felt once, as its hardest. */
    private static UUID feltWho;
    private static long feltAt;
    private static float feltK;

    /** {@code p}'s running cast landed on {@code t}, {@code k} hard (0 to 1): the caster feels it, those near hear it. */
    private static void impact(ServerPlayer p, LivingEntity t, float k) {
        if (!acting(p) || t == p || OWN_FEEL.contains(ACT.id()))
            return;
        long now = p.level().getGameTime();
        if (p.getUUID().equals(feltWho) && now == feltAt && k <= feltK)
            return;
        feltWho = p.getUUID();
        feltAt = now;
        feltK = k;
        FeelTuning.cast(k).fire(p, t.getBoundingBox().getCenter());
    }

    /** The cast on {@code slot} did not happen: the caster's own client clicks and flashes it. */
    private static void deny(ServerPlayer p, int slot, boolean tired) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new CastPayloads.Denied(slot, tired));
    }

    /** The one strength scalar of {@code p}'s cast (1 outside one): every modifier that changes how hard a cast hits multiplies it. */
    public static float power(net.minecraft.world.entity.player.Player p) {
        Act a = ACT;
        return a != null && a.who().equals(p.getUUID()) ? a.power() : 1f;
    }

    /** {@code ticks} by {@link #power}: how long the effect of a cast that deals no blow lasts. */
    static int span(ServerPlayer p, int ticks) {
        return Math.round(ticks * power(p));
    }

    /** The share Banked adds to the blows of {@code p}'s running cast (0 outside one). */
    public static float bank(net.minecraft.world.entity.player.Player p) {
        return acting(p) ? ACT.bank() : 0f;
    }

    /** Whether {@code p}'s running cast is the second try of {@link DoubleDown}. */
    static boolean doubled(ServerPlayer p) {
        return acting(p) && ACT.doubled();
    }

    /** Whether a cast of {@code p} is running (its act or one of its delayed beats): a blow now is a cast's. */
    public static boolean acting(net.minecraft.world.entity.player.Player p) {
        Act a = ACT;
        return a != null && a.who().equals(p.getUUID());
    }

    private record Later(ServerPlayer who, long at, Runnable run) {
    }

    private static final List<Later> LATER = new ArrayList<>();

    /** The wait code (see {@link Rearms#wait}) for a skill that needs a trait the held weapon lacks. */
    public static final int WRONG_GEAR = 4;

    private static final List<Cast> OWN = List.of(
            new Cast("kick", 10, false, Casts::kick),
            new Cast("field_dressing", 0, FieldDressing::act, FieldDressing.HOLD),
            new Cast("staff_guard", 5, false, StaffGuard::act, StaffGuard.HOLD),
            new Cast("grab", 0, false, Casts::grab),
            new Cast("reel_in", 20, ReelIn::act),
            new Cast("cauterize", 15, Cauterize::act),
            new Cast("exhaust_seal", 15, ExhaustSeal::act),
            new Cast("on_your_feet", RallyTuning.FEET_COST, OnYourFeet::act),
            new Cast("share_dose", 10, ShareDose::act),
            new Cast("step_in", 20, StepIn::act),
            new Cast("rescue_line", 20, ReelIn::rescue),
            new Cast("fastball", 25, Fastball::act),
            new Cast("shield_wall", 25, ShieldWall::act),
            new Cast("unmoved", 30, Unmoved::act),
            new Cast("barge", 25, Barge::act),
            new Cast("afterburner", 25, Afterburner::act, Afterburner.HOLD),
            new Cast("hook", 20, Hook::act),
            new Cast("shake_it_off", DefenceTuning.SHAKE_COST, ShakeItOff::act),
            new Cast("shadow_step", 25, ShadowStep::act),
            new Cast("air_step", 20, false, AirStep::act),
            new Cast("shield_surf", 0, false, ShieldSurf::act, ShieldSurf.HOLD),
            new Cast("vault", 20, Vault::act),
            new Cast("slingshot", 20, Slingshot::act),
            new Cast("hamstring", 20, Hamstring::act),
            new Cast("pocket_sand", 15, PocketSand::act),
            new Cast("vanish", 5, false, Vanish::act, Vanish.HOLD),
            new Cast("challenge", 15, Challenge::act),
            new Cast("disarm", 20, Disarm::act),
            new Cast("bind", 20, Bind::act),
            new Cast("sunder", 25, Sunder::act),
            new Cast("discharge", 25, Reckoning::discharge),
            new Cast("reckoning", 30, Reckoning::act),
            new Cast("uppercut", 25, Uppercut::act),
            new Cast("rocket_uppercut", 25, RocketUppercut::act, RocketUppercut.HOLD),
            new Cast("slam", 30, Slam::act),
            new Cast("leave_it_in", 25, LeaveItIn::act),
            new Cast("home_run", 25, HomeRun::act),
            new Cast("pile_driver", 35, Dive::pile),
            new Cast("throw", 20, io.github.soundgoodizerfan.feedback.combat.grab.Throwing::act),
            new Cast("wrecking_ball", 25, WreckingBall::act, WreckingBall.HOLD),
            new Cast("scorch", 15, Scorch::act, Scorch.HOLD),
            new Cast("whirl", 30, Whirl::act),
            new Cast("uproot", 25, Uproot::act),
            new Cast("drag_in", 20, DragIn::act),
            new Cast("chain_gang", 25, ChainGang::act),
            new Cast("undermine", 25, Undermine::act),
            new Cast("panic", 25, Affliction::panic),
            new Cast("walk_away", 30, Affliction::walkAway),
            new Cast("quake_leap", 25, QuakeLeap::act),
            new Cast("flurry", 30, Flurry::act),
            new Cast("passing_cut", 25, PassingCut::act),
            new Cast("chase", 15, Chase::act),
            new Cast("medley", 30, Medley::act),
            new Cast("frenzy", 30, Frenzy::act),
            new Cast("mark_and_fire", 10, MarkAndFire::act, MarkAndFire.HOLD),
            new Cast("size_up", 15, io.github.soundgoodizerfan.feedback.combat.skill.Weakness::sizeUp),
            new Cast("string_up", 25, StringUp::act),
            new Cast("toro", 15, Toro::act, Toro.HOLD),
            new Cast("sun_flash", 20, SunFlash::act),
            new Cast("empty_coat", 20, EmptyCoat::act),
            new Cast("discus", 25, Discus::act),
            new Cast("snowplow", 20, Snowplow::act),
            new Cast("coin_flip", 15, CoinShot::flip),
            new Cast("railcoin", 20, Railcoin::act),
            new Cast("catch_field", 15, CatchField::act, CatchField.HOLD),
            new Cast("lodestone", 25, Lodestone::act),
            new Cast("slow_cooker", 15, SlowCooker::act, SlowCooker.HOLD),
            new Cast("rail_run", 15, false, RailRun::act),
            new Cast("jolt", 15, Jolt::act),
            new Cast("cold_snap", 20, ColdSnap::act),
            new Cast("heat_sink", 20, HeatSink::act),
            new Cast("cold_barrel", 15, ColdBarrel::act),
            new Cast("mist", 20, Mist::act),
            new Cast("slick", 15, Slick::act),
            new Cast("needle", 20, Needle::act),
            new Cast("cloud", 20, VaporCloud::act),
            new Cast("drip", 15, Drip::act),
            new Cast("exploit", 30, io.github.soundgoodizerfan.feedback.combat.skill.Weakness::exploit),
            new Cast("called_out", 30, CalledOut::act),
            new Cast("quiet_kill", 25, Finishers::quietKill),
            new Cast("flashpoint", 25, Flashpoint::act),
            new Cast("execute", 30, Finishers::execute));

    public static final List<Cast> ALL = java.util.stream.Stream.of(OWN, MoveCasts.ALL, FightCasts.ALL, ShowCasts.ALL, TeamCasts.ALL).flatMap(List::stream).toList();

    /** The casts a second press finishes, which is free and takes no rearm: a weapon left in a body, the heat in a Heat Sink. */
    private static final java.util.Map<String, Predicate<ServerPlayer>> FINISH = new java.util.HashMap<>();

    static {
        FINISH.put("leave_it_in", LeaveItIn::waiting);
        FINISH.put("heat_sink", HeatSink::on);
        FINISH.putAll(MoveCasts.FINISH);
        FINISH.putAll(FightCasts.FINISH);
        FINISH.putAll(ShowCasts.FINISH);
        FINISH.putAll(TeamCasts.FINISH);
    }

    /** Whether a press of {@code c} now would finish what an earlier one began. */
    private static boolean finishes(ServerPlayer p, Cast c) {
        Predicate<ServerPlayer> begun = FINISH.get(c.id());
        return begun != null && begun.test(p);
    }

    private Casts() {
    }

    public static Cast find(String id) {
        // a ring's or bangle's cast is built from the attunement table, not listed
        if (JewelCasts.is(id))
            return JewelCasts.cast(id);
        // a worn suit's casts are built from the modules it carries, not listed
        if (io.github.soundgoodizerfan.feedback.suit.SuitCasts.is(id))
            return io.github.soundgoodizerfan.feedback.suit.SuitCasts.cast(id);
        for (Cast c : ALL)
            if (c.id().equals(id))
                return c;
        return null;
    }

    /** Slots {@code tech} (or clears the slot, for ""): only a technique the player has and that is castable. */
    public static void slot(ServerPlayer p, int slot, String tech) {
        if (slot < 0 || slot >= CastState.SLOTS || !tech.isEmpty() && (find(tech) == null || !Skills.owned(p, tech) || Modifiers.refuses(p, tech)))
            return;
        CastState.set(p, CastState.of(p).slotted(slot, tech));
    }

    /** A cast key press: the slotted technique fires if it is owned, rearmed and paid for (with Wind-up on, it starts a charge instead). */
    public static void fire(ServerPlayer p, int slot) {
        if (slot < 0 || slot >= CastState.SLOTS || p.isSpectator() || p.isPassenger() || Burrow.under(p))
            return;
        Winding w = WINDING.get(p.getUUID());
        if (w != null) {
            if (w.slot() == slot)
                release(p, slot); // a press while it is still charging means its release was lost: this press lets go instead
            return;
        }
        Cast c = find(CastState.of(p).slots().get(slot));
        if (c == null)
            return;
        boolean finishing = finishes(p, c); // the gear it asks for may be what the first press put out of the hand
        if (!finishing && Skills.owned(p, c.id()) && !Skills.gearAllows(p, c.id()))
            p.displayClientMessage(Component.translatable("message.feedback.cast_refused.needs", Component.translatable("skill.feedback.move." + c.id()),
                    Component.translatable("feature.feedback." + Skills.needsFeature(c.id()).orElseThrow())), true);
        if (!finishing && !Skills.unlocked(p, c.id()) || Modifiers.refuses(p, c.id())) {
            deny(p, slot, false);
            return;
        }
        Holding h = HOLDING.get(p.getUUID());
        if (h != null && h.cast() == c) {
            letGo(p); // a press while it is still held means its release was lost: this press lets go instead
            return;
        }
        if (!canFire(p, c)) {
            deny(p, slot, Stamina.get(p) < cost(p, c));
            return;
        }
        if (plain(c) && Modifiers.equipped(p, Modifier.WIND_UP)) {
            WINDING.put(p.getUUID(), new Winding(slot, c, p.level().getGameTime()));
            return;
        }
        if (!complete(p, c, 1f, false)) {
            deny(p, slot, false);
            return;
        }
        if (c.hold() != null) {
            if (h != null)
                letGo(p); // one hold at a time
            HOLDING.put(p.getUUID(), new Holding(slot, c));
        }
    }

    /**
     * Starts the held cast {@code id} for something other than its key (a wearer's program), with every check and price a press has.
     * A key press with it slotted lets it go. @return whether it is held now
     */
    static boolean begin(ServerPlayer p, String id) {
        Cast c = find(id);
        if (c == null || c.hold() == null || p.isSpectator() || p.isPassenger() || !Skills.unlocked(p, id) || Modifiers.refuses(p, id))
            return false;
        Holding h = HOLDING.get(p.getUUID());
        if (h != null && h.cast() == c)
            return true;
        if (!canFire(p, c) || !complete(p, c, 1f, false))
            return false;
        if (h != null)
            letGo(p);
        HOLDING.put(p.getUUID(), new Holding(-1, c));
        return true;
    }

    /** A skill's own cast that is pressed and spent: what the Form modifiers change, and not a held one, a free one, a jewel's or a suit's. */
    private static boolean plain(Cast c) {
        return c.hold() == null && c.rearms() && !JewelCasts.is(c.id()) && !io.github.soundgoodizerfan.feedback.suit.SuitCasts.is(c.id());
    }

    /** Whether {@code c} is an answer for {@code p}: free and ready at any time, but only just after a blow or a parry. */
    private static boolean reflex(ServerPlayer p, Cast c) {
        return plain(c) && Modifiers.equipped(p, Modifier.REFLEX);
    }

    /** What {@code c} costs {@code p} now. */
    private static float cost(ServerPlayer p, Cast c) {
        if (finishes(p, c) || reflex(p, c) || c.hold() == null && Evade.free(p))
            return 0f;
        return Combo.count(p) > 0 ? c.cost() * (1f - Stats.of(p, Stat.COMBO_COST)) : c.cost();
    }

    /** Blood Price: the health that stands in for the stamina {@code p} lacks to pay {@code cost}. */
    private static float blood(ServerPlayer p, float cost) {
        return Math.max(0f, cost - Stamina.get(p)) * RallyTuning.BLOOD_PER_STAMINA;
    }

    /** Whether {@code p} may pay {@code cost} in health. */
    private static boolean bleeds(ServerPlayer p, float cost) {
        return Modifiers.equipped(p, Modifier.BLOOD_PRICE) && p.getHealth() - blood(p, cost) >= RallyTuning.BLOOD_LEAST;
    }

    /** Takes {@code cost} from the bar, and with Blood Price what the bar lacks from the body. */
    private static void pay(ServerPlayer p, float cost) {
        if (Stamina.spend(p, cost))
            return;
        if (!bleeds(p, cost)) { // the act itself used up what would have paid
            Stamina.spend(p, Stamina.get(p));
            return;
        }
        float blood = blood(p, cost);
        Stamina.spend(p, Stamina.get(p));
        p.setHealth(p.getHealth() - blood);
        CastFx.shards(p.serverLevel(), p.position().add(0, 1, 0), CastFx.CRIMSON, 0.7f, 5);
        CastFx.heartbeat(p, 1.2f);
    }

    /** {@code p}'s running cast costs {@code more} than its price: takes it now if both can be paid. @return whether it did. */
    static boolean surcharge(ServerPlayer p, float more) {
        float all = more + (acting(p) ? cost(p, find(ACT.id())) : 0f);
        if (Stamina.get(p) < all && !bleeds(p, all))
            return false;
        pay(p, more);
        return true;
    }

    /** Tells {@code p} why a cast did nothing. @return false, for the act to return. */
    static boolean refuse(ServerPlayer p, String why) {
        p.displayClientMessage(Component.translatable("message.feedback.cast_refused." + why), true);
        return false;
    }

    /** Casts whose wait starts when their effect ends, and the ticks it lasts: they can never be up all the time. */
    private static final java.util.Map<String, Integer> LASTS = java.util.Map.of("unmoved", Unmoved.TICKS, "hamstring", Hamstring.TICKS);

    private static boolean refunded;

    /** The act running now costs no stamina after all (Execute's kill). */
    static void refund() {
        refunded = true;
    }

    private static boolean armed;

    /** The act running now has only made ready for something else to set off: it is held, and nothing is spent or ended by it. */
    static void armed() {
        armed = true;
    }

    /** Whether {@code c} is only being finished, which takes no rearm: Second coin's other coin, or one of {@link #FINISH}. */
    private static boolean followUp(ServerPlayer p, Cast c) {
        return c.id().equals("coin_flip") && CoinShot.followUp(p) || finishes(p, c);
    }

    /** One committed blow of a big cast on {@code t}. @return whether it landed: a guard or a miss is what {@link DoubleDown} is for */
    static boolean commit(ServerPlayer p, LivingEntity t, float damage) {
        t.invulnerableTime = 0;
        boolean hit = t.hurt(p.damageSources().playerAttack(p), damage);
        if (!hit)
            DoubleDown.missed(p);
        return hit;
    }

    /** {@code t} is driven into the ground by {@code p}: {@code damage} of its own weight, which its armour adds to and does not stop. */
    static void ownWeight(ServerPlayer p, LivingEntity t, float damage) {
        if (damage < 0.5f || !t.isAlive())
            return;
        t.setLastHurtByPlayer(p);
        t.setLastHurtByMob(p);
        t.invulnerableTime = 0;
        t.hurt(t.damageSources().flyIntoWall(), damage * power(p));
    }

    /** Whether {@code c} may start now: stamina, and a rearmed technique (a suit cast waits on its own clock). */
    private static boolean canFire(ServerPlayer p, Cast c) {
        if (finishes(p, c))
            return true;
        if (reflex(p, c)) {
            if (!Modifiers.answering(p))
                p.displayClientMessage(Component.translatable("message.feedback.reflex_waits"), true);
            return Modifiers.answering(p);
        }
        if (Stamina.get(p) < cost(p, c) && !bleeds(p, cost(p, c)))
            return false;
        // Second coin's other coin costs stamina but no rearm.
        boolean followUp = followUp(p, c);
        boolean jewel = JewelCasts.is(c.id());
        if (io.github.soundgoodizerfan.feedback.suit.SuitCasts.is(c.id()) && io.github.soundgoodizerfan.feedback.suit.SuitCasts.wait(p, c.id()) > 0)
            return false;
        return !c.rearms() || followUp || (jewel ? JewelCasts.ready(p, c.id()) : Rearms.ready(p, c.id()));
    }

    /** Runs the act at {@code power} (staggering every body it hurts if {@code stagger}) and, if it happened, pays: stamina, rearm, the bank. */
    private static boolean complete(ServerPlayer p, Cast c, float power, boolean stagger) {
        boolean followUp = followUp(p, c);
        boolean jewel = JewelCasts.is(c.id());
        Long owed = followUp ? null : DoubleDown.take(p, c.id()); // Double Down: this cast is the second try
        float cost = cost(p, c); // before the act, which may spend the combo that makes it cheaper
        boolean reflex = reflex(p, c);
        refunded = armed = false;
        Act before = ACT;
        ACT = new Act(p.getUUID(), c.id(), owed == null ? power : power * HeavyTuning.DOUBLE_POWER, stagger, Modifiers.bankShare(p), owed != null);
        boolean did;
        float owedBefore = Disorder.open(), back = 0f;
        try {
            pressing = true;
            catches = false;
            did = c.act().test(p);
            if (did && catches)
                catchSelf(p);
        } finally {
            pressing = false;
            ACT = before;
            back = Disorder.settle(owedBefore);
        }
        if (!did) {
            DoubleDown.giveBack(p, owed);
            List<FightState> needs = StateMoves.needs(p, c.id());
            if (!needs.isEmpty()) // the usual miss: say what it was looking for
                p.displayClientMessage(Component.translatable("message.feedback.cast_needs", Component.translatable("skill.feedback.move." + c.id()),
                        ComponentUtils.formatList(needs, Component.translatable("screen.feedback.skills.combo.or"),
                                s -> Component.translatable("fight_state.feedback." + s.getSerializedName()))), true);
            return false;
        }
        if (armed)
            return true;
        if (owed != null)
            CastFx.pulse(p.serverLevel(), p.position().add(0, 1, 0), Vec3.ZERO, CastFx.GOLD, 1.2f, 6);
        io.github.soundgoodizerfan.feedback.core.EventTrigger.fire(p, "progress/combat/first_cast");
        String style = io.github.soundgoodizerfan.feedback.combat.skill.StyleHue.styleOfTechnique(c.id());
        if (style != null)
            io.github.soundgoodizerfan.feedback.core.EventTrigger.fire(p, "progress/combat/cast_" + style);
        if (cost > 0f && !refunded)
            pay(p, cost);
        if (back > 0f)
            Stamina.gain(p, back);
        if (c.hold() == null && c.cost() > 0f && !reflex && !followUp)
            Evade.spendFree(p);
        if (reflex && !followUp)
            Modifiers.answered(p);
        // a jewel cast pays, wears and starts its own cooldown inside its act (JewelCasts), a charge at a time
        if (c.rearms() && !followUp && !jewel && !reflex) {
            Rearms.spend(p, c.id()); // after the act, so a stagger it dealt does not rearm it at once
            Rearms.sooner(p, c.id(), -Math.round(LASTS.getOrDefault(c.id(), 0) * power));
            Modifiers.readyNext(p, c.id());
        }
        if (!followUp && !jewel)
            io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.wearLender(p, c.id());
        Modifiers.emptyBank(p);
        if (!c.id().equals("bind"))
            Bind.end(p);
        if (!c.id().equals("rocket_uppercut"))
            RocketUppercut.giveWay(p, c.id());
        return true;
    }

    /** A cast key let go: a Wind-up charge fires, or a hold on that slot ends. */
    public static void release(ServerPlayer p, int slot) {
        Winding w = WINDING.get(p.getUUID());
        if (w != null && w.slot() == slot) {
            WINDING.remove(p.getUUID());
            strike(p, w);
            return;
        }
        Holding h = HOLDING.get(p.getUUID());
        if (h != null && h.slot() == slot)
            letGo(p);
    }

    /** The charge is let go: a tap is quick and weak, a full hold hits half again and staggers what it hits. */
    private static void strike(ServerPlayer p, Winding w) {
        Cast c = w.cast();
        if (!p.isAlive() || p.isSpectator() || p.isPassenger())
            return;
        boolean full = p.level().getGameTime() - w.since() >= CastTuning.WIND_FULL_TICKS;
        if (!Skills.unlocked(p, c.id()) || Modifiers.refuses(p, c.id()) || !canFire(p, c)
                || !complete(p, c, full ? CastTuning.WIND_FULL_POWER : CastTuning.WIND_TAP_POWER, full))
            deny(p, w.slot(), Stamina.get(p) < cost(p, c));
    }

    private static void letGo(ServerPlayer p) {
        Holding h = HOLDING.remove(p.getUUID());
        if (h != null)
            h.cast().hold().letGo().accept(p);
    }

    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            interrupt(p);
    }

    @SubscribeEvent
    public static void onDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            interrupt(p);
    }

    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        LATER.clear();
    }

    /** A real blow taken while charging spoils the cast (nothing paid); a blow dealt inside a full Wind-up's act staggers its body. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0f)
            return;
        if (event.getEntity() instanceof ServerPlayer victim && !WINDING.isEmpty())
            WINDING.remove(victim.getUUID());
        Act a = ACT;
        if (a != null && event.getSource().getEntity() instanceof ServerPlayer p && p.getUUID().equals(a.who()))
            impact(p, event.getEntity(), Math.min(1f, event.getNewDamage() / (2f * blow(p)))); // twice a full blow is as hard as it feels
        if (a != null && a.stagger() && event.getSource().getEntity() instanceof ServerPlayer p && p.getUUID().equals(a.who()) && event.getEntity() != p)
            stagger(p, event.getEntity(), new Work(event.getNewDamage() * ParryTuning.WORK_PER_DAMAGE));
    }

    static void later(ServerPlayer p, int ticks, Runnable run) {
        Act a = ACT; // a delayed beat keeps the power of the cast that made it
        Runnable beat = a == null ? run : () -> {
            Act before = ACT;
            ACT = a;
            try {
                run.run();
            } finally {
                ACT = before;
            }
        };
        LATER.add(new Later(p, p.level().getGameTime() + ticks, beat));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (LATER.isEmpty())
            return;
        long now = event.getServer().overworld().getGameTime();
        // Collect first: a beat may schedule more beats (a shockwave does), which must not touch the list mid-loop.
        List<Later> due = new ArrayList<>();
        for (Iterator<Later> it = LATER.iterator(); it.hasNext(); ) {
            Later l = it.next();
            if (now >= l.at()) {
                it.remove();
                due.add(l);
            }
        }
        due.forEach(l -> {
            if (l.who().isAlive()) // died or left: the rest of the cast goes with them
                l.run().run();
        });
    }

    /** Every body near {@code at} that {@code p} may act against: no ally, and another player only where player fighting is on. */
    static List<LivingEntity> near(ServerPlayer p, Vec3 at, double radius) {
        List<LivingEntity> all = around(p, at, radius);
        all.removeIf(e -> e instanceof net.minecraft.world.entity.player.Player other && !p.canHarmPlayer(other));
        return all;
    }

    /** The body under {@code p}'s crosshair within {@code reach} and in sight that {@code wanted} takes, or null: whom a cast that helps is for. */
    static LivingEntity friend(ServerPlayer p, double reach, Predicate<LivingEntity> wanted) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(reach));
        var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(p.level(), p, eye, end, new net.minecraft.world.phys.AABB(eye, end).inflate(1),
                e -> e instanceof LivingEntity l && l != p && l.isAlive() && !l.isSpectator() && wanted.test(l));
        return hit != null && p.hasLineOfSight(hit.getEntity()) ? (LivingEntity) hit.getEntity() : null;
    }

    /** The tick each Epicentre fighter was last caught by their own cast. */
    private static final io.github.soundgoodizerfan.feedback.core.Transient<Long> CAUGHT = io.github.soundgoodizerfan.feedback.core.Transient.create(20);

    /** How far a cast of {@code p}'s that goes off somewhere else reaches, for one of {@code radius}. */
    static double reach(ServerPlayer p, double radius) {
        return radius * (1 + Stats.of(p, Stat.CAST_REACH));
    }

    /** An act is running and has not said yet whether it happened, and whether Epicentre catches its fighter if it did. */
    private static boolean pressing, catches;

    private static void catchSelf(ServerPlayer p) {
        later(p, 1, () -> CombatTicker.hold(p, AfflictTuning.EPICENTRE_TICKS, ParryTuning.STAGGER_SLOW));
    }

    /** A cast goes off round {@code p}: how far it reaches, for one of {@code radius}. With Epicentre that is further, and it catches {@code p} too, a tick later. */
    static double burst(ServerPlayer p, double radius) {
        double reach = reach(p, radius);
        if (!Modifiers.equipped(p, Modifier.EPICENTRE))
            return reach;
        long now = p.level().getGameTime();
        if (!Long.valueOf(now).equals(CAUGHT.get(p.getUUID()))) {
            CAUGHT.put(p.getUUID(), now);
            if (pressing)
                catches = true; // a cast that finds nobody catches nobody: complete() knows whether it happened
            else
                catchSelf(p);
        }
        return reach * AfflictTuning.EPICENTRE_REACH;
    }

    /** {@link #near} with the players {@code p} may not harm: for a cast that helps. */
    static List<LivingEntity> around(ServerPlayer p, Vec3 at, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius),
                e -> e != p && e.isAlive() && !e.isSpectator() && !Allies.of(p, e) && !EmptyCoat.of(p, e));
    }

    /** Sends {@code e} off at {@code v} blocks a tick, unless it is {@link Unmoved}. */
    public static void fling(LivingEntity e, double x, double y, double z) {
        if (Unmoved.on(e))
            return;
        io.github.soundgoodizerfan.feedback.combat.kick.WallPins.free(e);
        e.setDeltaMovement(x, y, z);
        e.hurtMarked = true;
    }

    /** Adds a push to {@code e}'s own movement, unless it is {@link Unmoved}. */
    static void push(LivingEntity e, double x, double y, double z) {
        if (Unmoved.on(e))
            return;
        io.github.soundgoodizerfan.feedback.combat.kick.WallPins.free(e);
        e.push(x, y, z);
        e.hurtMarked = true;
    }

    /** A stagger from {@code work} of impact on {@code target}, by the same ratio a kick uses; true if it landed. */
    static boolean stagger(ServerPlayer p, LivingEntity target, Work work) {
        int ticks = ParryTuning.staggerTicks(new Work(work.value() * power(p) * (1f + Stats.of(p, Stat.STAGGER))), BodyMass.of(target) + BodyMass.worn(target));
        if (ticks <= 0)
            return false;
        if (CombatTicker.stagger(target, Disorder.lasts(p, ticks), ParryTuning.STAGGER_SLOW))
            Disorder.afflicted(p, target);
        impact(p, target, STAGGER_FEEL);
        Rearms.on(p, Rearm.STAGGER);
        return true;
    }

    /** The kick, as a cast: its own cooldown and swing are Kicking's, so it has no rearm and a small stamina cost. */
    private static boolean kick(ServerPlayer p) {
        if (!io.github.soundgoodizerfan.feedback.combat.kick.Kicking.canKick(p))
            return false;
        io.github.soundgoodizerfan.feedback.combat.kick.Kicking.kick(p);
        p.swing(InteractionHand.MAIN_HAND, true);
        return true;
    }

    /** The grab, as a cast: a press takes hold, or lets go. Free, so a hold can always be released. */
    private static boolean grab(ServerPlayer p) {
        io.github.soundgoodizerfan.feedback.combat.grab.Grabbing.press(p);
        return true;
    }

    /** Whether {@code p} holds a melee weapon in the main hand: something that strikes harder than a fist and is not a gun or a bow. */
    static boolean melee(ServerPlayer p) {
        var held = Stances.mainHand(p).getItem();
        return !(held instanceof GunItem) && !(held instanceof ProjectileWeaponItem) && !Stances.mainHand(p).isEmpty()
                && p.getAttributeValue(Attributes.ATTACK_DAMAGE) >= 2;
    }

    /** STAND-IN: a bare fist's full cast blow. */
    private static final float FIST = 7f;

    /** One full blow with whatever {@code p} holds: a fist and its plate, a gun swung as a club, a weapon its own damage. */
    static float blow(ServerPlayer p) {
        var held = Stances.mainHand(p);
        if (held.isEmpty())
            return FIST + CombatGear.of(p).fist();
        var gun = held.getItem() instanceof GunItem ? GunItem.figures(held) : null;
        return gun != null ? GunBludgeon.damage(gun) : (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** Spoils whatever {@code p} is charging or holding (No breathing room); nothing is paid back. */
    static void interrupt(ServerPlayer p) {
        WINDING.remove(p.getUUID());
        letGo(p);
        Shove.drop(p);
    }

    /** The nearest living thing in front within {@code range}, in a cone, or null. */
    static LivingEntity ahead(ServerPlayer p, double range, double minDot) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double bestD = range * range;
        for (LivingEntity e : near(p, eye.add(look.scale(range / 2)), range / 2 + 1)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.lengthSqr();
            if (d < bestD && to.normalize().dot(look) > minDot) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        if (p.onGround())
            RailRun.landed(p);
        Winding w = WINDING.get(p.getUUID());
        if (w != null)
            wind(p, w);
        Holding h = HOLDING.get(p.getUUID());
        if (h != null) {
            if (!h.cast().hold().tick().test(p))
                HOLDING.remove(p.getUUID());
            else if (h.cast().hold().drain() > 0 && !Stamina.spend(p, h.cast().hold().drain()))
                letGo(p);
        }
        CastState st = CastState.of(p);
        List<Integer> waits = new ArrayList<>();
        for (String tech : st.slots()) {
            Cast c = find(tech);
            waits.add(c == null || finishes(p, c) ? 0 : !Skills.gearAllows(p, c.id()) || JewelCasts.is(c.id()) && !JewelCasts.owned(p).contains(c.id())
                    // learned is asked first: it is cheap, and owned looks through everything worn
                    || !JewelCasts.is(c.id()) && !Skills.learned(p, c.id()) && !Skills.owned(p, c.id()) ? WRONG_GEAR
                    : io.github.soundgoodizerfan.feedback.suit.SuitCasts.is(c.id()) ? io.github.soundgoodizerfan.feedback.suit.SuitCasts.wait(p, c.id())
                    : reflex(p, c) && !followUp(p, c) ? Modifiers.answering(p) ? 0 : 2 // the code of a parry
                    : !c.rearms() || followUp(p, c) ? 0
                    : JewelCasts.is(c.id()) ? JewelCasts.wait(p, c.id()) : Rearms.wait(p, c.id()));
        }
        if (waits.equals(st.waits()))
            return;
        CastState.set(p, st.withWaits(waits));
        for (int i = 0; i < Math.min(waits.size(), st.waits().size()); i++)
            if (waits.get(i) == 0 && st.waits().get(i) != 0 && st.waits().get(i) != WRONG_GEAR) {
                p.playNotifySound(io.github.soundgoodizerfan.feedback.registry.FSounds.READY_TICK.get(), net.minecraft.sounds.SoundSource.PLAYERS,
                        FeelTuning.READY_VOLUME, FeelTuning.CAST_READY_PITCH);
                break; // several at once are one tick
            }
    }

    /** One tick of a Wind-up charge: the rings gather at the hands, growing; a charge nobody released is let go. */
    private static void wind(ServerPlayer p, Winding w) {
        long held = p.level().getGameTime() - w.since();
        if (!p.isAlive() || p.isSpectator() || p.isPassenger()) {
            WINDING.remove(p.getUUID());
        } else if (held > CastTuning.WIND_STUCK_TICKS) {
            WINDING.remove(p.getUUID());
            strike(p, w);
        } else if (held % 5 == 0) {
            float charge = Math.min(1f, held / (float) CastTuning.WIND_FULL_TICKS);
            Vec3 hands = p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.5, 0);
            CastFx.gather(p.serverLevel(), hands, CastFx.STEEL, 0.4f + 0.8f * charge, 6);
            if (held == CastTuning.WIND_FULL_TICKS)
                CastFx.sound(p.serverLevel(), hands, io.github.soundgoodizerfan.feedback.registry.FSounds.CAST_LOCK.get(), 0.7f, 1.4f);
        }
    }

    /** A parry has just landed on {@code defender} for {@code amount} of damage (Parrying calls this): Reckoning banks it, Bind can hold it, Stare Down holds the others, Reflex answers it, and it may give breath back. */
    public static void parried(LivingEntity defender, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!(defender instanceof ServerPlayer p))
            return;
        Reckoning.bank(p, amount);
        Bind.parried(p, source);
        StareDown.parried(p, source.getEntity());
        Modifiers.provoked(p);
        float back = Stats.of(p, Stat.PARRY_STAMINA);
        if (back > 0f)
            Stamina.gain(p, back);
    }
}

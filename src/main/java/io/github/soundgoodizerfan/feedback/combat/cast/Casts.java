// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Modifier;
import io.github.soundgoodizerfan.feedback.combat.skill.Modifiers;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillTree.Rearm;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.weapon.CoinShot;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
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

    /** The act running now (server thread only): whose it is, its strength and whether every body it hurts is staggered. Delayed beats carry it ({@link #later}). */
    private record Act(UUID who, float power, boolean stagger) {
    }

    private static Act ACT;

    /** The one strength scalar of {@code p}'s cast (1 outside one): every modifier that changes how hard a cast hits multiplies it. */
    public static float power(net.minecraft.world.entity.player.Player p) {
        Act a = ACT;
        return a != null && a.who().equals(p.getUUID()) ? a.power() : 1f;
    }

    /** Whether a cast of {@code p} is running (its act or one of its delayed beats): a blow now is a cast's. */
    public static boolean acting(net.minecraft.world.entity.player.Player p) {
        Act a = ACT;
        return a != null && a.who().equals(p.getUUID());
    }

    private record Later(UUID who, long at, Runnable run) {
    }

    private static final List<Later> LATER = new ArrayList<>();

    /** STAND-IN: stamina Wind Back returns. */
    static final float WIND_BACK = 15f;

    /** The wait code (see {@link Rearms#wait}) for a skill whose node needs a trait the held weapon lacks. */
    public static final int WRONG_GEAR = 4;

    public static final List<Cast> ALL = List.of(
            new Cast("kick", 10, false, Casts::kick),
            new Cast("charged_kick", io.github.soundgoodizerfan.feedback.combat.kick.KickTuning.STAMINA, false,
                    io.github.soundgoodizerfan.feedback.combat.kick.ChargedKick::start, io.github.soundgoodizerfan.feedback.combat.kick.ChargedKick.HOLD),
            new Cast("field_dressing", 0, FieldDressing::act, FieldDressing.HOLD),
            new Cast("second_breath", 0, SecondBreath::act),
            new Cast("cauterize", 15, Cauterize::act),
            new Cast("shake_off", 20, ShakeOff::act),
            new Cast("tend", 0, Aid::tend, Aid.TEND),
            new Cast("cut_loose", 20, Aid::cutLoose),
            new Cast("grab", 0, false, Casts::grab),
            new Cast("coin_flip", 15, CoinShot::flip),
            new Cast("quake_leap", 25, QuakeLeap::act),
            new Cast("whirl", 30, Whirl::act),
            new Cast("forge_slam", 30, ForgeSlam::act),
            new Cast("flurry", 30, Flurry::act),
            new Cast("shadow_step", 25, ShadowStep::act),
            new Cast("walking_fire", 30, WalkingFire::act),
            new Cast("overwatch", 25, Overwatch::act),
            new Cast("pavise", 25, Pavise::act),
            new Cast("suppressing_fire", 20, SuppressingFire::act, SuppressingFire.HOLD),
            new Cast("muzzle_flash", 30, MuzzleFlash::act),
            new Cast("hamstring", 25, Hamstring::act),
            new Cast("mark_and_fire", 10, MarkAndFire::act, MarkAndFire.HOLD),
            new Cast("dropkick", 25, Dropkick::act),
            new Cast("shield_wall", 25, ShieldWall::act),
            new Cast("reckoning", 30, Reckoning::act),
            new Cast("wall_run", 20, WallRun::act),
            new Cast("vault", 25, Vault::act),
            new Cast("slide", 15, Slide::act),
            new Cast("smoke_step", 25, SmokeStep::act),
            new Cast("vanish", 5, false, Vanish::act, Vanish.HOLD),
            new Cast("pocket_sand", 15, PocketSand::act),
            new Cast("challenge", 15, Challenge::act),
            new Cast("advance", 25, Advance::act),
            new Cast("punish", 25, Punish::act),
            new Cast("haymaker", 30, Haymaker::act),
            new Cast("uppercut", 25, Uppercut::act),
            new Cast("frenzy", 30, Frenzy::act),
            new Cast("stomp", 20, Stomp::act),
            new Cast("axe_kick", 25, AxeKick::act),
            new Cast("cleave", 30, Cleave::act),
            new Cast("rend", 25, Rend::act),
            new Cast("crack_vial", 15, CrackVial::act),
            new Cast("fume", 25, Fume::act),
            new Cast("cascade", 25, Cascade::act),
            new Cast("sunder", 30, Sunder::act),
            new Cast("kindle", 20, Kindle::act),
            new Cast("barge", 25, Barge::act),
            new Cast("shoulder_charge", 30, ShoulderCharge::act),
            new Cast("pin", 20, Pin::act),
            new Cast("stampede", 20, Stampede::act),
            new Cast("called_shot", 25, CalledShot::act),
            new Cast("size_up", 15, io.github.soundgoodizerfan.feedback.combat.skill.Weakness::sizeUp),
            new Cast("exploit", 30, io.github.soundgoodizerfan.feedback.combat.skill.Weakness::exploit),
            new Cast("soft_spot", 25, io.github.soundgoodizerfan.feedback.combat.skill.Weakness::softSpot),
            new Cast("spoor", 20, Spoor::act),
            new Cast("fleet", 20, Pace::act),
            new Cast("point_blank", 25, PointBlank::act),
            new Cast("snap_volley", 30, SnapVolley::act),
            new Cast("quick_draw", 20, QuickDraw::act),
            new Cast("human_shield", 20, HumanShield::act),
            new Cast("disarm_shot", 25, DisarmShot::act),
            new Cast("shove", 0, false, Shove::act, Shove.HOLD),
            new Cast("passing_cut", 25, PassingCut::act),
            new Cast("fan_hammer", 20, Fan::act),
            new Cast("yank_guard", 20, YankGuard::act),
            new Cast("shield_bash", 20, Bash::act),
            new Cast("staff_guard", 5, false, StaffGuard::act, StaffGuard.HOLD));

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

    /** The skill tree whose node unlocks cast {@code id}, if any. */
    private static java.util.Optional<String> treeOf(String id) {
        for (var tree : io.github.soundgoodizerfan.feedback.combat.skill.SkillTrees.get().trees())
            for (var node : tree.nodes())
                if (node.effect().unlock().filter(id::equals).isPresent())
                    return java.util.Optional.of(tree.tree());
        return java.util.Optional.empty();
    }

    /** Slots {@code tech} (or clears the slot, for ""): only a technique the player has and that is castable. */
    public static void slot(ServerPlayer p, int slot, String tech) {
        if (slot < 0 || slot >= CastState.SLOTS || !tech.isEmpty() && (find(tech) == null || !Skills.owned(p, tech) || Modifiers.refuses(p, tech)))
            return;
        CastState.set(p, CastState.of(p).slotted(slot, tech));
    }

    /** A cast key press: the slotted technique fires if it is owned, rearmed and paid for (with Wind-up on, it starts a charge instead). */
    public static void fire(ServerPlayer p, int slot) {
        if (slot < 0 || slot >= CastState.SLOTS || p.isSpectator() || p.isPassenger())
            return;
        Winding w = WINDING.get(p.getUUID());
        if (w != null) {
            if (w.slot() == slot)
                release(p, slot); // a press while it is still charging means its release was lost: this press lets go instead
            return;
        }
        Cast c = find(CastState.of(p).slots().get(slot));
        if (c == null || !Skills.unlocked(p, c.id()) || Modifiers.refuses(p, c.id()))
            return;
        Holding h = HOLDING.get(p.getUUID());
        if (h != null && h.cast() == c) {
            letGo(p); // a press while it is still held means its release was lost: this press lets go instead
            return;
        }
        if (!canFire(p, c))
            return;
        if (c.hold() == null && c.rearms() && !JewelCasts.is(c.id()) && !io.github.soundgoodizerfan.feedback.suit.SuitCasts.is(c.id())
                && Modifiers.equipped(p, Modifier.WIND_UP)) {
            WINDING.put(p.getUUID(), new Winding(slot, c, p.level().getGameTime()));
            return;
        }
        if (!complete(p, c, 1f, false))
            return;
        if (c.hold() != null) {
            if (h != null)
                letGo(p); // one hold at a time
            HOLDING.put(p.getUUID(), new Holding(slot, c));
        }
    }

    /** Whether {@code c} may start now: stamina, and a rearmed technique (a suit cast waits on its own clock). */
    private static boolean canFire(ServerPlayer p, Cast c) {
        if (Stamina.get(p) < c.cost())
            return false;
        // Second Mark's second coin costs stamina but no rearm.
        boolean followUp = c.id().equals("coin_flip") && CoinShot.followUp(p);
        boolean jewel = JewelCasts.is(c.id());
        if (io.github.soundgoodizerfan.feedback.suit.SuitCasts.is(c.id()) && io.github.soundgoodizerfan.feedback.suit.SuitCasts.wait(p, c.id()) > 0)
            return false;
        return !c.rearms() || followUp || (jewel ? JewelCasts.ready(p, c.id()) : Rearms.ready(p, c.id()));
    }

    /** Runs the act at {@code power} (staggering every body it hurts if {@code stagger}) and, if it happened, pays: stamina, rearm, the bank. */
    private static boolean complete(ServerPlayer p, Cast c, float power, boolean stagger) {
        boolean followUp = c.id().equals("coin_flip") && CoinShot.followUp(p);
        boolean jewel = JewelCasts.is(c.id());
        Act before = ACT;
        ACT = new Act(p.getUUID(), power, stagger);
        boolean did;
        try {
            did = c.act().test(p);
        } finally {
            ACT = before;
        }
        if (!did)
            return false;
        io.github.soundgoodizerfan.feedback.core.EventTrigger.fire(p, "progress/combat/first_cast");
        treeOf(c.id()).ifPresent(t -> io.github.soundgoodizerfan.feedback.core.EventTrigger.fire(p, "progress/combat/cast_" + t));
        Stamina.spend(p, c.cost());
        // a jewel cast pays, wears and starts its own cooldown inside its act (JewelCasts), a charge at a time
        if (c.rearms() && !followUp && !jewel)
            Rearms.spend(p, c.id()); // after the act, so a stagger it dealt does not rearm it at once
        if (c.id().equals("cauterize") && Skills.unlocked(p, SkillKey.SEAR_SHUT))
            Rearms.shorten(p, "cauterize", CastTuning.SEAR_SHUT_REARM);
        Modifiers.emptyBank(p);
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
        if (!p.isAlive() || p.isSpectator() || p.isPassenger() || !Skills.unlocked(p, c.id()) || Modifiers.refuses(p, c.id()) || !canFire(p, c))
            return;
        boolean full = p.level().getGameTime() - w.since() >= CastTuning.WIND_FULL_TICKS;
        complete(p, c, full ? CastTuning.WIND_FULL_POWER : CastTuning.WIND_TAP_POWER, full);
    }

    private static void letGo(ServerPlayer p) {
        Holding h = HOLDING.remove(p.getUUID());
        if (h != null)
            h.cast().hold().letGo().accept(p);
    }

    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            WINDING.remove(p.getUUID());
            letGo(p);
        }
    }

    /** A real blow taken while charging spoils the cast (nothing paid); a blow dealt inside a full Wind-up's act staggers its body. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0f)
            return;
        if (event.getEntity() instanceof ServerPlayer victim && !WINDING.isEmpty())
            WINDING.remove(victim.getUUID());
        Act a = ACT;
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
        LATER.add(new Later(p.getUUID(), p.level().getGameTime() + ticks, beat));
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
        due.forEach(l -> l.run().run());
    }

    static List<LivingEntity> near(ServerPlayer p, Vec3 at, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius),
                e -> e != p && e.isAlive() && !e.isSpectator() && !p.isAlliedTo(e));
    }

    /** A stagger from {@code work} of impact on {@code target}, by the same ratio a kick uses; true if it landed. */
    static boolean stagger(ServerPlayer p, LivingEntity target, Work work) {
        int ticks = ParryTuning.staggerTicks(new Work(work.value() * power(p)), BodyMass.of(target) + BodyMass.worn(target));
        if (ticks <= 0)
            return false;
        CombatTicker.stagger(target, ticks, ParryTuning.STAGGER_SLOW);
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

    /** The grab, as a cast: a press takes hold, or lets go (and throws). Free, so a hold can always be released. */
    private static boolean grab(ServerPlayer p) {
        io.github.soundgoodizerfan.feedback.combat.grab.Grabbing.press(p);
        return true;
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
            waits.add(c == null ? 0 : !Skills.gearAllows(p, c.id()) || JewelCasts.is(c.id()) && !JewelCasts.owned(p).contains(c.id())
                    || io.github.soundgoodizerfan.feedback.suit.SuitCasts.is(c.id()) && !Skills.owned(p, c.id()) ? WRONG_GEAR
                    : io.github.soundgoodizerfan.feedback.suit.SuitCasts.is(c.id()) ? io.github.soundgoodizerfan.feedback.suit.SuitCasts.wait(p, c.id())
                    : !c.rearms() || c.id().equals("coin_flip") && CoinShot.followUp(p) ? 0
                    : JewelCasts.is(c.id()) ? JewelCasts.wait(p, c.id()) : Rearms.wait(p, c.id()));
        }
        if (!waits.equals(st.waits()))
            CastState.set(p, st.withWaits(waits));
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

    /** A parry has just landed on {@code defender} for {@code amount} of damage (Parrying calls this): Reckoning banks it, Reprisal answers it. */
    public static void parried(LivingEntity defender, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!(defender instanceof ServerPlayer p))
            return;
        Reckoning.bank(p, amount);
        Reprisal.answer(p, source);
        // Wind back: a parry made on a low bar gives breath back.
        if (Stamina.get(p) < Stamina.LOW && Skills.unlocked(p, SkillKey.WIND_BACK) && Rearms.ready(p, "wind_back")) {
            Stamina.gain(p, WIND_BACK);
            Rearms.spend(p, "wind_back");
            CastFx.sound(p.serverLevel(), p.position(), net.minecraft.sounds.SoundEvents.PLAYER_BREATH, 0.8f, 1.3f);
        }
    }
}

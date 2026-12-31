// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.grab;

import io.github.soundgoodizerfan.feedback.combat.kick.WallPins;
import java.util.ArrayList;
import java.util.List;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.cast.Touch;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.kick.Kicking;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.combat.tether.Tethers;
import io.github.soundgoodizerfan.feedback.combat.cast.Unmoved;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import top.theillusivec4.curios.api.CuriosApi;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * The grab (implementation plan 0, "Grapple"; 2.5, "Grab"): the third {@link Tether} source. A player
 * wearing a glove (a {@link GloveItem} in the Curios {@code hands} slot -- the source the ruling asks
 * for) presses the grab key at something within {@link GrabTuning#REACH}; the target gets a short rope
 * anchored on the grabber, no reel, a modest vulnerability. While held it is pinned within the rope
 * and cannot parry or roll (kept in the stagger phase). The hold ends on the key again, on
 * {@link GrabTuning#MAX_TICKS}, on distance, on either end dying or leaving, or on the grabber taking one
 * hit of {@link GrabTuning#BREAK_DAMAGE}. A body much heavier than the grabber cannot be held at all:
 * the rope takes the grabber instead. Server only; the rope is drawn by {@code TetherRopes} unchanged.
 * One hold per grabber; the tether's source id is the grabber's uuid.
 * <p>Sticky hands hold longer and are harder to knock loose, but let go late ({@link #slow}), and stick the grabber to a body too heavy
 * to lift.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Grabbing {

    /** A hold; {@code then} is what sticky hands have been asked to do with the body, done in {@code delay} ticks, or null. */
    private record Hold(UUID target, int ticks, boolean sticky, int delay, Runnable then) {
    }

    /** Sticky hands on a body too heavy to lift: the grabber goes where it goes. */
    private record Cling(UUID target, int ticks) {
    }

    private static final Map<UUID, Cling> CLINGS = new HashMap<>();

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();

    private Grabbing() {
    }

    /** Bodies let go of lately: nobody can take hold of them again yet. */
    private static final Transient<Boolean> LET_GO = Transient.create(GrabTuning.AGAIN_TICKS);

    /** How long a hold on {@code target} lasts: the base and a glove's better purchase; a player is never held for long. */
    private static int holdTicks(Player player, LivingEntity target, boolean sticky) {
        return target instanceof Player ? GrabTuning.PLAYER_TICKS
                : GrabTuning.MAX_TICKS + (gloved(player) ? GrabTuning.GLOVE_HOLD : 0) + (sticky ? GrabTuning.STICK_HOLD : 0);
    }

    /** Whether {@code player} wears a glove: it improves the grab (longer hold, heavier targets), but the {@code grab} skill is what allows it. */
    public static boolean gloved(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inv -> inv.findFirstCurio(s -> s.getItem() instanceof ModularGlove)).isPresent();
    }

    /** Whether {@code player} is holding something now (server). */
    public static boolean holding(Player player) {
        return !player.level().isClientSide && HOLDS.containsKey(player.getUUID());
    }

    /** The body {@code player} is holding now, or null. */
    public static LivingEntity held(ServerPlayer player) {
        Hold h = HOLDS.get(player.getUUID());
        return h == null ? null : find(player.server, h.target());
    }

    /** Whether {@code player} holds something with sticky hands (server). */
    public static boolean sticky(Player player) {
        Hold h = HOLDS.get(player.getUUID());
        return h != null && h.sticky();
    }

    /** Sticky hands do {@code then} with the held body late, if the hold lasts that long. False if they are already letting go. */
    public static boolean slow(ServerPlayer player, Runnable then) {
        Hold h = HOLDS.get(player.getUUID());
        if (h == null || h.then() != null)
            return false;
        HOLDS.put(player.getUUID(), new Hold(h.target(), h.ticks(), h.sticky(), GrabTuning.STICK_LET_GO_TICKS, then));
        return true;
    }

    /** Lets go of whatever {@code player} holds, without a throw; returns the body that was held, or null. */
    public static LivingEntity drop(ServerPlayer player) {
        LivingEntity held = held(player);
        release(player.server, player.getUUID());
        return held;
    }

    /** Whether {@code target} is light enough for {@code player} to grab (mass against the player's, a glove helping). */
    public static boolean canLift(Player player, LivingEntity target) {
        return canLift(player, target, 1f);
    }

    /** {@link #canLift(Player, LivingEntity)} for a hold that takes {@code more} times the mass. */
    public static boolean canLift(Player player, LivingEntity target, float more) {
        return BodyMass.of(target) <= BodyMass.of(player) * more * GrabTuning.MASS_RATIO * (gloved(player) ? GrabTuning.GLOVE_MASS : 1f);
    }

    /** A grab press: lets go if holding, otherwise tries to take hold. Nothing frees hands stuck to a body too heavy to lift. */
    public static void press(ServerPlayer player) {
        if (HOLDS.containsKey(player.getUUID())) {
            if (sticky(player))
                slow(player, () -> release(player.server, player.getUUID()));
            else
                release(player.server, player.getUUID());
            return;
        }
        if (CLINGS.containsKey(player.getUUID()))
            return;
        if (!Skills.unlocked(player, SkillKey.GRAB) || !CombatState.of(player).ready() || player.isPassenger() || player.isSpectator()) {
            denied(player);
            return;
        }
        var picked = Kicking.pick(player, player.getEyePosition(), player.getLookAngle(), GrabTuning.REACH);
        if (picked.isEmpty()) {
            denied(player);
            return;
        }
        LivingEntity target = picked.get();
        if (justLetGo(target) || Unmoved.on(target)) {
            player.displayClientMessage(Component.translatable("message.feedback.cast_refused." + (Unmoved.on(target) ? "grab_unmoved" : "grab_again")), true);
            denied(player);
            return;
        }
        if (!canLift(player, target)) {
            Touch hands = Touch.hands(player);
            if (hands.sticky() && !Allies.of(player, target)) {
                CLINGS.put(player.getUUID(), new Cling(target.getUUID(), 0));
                hands.spend(player);
                CombatCues.everyone(player, FSounds.FEEL_LIGHT.get(), FeelTuning.LIGHT_VOLUME, 0.7f);
                return;
            }
            Vec3 toward = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            player.setDeltaMovement(toward.scale(GrabTuning.YANK).add(0, 0.1, 0));
            player.hurtMarked = true;
            CombatCues.everyone(player, FSounds.FEEL_LIGHT.get(), FeelTuning.LIGHT_VOLUME, 0.7f);
            return;
        }
        hold(player, target, "grab");
        CombatCues.everyone(player, FSounds.FEEL_LIGHT.get(), FeelTuning.LIGHT_VOLUME, 1.3f);
    }

    /** {@code player} now holds {@code target}, by {@code move}. */
    public static void hold(ServerPlayer player, LivingEntity target, String move) {
        WallPins.free(target);
        Touch hands = Touch.hands(player);
        boolean sticky = hands.sticky() && !Allies.of(player, target) && !(target instanceof Player && justLetGo(target));
        if (sticky)
            hands.spend(player);
        Tethers.add(target, new Tether(player.getUUID(), new Tether.Anchor.OnEntity(player.getId()), GrabTuning.ROPE, 0f,
                GrabTuning.VULNERABILITY, new Tether.Release(0, holdTicks(player, target, sticky))));
        HOLDS.put(player.getUUID(), new Hold(target.getUUID(), 0, sticky, 0, null));
        io.github.soundgoodizerfan.feedback.combat.cast.StateMoves.land(player, move, target);
    }

    /** Ticks {@code player} has held the body in their hands. */
    public static int heldFor(ServerPlayer player) {
        Hold h = HOLDS.get(player.getUUID());
        return h == null ? 0 : h.ticks();
    }

    /** A creature {@code player} holds stays held while something carries both along; a player's time still runs out. */
    public static void keep(ServerPlayer player) {
        Hold h = HOLDS.get(player.getUUID());
        if (h != null && !(held(player) instanceof Player))
            HOLDS.put(player.getUUID(), new Hold(h.target(), 0, h.sticky(), h.delay(), h.then()));
    }

    private static void denied(ServerPlayer player) {
        player.playNotifySound(FSounds.PRESS_DENIED.get(), SoundSource.PLAYERS, FeelTuning.DENY_VOLUME, FeelTuning.DENY_PITCH);
    }

    private static LivingEntity find(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels())
            if (level.getEntity(id) instanceof LivingEntity e)
                return e;
        return null;
    }

    /** Ends {@code grabber}'s hold, taking the rope off the target; its stagger runs out in two ticks. */
    private static void release(MinecraftServer server, UUID grabber) {
        Hold h = HOLDS.remove(grabber);
        if (h != null && find(server, h.target()) instanceof LivingEntity target)
            letGo(target, grabber);
    }

    /** Whether {@code target} was let go so lately that nobody may take hold of them again. */
    public static boolean justLetGo(LivingEntity target) {
        return LET_GO.get(target.getUUID()) != null;
    }

    /** {@code target} is let go: nobody may take hold of them for a while. */
    public static void markLetGo(LivingEntity target) {
        LET_GO.put(target.getUUID(), true);
    }

    private static void letGo(LivingEntity target, UUID grabber) {
        Tethers.remove(target, grabber);
        io.github.soundgoodizerfan.feedback.combat.state.FightStates.put(target, io.github.soundgoodizerfan.feedback.combat.state.FightState.PINNED, 0, null);
        markLetGo(target);
        CombatTicker.steady(target);
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!CLINGS.isEmpty())
            cling(server);
        if (HOLDS.isEmpty())
            return;
        // Run after the walk: each ends or changes a hold.
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Map.Entry<UUID, Hold>> it = HOLDS.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Hold h = entry.getValue();
            ServerPlayer grabber = server.getPlayerList().getPlayer(entry.getKey());
            LivingEntity target = grabber == null ? null : grabber.serverLevel().getEntity(h.target()) instanceof LivingEntity l ? l : null;
            if (target == null || !target.isAlive() || !grabber.isAlive() || h.ticks() >= holdTicks(grabber, target, h.sticky()) || Unmoved.on(target)
                    || grabber.distanceTo(target) > GrabTuning.BREAK_DISTANCE) {
                it.remove();
                // Time ran out on hands already letting go: what they were asked to do is done, only sooner.
                if (h.then() != null && target != null && target.isAlive() && grabber.isAlive() && h.ticks() >= holdTicks(grabber, target, h.sticky()))
                    due.add(h.then());
                LivingEntity held = target != null ? target : find(server, h.target());
                if (held != null)
                    letGo(held, entry.getKey());
                continue;
            }
            entry.setValue(new Hold(h.target(), h.ticks() + 1, h.sticky(), h.delay() - 1, h.then()));
            if (h.then() != null && h.delay() <= 1)
                due.add(h.then());
            hold(grabber, target);
            if (h.ticks() % GrabTuning.SEAR_EVERY == 0)
                glove(grabber, target);
        }
        due.forEach(Runnable::run);
    }

    /** Draws each grabber stuck to a body back within the rope of it, until the hand comes loose. */
    private static void cling(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Cling>> it = CLINGS.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Cling c = entry.getValue();
            ServerPlayer grabber = server.getPlayerList().getPlayer(entry.getKey());
            LivingEntity target = grabber == null ? null : grabber.serverLevel().getEntity(c.target()) instanceof LivingEntity l ? l : null;
            if (target == null || !target.isAlive() || !grabber.isAlive() || c.ticks() >= GrabTuning.CLING_TICKS
                    || grabber.distanceTo(target) > GrabTuning.CLING_SNAP) {
                it.remove();
                continue;
            }
            entry.setValue(new Cling(c.target(), c.ticks() + 1));
            Vec3 offset = target.position().add(0, target.getBbHeight() * 0.5, 0)
                    .subtract(grabber.position().add(0, grabber.getBbHeight() * 0.5, 0));
            double dist = offset.length();
            if (dist <= GrabTuning.ROPE || Unmoved.on(grabber))
                continue;
            Vec3 pull = offset.scale(Math.min(GrabTuning.CLING_PULL, dist - GrabTuning.ROPE) / dist);
            grabber.setDeltaMovement(pull.x, offset.y > GrabTuning.ROPE ? pull.y : grabber.getDeltaMovement().y, pull.z);
            grabber.hurtMarked = true;
        }
    }

    /** A hot glove burns the body it holds, and gives up heat doing it. */
    private static void glove(ServerPlayer grabber, LivingEntity target) {
        Touch hands = Touch.hands(grabber);
        Tu heat = hands.heat(grabber.level());
        if (hands.band(grabber.level()) != HotContact.Band.NONE && sear(grabber, target, heat))
            hands.cool(grabber.level(), GrabTuning.SEAR_SPENT);
    }

    /**
     * A hot piece in {@code by}'s cast burns {@code body}, through its invulnerability frames and without moving it; a kill is {@code by}'s.
     * False, and nothing done, for an ally or a player {@code by} may not harm.
     */
    public static boolean sear(ServerPlayer by, LivingEntity body, Tu heat) {
        if (Allies.of(by, body) || body instanceof Player other && !by.canHarmPlayer(other))
            return false;
        Vec3 keep = body.getDeltaMovement();
        boolean marked = body.hurtMarked;
        body.invulnerableTime = 0;
        body.setLastHurtByPlayer(by);
        body.setLastHurtByMob(by);
        HotContact.burn(body, heat);
        body.setDeltaMovement(keep);
        // A player moves on their own client: the hurt must not send them the server's stale speed.
        if (body instanceof Player)
            body.hurtMarked = marked;
        return true;
    }

    /** Pins {@code target} within the rope of {@code grabber} and keeps it from acting. */
    private static void hold(ServerPlayer grabber, LivingEntity target) {
        Vec3 offset = grabber.position().add(0, grabber.getBbHeight() * 0.5, 0)
                .subtract(target.position().add(0, target.getBbHeight() * 0.5, 0));
        double dist = offset.length();
        Vec3 motion = target.getDeltaMovement();
        if (io.github.soundgoodizerfan.feedback.combat.cast.Barge.ramming(grabber))
            ; // the charge carries it
        else if (dist > GrabTuning.ROPE)
            motion = offset.normalize().scale(Math.min(GrabTuning.PULL, dist - GrabTuning.ROPE + 0.05)).add(0, motion.y, 0);
        else
            motion = new Vec3(0, motion.y, 0);
        target.setDeltaMovement(motion);
        target.hurtMarked = true;
        if (CombatState.of(target).phase() != CombatPhase.ROLL)
            CombatTicker.hold(target, 2, ParryTuning.STAGGER_SLOW);
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && HOLDS.containsKey(p.getUUID())
                && event.getNewDamage() >= GrabTuning.BREAK_DAMAGE * (sticky(p) ? GrabTuning.STICK_BREAK : 1f))
            release(p.server, p.getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        HOLDS.clear();
        CLINGS.clear();
    }
}

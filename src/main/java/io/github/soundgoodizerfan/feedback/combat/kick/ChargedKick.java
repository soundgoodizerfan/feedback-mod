// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.kick;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.net.CastShowPayload;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * The {@code charged_kick} cast: the key held winds the leg back, let go it kicks, harder the longer it was drawn.
 * The winding is the {@code KICK_CHARGE} combat phase, so it commits the fighter (no parry, roll or other kick),
 * everyone who sees them sees the pose, and anything that takes the phase away (a stagger) spoils the kick. The cast
 * kit takes the price of the kick when the winding starts and drains stamina while the key is held; an empty bar lets
 * the kick go. Its own skill: it needs no plain {@code kick}. Server only.
 *
 * <p>Holding to wind a kick up and releasing it follows One Kick (LostPatrol, MIT, {@code KickManager.handleInput}
 * and {@code releaseCharge}); no code is copied. Rejected: charging on the plain kick's own key (the plain kick
 * stays instant), paying in food, a dash to a far target, a power that keeps growing past a full draw.
 */
public final class ChargedKick {

    private static final ResourceLocation SLOW_ID = Feedback.id("kick_charge");
    public static final Casts.Hold HOLD = new Casts.Hold(KickTuning.CHARGE_DRAIN, ChargedKick::tick, ChargedKick::release);

    private ChargedKick() {
    }

    /** Starts winding up, on firm ground and free to act; false (nothing spent) otherwise. */
    public static boolean start(ServerPlayer player) {
        if (!player.onGround() || !Kicking.free(player)) {
            player.playNotifySound(FSounds.PRESS_DENIED.get(), SoundSource.PLAYERS, FeelTuning.DENY_VOLUME, FeelTuning.DENY_PITCH);
            return false;
        }
        CombatState.set(player, new CombatState(CombatPhase.KICK_CHARGE, KickTuning.CHARGE_LIMIT, 0, CombatState.of(player).iFrames()));
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(SLOW_ID);
        speed.addTransientModifier(new AttributeModifier(SLOW_ID, -KickTuning.CHARGE_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        Vec3 feet = player.position().add(0, 0.1, 0);
        CastShowPayload.send(player.serverLevel(), (byte) 7, -1, feet, feet, Vec3.ZERO, 0xB8C4D6, 1.6f, KickTuning.CHARGE_TICKS);
        sound(player, 0.6f);
        Feedback.LOGGER.info("[kick] wind up player={}", player.getScoreboardName());
        return true;
    }

    private static boolean winding(ServerPlayer player) {
        return CombatState.of(player).phase() == CombatPhase.KICK_CHARGE;
    }

    /** Ticks the leg has been drawn, read off the phase's own clock. */
    private static int drawn(ServerPlayer player) {
        return KickTuning.CHARGE_LIMIT - CombatState.of(player).ticksLeft();
    }

    private static boolean tick(ServerPlayer player) {
        if (!winding(player) || !player.isAlive() || player.isPassenger() || player.isSpectator() || Grabbing.holding(player)) {
            Feedback.LOGGER.info("[kick] wind up spoiled player={} phase={}", player.getScoreboardName(), CombatState.of(player).phase());
            stop(player);
            return false;
        }
        // The full draw is told once, to be heard without looking.
        if (drawn(player) == KickTuning.CHARGE_TICKS) {
            sound(player, 1.4f);
            Vec3 waist = player.position().add(0, KickTuning.WAIST, 0);
            CastShowPayload.send(player.serverLevel(), (byte) 4, -1, waist, waist, Vec3.ZERO, 0xFFD24A, 0.9f, 6);
        }
        return true;
    }

    /** The key let go, or the bar run dry: the kick goes, with what was drawn. */
    private static void release(ServerPlayer player) {
        boolean wound = winding(player);
        float charge = wound ? Math.min(1f, drawn(player) / (float) KickTuning.CHARGE_TICKS) : 0f;
        stop(player);
        if (!wound || !player.isAlive() || player.hasDisconnected() || player.isPassenger() || player.isSpectator())
            return;
        Feedback.LOGGER.info("[kick] release player={} charge={}", player.getScoreboardName(), charge);
        Kicking.strike(player, charge);
    }

    /** Takes the winding's slow off, and its phase if it still holds it. */
    private static void stop(ServerPlayer player) {
        player.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SLOW_ID);
        if (winding(player))
            CombatState.set(player, new CombatState(CombatPhase.IDLE, 0, 0, CombatState.of(player).iFrames()));
    }

    private static void sound(ServerPlayer player, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), FSounds.CAST_LOCK.get(), SoundSource.PLAYERS, 0.7f, pitch);
    }
}

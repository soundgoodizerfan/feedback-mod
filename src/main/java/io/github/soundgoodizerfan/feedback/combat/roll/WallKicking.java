// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.roll;

import io.github.soundgoodizerfan.feedback.combat.cast.Touch;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.Transient;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Cling;
import io.github.soundgoodizerfan.feedback.combat.cast.Pinball;
import io.github.soundgoodizerfan.feedback.combat.cast.WallRun;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The wall kick (skill unlock {@code wall_kick}): a jump pressed in the air against a wall kicks the
 * fighter off it, up and back; against a wall beside them it runs them along it. The client sends the press ({@link WallKickPayload}); the server decides.
 * It needs momentum: the fighter was sprinting or rolling on the ground (or is mid-roll) within
 * {@link WallKickTuning#MOMENTUM_TICKS}, and a kick spends it, so a wall cannot be climbed by kicking
 * again and again without touching the ground to build speed anew. Springy boots give one kick more off a faced wall before landing,
 * with no momentum asked. Direction assumes the fighter faces
 * the wall: straight back from the horizontal look.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class WallKicking {

    /** Game tick each player last had momentum (sprinting on the ground, or rolling). */
    private static final Map<UUID, Long> MOMENTUM = new HashMap<>();

    /** Who has kicked off a wall since they last stood, and who has had the springy boots' extra kick since then. */
    private static final Transient<Boolean> KICKED = Transient.create(), SPRUNG = Transient.create();

    private WallKicking() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        if (p.onGround()) {
            KICKED.remove(p.getUUID());
            SPRUNG.remove(p.getUUID());
        }
        CombatPhase phase = CombatState.of(p).phase();
        if (p.isSprinting() && p.onGround() || phase == CombatPhase.ROLL || phase == CombatPhase.ROLL_RECOVERY)
            MOMENTUM.put(p.getUUID(), p.level().getGameTime());
    }

    /** Whether a wall stands just ahead of where the fighter looks: a kick off a wall brushed sideways is not a kick. */
    private static boolean facingWall(ServerPlayer p) {
        Vec3 ahead = p.getLookAngle().multiply(1, 0, 1);
        if (ahead.lengthSqr() < 1e-6)
            return false;
        ahead = ahead.normalize().scale(0.4);
        return !p.level().noCollision(p, p.getBoundingBox().move(ahead).inflate(0, -0.1, 0));
    }

    /** The tap: a wall faced is kicked off, one beside you is run along ({@link WallRun}). Either spends the momentum and some hunger. */
    public static void kick(ServerPlayer player) {
        if (Cling.kick(player))
            return;
        Long last = MOMENTUM.get(player.getUUID());
        if (player.onGround() || player.isSpectator() || player.isPassenger() || !Skills.unlocked(player, SkillKey.WALL_KICK))
            return;
        boolean faced = facingWall(player);
        boolean pinball = faced && Pinball.on(player);
        if (!pinball && (last == null || player.level().getGameTime() - last > WallKickTuning.MOMENTUM_TICKS)) {
            if (!faced || KICKED.get(player.getUUID()) == null || SPRUNG.get(player.getUUID()) != null)
                return;
            Touch boots = Touch.feet(player);
            if (!boots.springy())
                return;
            SPRUNG.put(player.getUUID(), true);
            boots.spend(player);
        } else if (!faced && !WallRun.act(player))
            return;
        if (faced)
            KICKED.put(player.getUUID(), true);
        MOMENTUM.remove(player.getUUID());
        player.causeFoodExhaustion(WallKickTuning.EXHAUSTION);
        player.fallDistance = 0f;
        if (!faced)
            return;
        Vec3 back = player.getLookAngle().multiply(-1, 0, -1);
        back = back.lengthSqr() < 1e-6 ? Vec3.ZERO : back.normalize();
        double scale = pinball ? Pinball.kick(player) : 1;
        player.setDeltaMovement(back.x * WallKickTuning.PUSH * scale, WallKickTuning.UP * scale, back.z * WallKickTuning.PUSH * scale);
        player.hurtMarked = true;
        CombatCues.everyone(player, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 1.2f);
    }
}

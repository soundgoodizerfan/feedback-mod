// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.roll;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;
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
 * fighter off it, up and back. The client sends the press ({@link WallKickPayload}); the server decides.
 * It needs momentum: the fighter was sprinting or rolling on the ground (or is mid-roll) within
 * {@link WallKickTuning#MOMENTUM_TICKS}, and a kick spends it, so a wall cannot be climbed by kicking
 * again and again without touching the ground to build speed anew. Direction assumes the fighter faces
 * the wall: straight back from the horizontal look.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class WallKicking {

    /** Game tick each player last had momentum (sprinting on the ground, or rolling). */
    private static final Map<UUID, Long> MOMENTUM = new HashMap<>();

    /** Players who have spent their one Wall Rebound since last touching the ground. */
    private static final java.util.Set<UUID> REBOUNDED = new java.util.HashSet<>();

    private WallKicking() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        if (p.onGround())
            REBOUNDED.remove(p.getUUID());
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

    public static void kick(ServerPlayer player) {
        Long last = MOMENTUM.get(player.getUUID());
        if (last == null || player.level().getGameTime() - last > WallKickTuning.MOMENTUM_TICKS
                || player.onGround() || !facingWall(player) || player.isSpectator() || player.isPassenger()
                || !Skills.unlocked(player, SkillKey.WALL_KICK) || !Stamina.spend(player, WallKickTuning.STAMINA))
            return;
        // Wall Rebound: the kick keeps its momentum for one more kick off a second wall before the ground is touched.
        if (Skills.unlocked(player, SkillKey.WALL_REBOUND) && REBOUNDED.add(player.getUUID()))
            MOMENTUM.put(player.getUUID(), player.level().getGameTime());
        else
            MOMENTUM.remove(player.getUUID());
        Vec3 back = player.getLookAngle().multiply(-1, 0, -1);
        back = back.lengthSqr() < 1e-6 ? Vec3.ZERO : back.normalize();
        player.setDeltaMovement(back.x * WallKickTuning.PUSH, WallKickTuning.UP, back.z * WallKickTuning.PUSH);
        player.hurtMarked = true;
        player.fallDistance = 0f;
        CombatCues.everyone(player, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 1.2f);
    }
}

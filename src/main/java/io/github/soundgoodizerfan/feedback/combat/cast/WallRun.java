// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The wall run, the sideways half of Wall kick ({@code WallKicking} decides which a tap is): sprint along a wall, held up by it. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class WallRun {

    private WallRun() {
    }

    /** Per runner: the game tick the run ends and how many ticks in a row no wall has been beside it. */
    private static final io.github.soundgoodizerfan.feedback.core.Transient<long[]> RUNS = io.github.soundgoodizerfan.feedback.core.Transient.create();

    /** STAND-IN: ticks a run lasts. */
    private static final int TICKS = 18;

    public static boolean wallBeside(Player p) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            if (!p.level().noCollision(p, p.getBoundingBox().move(new Vec3(Math.cos(a), 0, Math.sin(a)).scale(0.7))))
                return true;
        }
        return false;
    }

    private static Vec3 along(ServerPlayer p) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        return look.lengthSqr() < 1e-6 ? Vec3.ZERO : look.normalize();
    }

    /** Wall run: with a wall beside you, run along it for most of a second, the wall taking your weight; look steers, crouch drops off. */
    public static boolean act(ServerPlayer p) {
        if (p.isPassenger() || !p.isSprinting() && p.onGround() || !wallBeside(p) || along(p).equals(Vec3.ZERO))
            return false;
        RUNS.put(p.getUUID(), new long[]{p.level().getGameTime() + TICKS, 0});
        Vec3 d = along(p);
        p.setDeltaMovement(d.x * 0.6, 0.3, d.z * 0.6);
        p.hurtMarked = true;
        CastFx.shards(p.serverLevel(), p.position().add(0, 0.3, 0), CastFx.STEEL, 1f, 5);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.9, 0), CastFx.STEEL, 0.1f, TICKS);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 0.8f, 1.2f);
        CombatCues.everyone(p, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 1.3f);
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || RUNS.get(p.getUUID()) == null)
            return;
        long[] run = RUNS.get(p.getUUID());
        run[1] = wallBeside(p) ? 0 : run[1] + 1;
        if (p.level().getGameTime() >= run[0] || run[1] > 2 || p.isShiftKeyDown() || p.isPassenger()) {
            RUNS.remove(p.getUUID());
            return;
        }
        Vec3 d = along(p);
        p.setDeltaMovement(d.x * 0.55, 0.02, d.z * 0.55);
        p.hurtMarked = true;
        p.fallDistance = 0f;
        var lv = p.serverLevel();
        if (p.level().getGameTime() % 3 == 0) {
            CastFx.streak(lv, p.position().add(-d.x * 1.0, 0.1, -d.z * 1.0), p.position().add(0, 0.1, 0), CastFx.STEEL, 0.025f, 4);
            CastFx.sound(lv, p.position(), FSounds.CAST_WHOOSH.get(), 0.4f, 1.4f);
        }
    }
}

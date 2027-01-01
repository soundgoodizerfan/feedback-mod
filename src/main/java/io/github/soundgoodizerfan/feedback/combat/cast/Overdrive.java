// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.GloveDrive;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Overdrive: a frenzy with no combo behind it, that the powered gloves pay for in charge and heat until the fighter or the suit ends it. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Overdrive {

    private static final ResourceLocation FAST = Feedback.id("overdrive");
    private static final int BEAT = 10;

    /** Who is running the gloves, and in which level: leaving it ends the run. */
    private static final Transient<Level> RUNS = Transient.create();

    private Overdrive() {
    }

    static boolean running(ServerPlayer p) {
        return RUNS.get(p.getUUID()) != null;
    }

    static boolean act(ServerPlayer p) {
        if (running(p)) {
            end(p);
            return true;
        }
        if (!GloveDrive.run(p, ShowTuning.DRIVE_EU, ShowTuning.DRIVE_TU))
            return Casts.refuse(p, "overdrive");
        var speed = p.getAttribute(Attributes.ATTACK_SPEED);
        speed.removeModifier(FAST);
        speed.addTransientModifier(new AttributeModifier(FAST, ShowTuning.DRIVE_SPEED, Operation.ADD_MULTIPLIED_TOTAL));
        RUNS.put(p.getUUID(), p.level());
        CastFx.shards(p.serverLevel(), p.position().add(0, 1, 0), CastFx.EMBER, 1.8f, 8);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SURGE.get(), 0.7f, 1.3f);
        Feedback.LOGGER.info("[overdrive] {} runs the gloves", p.getScoreboardName());
        return true;
    }

    private static void end(ServerPlayer p) {
        RUNS.remove(p.getUUID());
        p.getAttribute(Attributes.ATTACK_SPEED).removeModifier(FAST);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_VEIL.get(), 0.6f, 0.8f);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (RUNS.size() == 0 || !(event.getEntity() instanceof ServerPlayer p) || !running(p))
            return;
        if (!p.isAlive() || RUNS.get(p.getUUID()) != p.level() || !GloveDrive.run(p, ShowTuning.DRIVE_EU, ShowTuning.DRIVE_TU)) {
            end(p);
            return;
        }
        if (p.tickCount % BEAT == 0) {
            CastFx.heartbeat(p, 1.4f);
            CastFx.shards(p.serverLevel(), p.position().add(0, 1.1, 0), CastFx.EMBER, 0.5f, 3);
        }
    }
}

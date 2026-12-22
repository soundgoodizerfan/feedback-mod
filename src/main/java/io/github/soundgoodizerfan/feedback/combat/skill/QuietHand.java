// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.GameEventListenerRegistry;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.VanillaGameEvent;

/**
 * Quiet feet: the vibrations a player's footsteps give off carry half as far. Vanilla gives each listener (sculk sensor 8 blocks, warden 16) its own
 * reach, and an event is heard by whoever is inside it; here the event is taken from vanilla and delivered by the same walk of the listener registry,
 * but a listener is reached only inside {@code reach * (1 - HUSH)}. Server side, no client state.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class QuietHand {

    private QuietHand() {
    }

    /** STAND-IN: the share of its reach a listener loses to a quiet step. */
    private static final float HUSH = 0.5f;

    @SubscribeEvent
    public static void onGameEvent(VanillaGameEvent event) {
        if (!(event.getCause() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level))
            return;
        if (!event.getVanillaEvent().is(GameEvent.STEP) || !Skills.unlocked(player, SkillKey.QUIET_FEET))
            return;
        event.setCanceled(true);
        Holder<GameEvent> gameEvent = event.getVanillaEvent();
        Vec3 pos = event.getEventPosition();
        GameEvent.Context context = event.getContext();
        List<GameEvent.ListenerInfo> heard = new ArrayList<>();
        GameEventListenerRegistry.ListenerVisitor visitor = (listener, at) -> {
            double reach = listener.getListenerRadius() * (1f - HUSH);
            if (at.distanceToSqr(pos) > reach * reach)
                return;
            if (listener.getDeliveryMode() == GameEventListener.DeliveryMode.BY_DISTANCE)
                heard.add(new GameEvent.ListenerInfo(gameEvent, pos, context, listener, at));
            else
                listener.handleGameEvent(level, gameEvent, context, pos);
        };
        int r = gameEvent.value().notificationRadius();
        int x0 = SectionPos.blockToSectionCoord((int) Math.floor(pos.x) - r), x1 = SectionPos.blockToSectionCoord((int) Math.floor(pos.x) + r);
        int y0 = SectionPos.blockToSectionCoord((int) Math.floor(pos.y) - r), y1 = SectionPos.blockToSectionCoord((int) Math.floor(pos.y) + r);
        int z0 = SectionPos.blockToSectionCoord((int) Math.floor(pos.z) - r), z1 = SectionPos.blockToSectionCoord((int) Math.floor(pos.z) + r);
        for (int cx = x0; cx <= x1; cx++)
            for (int cz = z0; cz <= z1; cz++) {
                ChunkAccess chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk != null)
                    for (int cy = y0; cy <= y1; cy++)
                        chunk.getListenerRegistry(cy).visitInRangeListeners(gameEvent, pos, context, visitor);
            }
        java.util.Collections.sort(heard);
        for (GameEvent.ListenerInfo info : heard)
            info.recipient().handleGameEvent(level, info.gameEvent(), info.context(), info.source());
    }
}

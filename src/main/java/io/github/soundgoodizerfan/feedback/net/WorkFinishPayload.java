// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bench.CutGames;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.bench.WorkSession;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * What the player did in the session they began ({@link WorkBeginPayload}): the tick of the pull (negative for none), and each blow's release tick
 * (from the pull) and charge (a drag's samples ride in the same lists: its progress as the charge, with the lateral offsets as the aims; a swing's aim is its aim); or {@code auto} with the count of items it was asked to work, which grades the sloppy average. The menu replays it
 * ({@link PartBenchMenu#finishWork}); it never trusts a grade.
 */
public record WorkFinishPayload(int container, int pull, List<Integer> ticks, List<Integer> charges, List<Integer> aims, int auto) implements CustomPacketPayload {

    public static final Type<WorkFinishPayload> TYPE = new Type<>(Feedback.id("work_finish"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WorkFinishPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WorkFinishPayload::container,
            ByteBufCodecs.VAR_INT, WorkFinishPayload::pull,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), WorkFinishPayload::ticks,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), WorkFinishPayload::charges,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), WorkFinishPayload::aims,
            ByteBufCodecs.VAR_INT, WorkFinishPayload::auto,
            WorkFinishPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WorkFinishPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof PartBenchMenu menu
                    && menu.containerId == payload.container()) {
                List<WorkSession.Blow> blows = new java.util.ArrayList<>();
                for (int i = 0; i < Math.min(payload.ticks().size(), payload.charges().size()); i++)
                    blows.add(new WorkSession.Blow(Math.max(0, payload.ticks().get(i)), Math.max(0, Math.min(CutGames.BOARD, payload.charges().get(i)))));
                menu.finishWork(player, payload.pull(), blows, payload.aims(), payload.auto());
            }
        });
    }
}

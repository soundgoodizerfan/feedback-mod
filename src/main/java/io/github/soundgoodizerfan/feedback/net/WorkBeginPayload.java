// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The player began a work session (pull, then charged blows) at the smithing table or anvil they have open: the menu, what is worked
 * ({@code stock} false is a shape on the menu's list, true is the centre stack turned through the deformation table), the shape's index, and the
 * set-up picks (orientation and clamp) and a seed the cut games lay their lines from. The menu notes when and how hot the stock is, so it can judge the finish against the same heat clock and
 * refuse a result sent faster than it could be played ({@link PartBenchMenu#beginWork}).
 */
public record WorkBeginPayload(int container, boolean stock, int option, int orient, int clamp, int seed) implements CustomPacketPayload {

    public static final Type<WorkBeginPayload> TYPE = new Type<>(Feedback.id("work_begin"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WorkBeginPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WorkBeginPayload::container,
            ByteBufCodecs.BOOL, WorkBeginPayload::stock,
            ByteBufCodecs.VAR_INT, WorkBeginPayload::option,
            ByteBufCodecs.VAR_INT, WorkBeginPayload::orient,
            ByteBufCodecs.VAR_INT, WorkBeginPayload::clamp,
            ByteBufCodecs.VAR_INT, WorkBeginPayload::seed,
            WorkBeginPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WorkBeginPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof PartBenchMenu menu
                    && menu.containerId == payload.container())
                menu.beginWork(player, payload.stock(), payload.option(), payload.orient(), payload.clamp(), payload.seed());
        });
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.part.LensLapping;
import io.github.soundgoodizerfan.feedback.process.Lapping;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A lapping, once, at its end: the ticks the tip dwelt in each sector of the lens. Samples only; the server grades ({@link LensLapping#finish}). */
public record LapFinishPayload(List<Integer> sectors) implements CustomPacketPayload {

    public static final Type<LapFinishPayload> TYPE = new Type<>(Feedback.id("lap_finish"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LapFinishPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(Lapping.SECTORS)), LapFinishPayload::sectors, LapFinishPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LapFinishPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player)
                LensLapping.finish(player, payload.sectors());
        });
    }
}

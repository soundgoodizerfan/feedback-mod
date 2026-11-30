// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.hud.PingOverlay;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** A ping's finds, to the one player who tapped: ore positions and hidden hazards to outline for {@code ticks}. */
public record PingPayload(List<BlockPos> found, List<Hidden> hidden, int ticks) implements CustomPacketPayload {

    /** A hidden place and what it holds ({@code Ping.WATER} and its neighbours). */
    public record Hidden(BlockPos pos, int kind) {
        static final StreamCodec<ByteBuf, Hidden> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Hidden::pos, ByteBufCodecs.VAR_INT, Hidden::kind, Hidden::new);
    }

    public static final Type<PingPayload> TYPE = new Type<>(Feedback.id("ping"));

    public static final StreamCodec<ByteBuf, PingPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), PingPayload::found,
            Hidden.STREAM_CODEC.apply(ByteBufCodecs.list()), PingPayload::hidden,
            ByteBufCodecs.VAR_INT, PingPayload::ticks,
            PingPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PingPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> PingOverlay.show(payload.found(), payload.hidden(), payload.ticks()));
    }
}

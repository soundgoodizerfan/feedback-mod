// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.suit.Wrist;
import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The wrist screen asks the worn exo bracer for something: say it is open or shut ({@link #WATCH}, arg 1 or 0; the live view is sent only
 * while open), flip a switch ({@link #SWITCH}, arg a {@link io.github.soundgoodizerfan.feedback.suit.WristState} bit), or set Deadman's
 * health line ({@link #LINE}, arg percent) or cast key ({@link #KEY}, arg 0 to 4). The server checks each against the bracer worn.
 */
public record WristPayload(byte action, int arg) implements CustomPacketPayload {

    public static final byte WATCH = 0, SWITCH = 1, LINE = 2, KEY = 3;

    public static final Type<WristPayload> TYPE = new Type<>(Feedback.id("wrist"));

    public static final StreamCodec<ByteBuf, WristPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE, WristPayload::action, ByteBufCodecs.VAR_INT, WristPayload::arg, WristPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WristPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Wrist.handle((ServerPlayer) context.player(), payload.action(), payload.arg()));
    }
}

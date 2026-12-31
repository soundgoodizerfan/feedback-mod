// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** One line from the Pager blob, for the wearer's client to show and keep. */
public record WristPagePayload(String line) implements CustomPacketPayload {

    public static final int LENGTH = 64;

    public static final Type<WristPagePayload> TYPE = new Type<>(Feedback.id("wrist_page"));

    public static final StreamCodec<ByteBuf, WristPagePayload> STREAM_CODEC =
            ByteBufCodecs.stringUtf8(LENGTH).map(WristPagePayload::new, WristPagePayload::line);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WristPagePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.suit.WristClient.page(payload.line()));
    }
}

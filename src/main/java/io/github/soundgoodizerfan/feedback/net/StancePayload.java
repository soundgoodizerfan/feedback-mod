// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.hit.Stance;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The player picked a stance on the wheel ({@link Stances}). The style is checked in {@link Stance#of}: this is the trust boundary. */
public record StancePayload(int grip, String style) implements CustomPacketPayload {

    public static final Type<StancePayload> TYPE = new Type<>(Feedback.id("stance"));

    public static final StreamCodec<ByteBuf, StancePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StancePayload::grip, ByteBufCodecs.STRING_UTF8, StancePayload::style, StancePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StancePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player)
                Stances.set(player, Stance.of(payload.grip(), payload.style()));
        });
    }
}

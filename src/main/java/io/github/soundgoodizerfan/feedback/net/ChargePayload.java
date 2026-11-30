// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.combat.BladeCharge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The charge's use key: sent on each change and as a heartbeat while held ({@link BladeCharge}). */
public record ChargePayload(boolean held) implements CustomPacketPayload {

    public static final Type<ChargePayload> TYPE = new Type<>(Feedback.id("charge"));

    public static final StreamCodec<ByteBuf, ChargePayload> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(ChargePayload::new, ChargePayload::held);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ChargePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> BladeCharge.hold((ServerPlayer) context.player(), payload.held()));
    }
}

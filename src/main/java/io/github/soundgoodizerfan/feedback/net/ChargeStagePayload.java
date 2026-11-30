// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.combat.ChargeClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** To players tracking a charging wielder: their stage, 0 none, 1 engaged, 2 tired, 3 disengaged. */
public record ChargeStagePayload(int entity, int stage) implements CustomPacketPayload {

    public static final Type<ChargeStagePayload> TYPE = new Type<>(Feedback.id("charge_stage"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChargeStagePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChargeStagePayload::entity,
            ByteBufCodecs.VAR_INT, ChargeStagePayload::stage,
            ChargeStagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ChargeStagePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ChargeClient.setStage(payload.entity(), payload.stage()));
    }
}

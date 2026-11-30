// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.hit.Stance;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A fighter's stance, sent to the fighter and everyone who sees them. */
public record StanceSyncPayload(UUID player, int grip, int swing) implements CustomPacketPayload {

    public static final Type<StanceSyncPayload> TYPE = new Type<>(Feedback.id("stance_sync"));

    public static final StreamCodec<ByteBuf, StanceSyncPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, StanceSyncPayload::player, ByteBufCodecs.VAR_INT, StanceSyncPayload::grip,
            ByteBufCodecs.VAR_INT, StanceSyncPayload::swing, StanceSyncPayload::new);

    public static StanceSyncPayload of(UUID player, Stance stance) {
        return new StanceSyncPayload(player, stance.grip().ordinal(), stance.swing().ordinal());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StanceSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Stances.heard(payload.player(), Stance.of(payload.grip(), payload.swing())));
    }
}

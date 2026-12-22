// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.hud.ComboPips;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the owner's combo, sent only when it changes: its steps (0 ends it), the ticks it has left, and whether its clock is held. */
public record ComboPayload(int count, int ticks, boolean held) implements CustomPacketPayload {

    public static final Type<ComboPayload> TYPE = new Type<>(Feedback.id("combo"));

    public static final StreamCodec<ByteBuf, ComboPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ComboPayload::count, ByteBufCodecs.VAR_INT, ComboPayload::ticks, ByteBufCodecs.BOOL, ComboPayload::held,
            ComboPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player, int count, int ticks, boolean held) {
        PacketDistributor.sendToPlayer(player, new ComboPayload(count, ticks, held));
    }

    public static void handle(ComboPayload p, IPayloadContext context) {
        context.enqueueWork(() -> ComboPips.take(p.count(), p.ticks(), p.held()));
    }
}

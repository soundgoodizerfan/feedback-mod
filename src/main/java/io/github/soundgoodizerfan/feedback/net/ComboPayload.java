// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.hud.ComboPips;
import io.github.soundgoodizerfan.feedback.combat.cast.Combo;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** Server to client: the owner's combo, sent only when it changes: its steps (0 ends it), the ticks it has left, whether its clock is held, and the kinds of hit in it, three bits each (ordinal + 1), oldest lowest. */
public record ComboPayload(int count, int ticks, boolean held, int kinds) implements CustomPacketPayload {

    public static final Type<ComboPayload> TYPE = new Type<>(Feedback.id("combo"));

    public static final StreamCodec<ByteBuf, ComboPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ComboPayload::count, ByteBufCodecs.VAR_INT, ComboPayload::ticks, ByteBufCodecs.BOOL, ComboPayload::held,
            ByteBufCodecs.VAR_INT, ComboPayload::kinds,
            ComboPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player, int count, int ticks, boolean held, List<Combo.Kind> kinds) {
        int packed = 0;
        for (int i = 0; i < kinds.size(); i++)
            packed |= kinds.get(i).ordinal() + 1 << 3 * i;
        PacketDistributor.sendToPlayer(player, new ComboPayload(count, ticks, held, packed));
    }

    public static void handle(ComboPayload p, IPayloadContext context) {
        context.enqueueWork(() -> ComboPips.take(p.count(), p.ticks(), p.held(), p.kinds()));
    }
}

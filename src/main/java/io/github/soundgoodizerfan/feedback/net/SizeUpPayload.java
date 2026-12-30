// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.hud.SizeUpHud;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Every creature the player has read, as the server sees it: which, how long the read has left, what it is giving away
 * (a bit set, see {@code Weakness.Setup}), whether an exploit is armed on it, what is banked on it (under 0: it holds no bank), its weak spot
 * (height as a share of the body's, under 0 for none, and bearing from its facing) and whether it is about to strike. Sent when a read
 * is made and every few ticks after; an empty list clears the HUD. Health and armour the client reads off the entity.
 */
public record SizeUpPayload(List<Entry> reads) implements CustomPacketPayload {

    public record Entry(int id, int left, int mask, boolean armed, float bank, float height, float bearing, boolean tell) {
    }

    public static final Type<SizeUpPayload> TYPE = new Type<>(Feedback.id("size_up"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SizeUpPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.reads.size());
                for (Entry e : p.reads) {
                    buf.writeVarInt(e.id);
                    buf.writeVarInt(e.left);
                    buf.writeVarInt(e.mask);
                    buf.writeBoolean(e.armed);
                    buf.writeFloat(e.bank);
                    buf.writeFloat(e.height);
                    buf.writeFloat(e.bearing);
                    buf.writeBoolean(e.tell);
                }
            },
            buf -> {
                int n = buf.readVarInt();
                List<Entry> out = new ArrayList<>();
                for (int i = 0; i < n; i++)
                    out.add(new Entry(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean()));
                return new SizeUpPayload(out);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player, List<Entry> reads) {
        PacketDistributor.sendToPlayer(player, new SizeUpPayload(reads));
    }

    public static void handle(SizeUpPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SizeUpHud.take(payload.reads()));
    }
}

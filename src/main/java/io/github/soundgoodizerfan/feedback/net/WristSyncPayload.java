// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * What the wearer's exo bracer is doing now. {@code powered} is sent whenever it changes; the rest is filled only while the wrist screen is
 * open, and sent only when it changed. The bracer's battery, disks, modules and switches are read from the worn stack itself.
 *
 * @param powered whether either battery feeds it
 * @param suit    whether the worn suit's battery is the one paying
 * @param draw    Eu a tick being drawn now
 * @param program the program's state: 0 none, 1 stopped, 2 running, 3 stopped on an error
 * @param log     the program's last messages, what it printed and why it failed, oldest first (at most {@link #LOG_LINES})
 */
public record WristSyncPayload(boolean powered, boolean suit, float draw, int program, List<Component> log) implements CustomPacketPayload {

    public static final int LOG_LINES = 8, LINE_LENGTH = 64;
    public static final int NONE = 0, STOPPED = 1, RUNNING = 2, FAILED = 3;

    public static final WristSyncPayload OFF = new WristSyncPayload(false, false, 0f, NONE, List.of());

    public static final Type<WristSyncPayload> TYPE = new Type<>(Feedback.id("wrist_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WristSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, WristSyncPayload::powered,
            ByteBufCodecs.BOOL, WristSyncPayload::suit,
            ByteBufCodecs.FLOAT, WristSyncPayload::draw,
            ByteBufCodecs.VAR_INT, WristSyncPayload::program,
            ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(LOG_LINES)), WristSyncPayload::log,
            WristSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WristSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.suit.WristClient.apply(payload));
    }
}

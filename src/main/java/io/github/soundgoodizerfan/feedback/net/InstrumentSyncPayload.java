// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.fitting.mount.InstrumentStore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Every mounted instrument of one chunk, replacing what the client had: sent on a change and when the chunk is first watched. */
public record InstrumentSyncPayload(long chunk, List<Entry> entries) implements CustomPacketPayload {

    public record Entry(BlockPos pos, Direction face, Direction front, ItemStack stack) {
    }

    public static final Type<InstrumentSyncPayload> TYPE = new Type<>(Feedback.id("instruments"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Entry> ENTRY = StreamCodec.composite(
            BlockPos.STREAM_CODEC, Entry::pos,
            Direction.STREAM_CODEC, Entry::face,
            Direction.STREAM_CODEC, Entry::front,
            ItemStack.STREAM_CODEC, Entry::stack,
            Entry::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, InstrumentSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, InstrumentSyncPayload::chunk,
            ENTRY.apply(ByteBufCodecs.list()), InstrumentSyncPayload::entries,
            InstrumentSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InstrumentSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InstrumentStore.receive(context.player().level(), payload));
    }
}

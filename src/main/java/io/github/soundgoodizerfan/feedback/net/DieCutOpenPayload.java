// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The vice's family-pick screen wants opening: the vice and the die-stock ingot clamped in it (which carries its mark, if it has one). */
public record DieCutOpenPayload(BlockPos pos, ItemStack blank) implements CustomPacketPayload {

    public static final Type<DieCutOpenPayload> TYPE = new Type<>(Feedback.id("die_cut_open"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DieCutOpenPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DieCutOpenPayload::pos,
            ItemStack.STREAM_CODEC, DieCutOpenPayload::blank,
            DieCutOpenPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DieCutOpenPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.ClientPayloads.openDieCut(payload));
    }
}

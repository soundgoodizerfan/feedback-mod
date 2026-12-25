// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** An empty hand swept across the flatbread placed at {@code pos}: it rolls up over its filling, or opens again. */
public record FeastRollPayload(BlockPos pos) implements CustomPacketPayload {

    public static final Type<FeastRollPayload> TYPE = new Type<>(Feedback.id("feast_roll"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FeastRollPayload> STREAM_CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, FeastRollPayload::pos, FeastRollPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FeastRollPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Reach first: it keeps a far position from loading its chunk.
            if (context.player() instanceof ServerPlayer player && !player.isSpectator() && player.getMainHandItem().isEmpty()
                    && player.canInteractWithBlock(payload.pos(), 1.0) && player.level().mayInteract(player, payload.pos())
                    && player.level().getBlockEntity(payload.pos()) instanceof FeastBlockEntity feast)
                feast.roll(player);
        });
    }
}

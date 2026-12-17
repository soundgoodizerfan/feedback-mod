// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringGames;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: how the Engineering Table's hand-work game went, one packet per assembly: the raw inputs of the play (see {@code EngineeringGames}). The menu
 * checks it asked for a game, grades the inputs itself, scores a result that came faster than it could be played as nothing, and uses it only to
 * move the start condition ({@link EngineeringTableMenu#finishMinigame}); a poor score never blocks the craft.
 */
public record MinigameSamplesPayload(int container, java.util.List<Float> samples) implements CustomPacketPayload {

    public static final Type<MinigameSamplesPayload> TYPE = new Type<>(Feedback.id("minigame_samples"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MinigameSamplesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MinigameSamplesPayload::container,
            ByteBufCodecs.FLOAT.apply(ByteBufCodecs.list(EngineeringGames.MAX_SAMPLES)), MinigameSamplesPayload::samples,
            MinigameSamplesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MinigameSamplesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof EngineeringTableMenu menu
                    && menu.containerId == payload.container())
                menu.finishMinigame(player, payload.samples());
        });
    }
}

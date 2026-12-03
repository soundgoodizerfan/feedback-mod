// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A player began a melee swing with an upswing (client/UpswingSwing): the clip, how long the whole swing
 * takes, where in it the strike falls, and the sound for that moment. The server only relays it to the
 * players who can see the swinger, since the blow itself arrives later as an ordinary attack; it checks
 * nothing but that the sender may act, because the swing carries no damage.
 */
public record SwingStartPayload(String clip, int hand, float length, float upswing, String sound)
        implements CustomPacketPayload {

    private static final float FULL_SWING = 0.9f;

    public static final Type<SwingStartPayload> TYPE = new Type<>(Feedback.id("swing_start"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwingStartPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SwingStartPayload::clip,
            ByteBufCodecs.VAR_INT, SwingStartPayload::hand,
            ByteBufCodecs.FLOAT, SwingStartPayload::length,
            ByteBufCodecs.FLOAT, SwingStartPayload::upswing,
            ByteBufCodecs.STRING_UTF8, SwingStartPayload::sound,
            SwingStartPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SwingStartPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator())
                return;
            io.github.soundgoodizerfan.feedback.combat.hit.MeleeSweep.swingBegan(player);
            // Only a swing begun at full charge arms what a full swing does.
            if (payload.hand() != 1 && player.getAttackStrengthScale(0.5f) >= FULL_SWING)
                io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits.swung(player,
                        Math.round(Math.clamp(payload.length(), 1f, 100f) * Math.clamp(payload.upswing(), 0.05f, 0.95f)));
            PacketDistributor.sendToPlayersTrackingEntity(player, new SwingPlayPayload(player.getId(), payload.clip(),
                    payload.hand(), Math.clamp(payload.length(), 1f, 100f), Math.clamp(payload.upswing(), 0.05f, 0.95f),
                    payload.sound()));
        });
    }
}

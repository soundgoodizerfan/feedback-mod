// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.kick;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A kick's recoil, applied on the kicker's own client, which is where their motion lives: the server cannot add to a
 * speed it does not hold. The horizontal speed is set ({@code x}, {@code z}); the lift is added to a falling or
 * standing body but never raises it past the lift itself, so a wall breaks no fall.
 */
public record KickRecoilPayload(float x, float z, float lift) implements CustomPacketPayload {

    public static final Type<KickRecoilPayload> TYPE = new Type<>(Feedback.id("kick_recoil"));

    public static final StreamCodec<RegistryFriendlyByteBuf, KickRecoilPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, KickRecoilPayload::x,
            ByteBufCodecs.FLOAT, KickRecoilPayload::z,
            ByteBufCodecs.FLOAT, KickRecoilPayload::lift,
            KickRecoilPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(KickRecoilPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            Vec3 v = player.getDeltaMovement();
            double y = v.y >= payload.lift ? v.y : Math.min(v.y + payload.lift, payload.lift);
            player.setDeltaMovement(payload.x, y, payload.z);
            Feedback.LOGGER.info("[kick] recoil applied from={} to={}", v, player.getDeltaMovement());
        });
    }
}

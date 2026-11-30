// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.kick;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A launched body spins: how it is drawn, nothing else. {@code dx} and {@code dz} are the unit direction it flies,
 * {@code rate} the degrees it turns a tick; a rate of 0 brings a spinning body upright.
 */
public record KickTumblePayload(int entity, float dx, float dz, float rate) implements CustomPacketPayload {

    public static final Type<KickTumblePayload> TYPE = new Type<>(Feedback.id("kick_tumble"));

    public static final StreamCodec<RegistryFriendlyByteBuf, KickTumblePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, KickTumblePayload::entity,
            ByteBufCodecs.FLOAT, KickTumblePayload::dx,
            ByteBufCodecs.FLOAT, KickTumblePayload::dz,
            ByteBufCodecs.FLOAT, KickTumblePayload::rate,
            KickTumblePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(KickTumblePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.combat.KickTumble.accept(payload));
    }
}

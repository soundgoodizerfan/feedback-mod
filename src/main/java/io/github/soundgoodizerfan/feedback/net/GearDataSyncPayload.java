// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import java.util.HashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ships the modular model's files (types, parts, quantities) to the client, which parses them as the server did. */
public record GearDataSyncPayload(Map<ResourceLocation, String> files) implements CustomPacketPayload {

    public static final Type<GearDataSyncPayload> TYPE = new Type<>(Feedback.id("gear_data_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GearDataSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.stringUtf8(1 << 20)), GearDataSyncPayload::files,
            GearDataSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GearDataSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> GearData.setClient(payload.files()));
    }
}

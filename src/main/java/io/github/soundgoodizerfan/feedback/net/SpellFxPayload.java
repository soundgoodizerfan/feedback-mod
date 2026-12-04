// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.spell.NuclearFx;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * One spell effect for the clients to draw. Purely visual.
 *
 * @param look   a {@code SpellLook} ordinal
 * @param source the entity id it comes from, or -1
 * @param size   the radius it acts over, in blocks
 */
public record SpellFxPayload(byte look, int source, Vec3 from, Vec3 to, float size) implements CustomPacketPayload {

    public static final Type<SpellFxPayload> TYPE = new Type<>(Feedback.id("spell_fx"));

    /** How far off an effect is still sent. */
    private static final double RANGE = 128;

    public static final StreamCodec<RegistryFriendlyByteBuf, SpellFxPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeByte(p.look);
                buf.writeVarInt(p.source);
                buf.writeVec3(p.from);
                buf.writeVec3(p.to);
                buf.writeFloat(p.size);
            },
            buf -> new SpellFxPayload(buf.readByte(), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(ServerLevel level, SpellFxPayload p) {
        PacketDistributor.sendToPlayersNear(level, null, p.from.x, p.from.y, p.from.z, RANGE, p);
    }

    public static void handle(SpellFxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> NuclearFx.add(payload));
    }
}

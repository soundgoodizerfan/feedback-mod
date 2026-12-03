// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.vehicle.PhysicsWand;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.UUID;

/**
 * What the creative physics wand asks of the server: drag a body (its grabbed point, where that point should be from the
 * eyes, and how the body should be turned), let go, or lock and unlock it.
 */
public record PhysicsWandPayload(Action action, UUID body, Vector3d anchor, Vector3d goal, Quaterniond turn) implements CustomPacketPayload {

    public enum Action { DRAG, STOP, LOCK }

    public static final Type<PhysicsWandPayload> TYPE = new Type<>(Feedback.id("physics_wand"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PhysicsWandPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.action);
                buf.writeUUID(p.body);
                for (double d : new double[] {p.anchor.x, p.anchor.y, p.anchor.z, p.goal.x, p.goal.y, p.goal.z,
                        p.turn.x, p.turn.y, p.turn.z, p.turn.w})
                    buf.writeDouble(d);
            },
            buf -> new PhysicsWandPayload(buf.readEnum(Action.class), buf.readUUID(),
                    new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    new Quaterniond(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble())));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PhysicsWandPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player)
                PhysicsWand.act(player, payload);
        });
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** What an emplaced gun needs said between the sides: a client's attack and use keys are the gun's while one stands. */
public final class EmplacementPayloads {

    private EmplacementPayloads() {
    }

    /** Server to the owner: a gun of theirs stands, or no longer does. */
    public record Standing(boolean on) implements CustomPacketPayload {
        public static final Type<Standing> TYPE = new Type<>(Feedback.id("emplacement_standing"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Standing> STREAM_CODEC =
                ByteBufCodecs.BOOL.map(Standing::new, Standing::on).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Standing p, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.combat.EmplacementClient.standing(p.on()));
        }
    }

    /** Owner to server: attack or use is held, or was let go. */
    public record Pull(boolean held) implements CustomPacketPayload {
        public static final Type<Pull> TYPE = new Type<>(Feedback.id("emplacement_pull"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Pull> STREAM_CODEC =
                ByteBufCodecs.BOOL.map(Pull::new, Pull::held).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Pull p, IPayloadContext context) {
            context.enqueueWork(() -> Emplacement.pull((ServerPlayer) context.player(), p.held()));
        }
    }
}

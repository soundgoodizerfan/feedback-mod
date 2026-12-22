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

/** What the client says about casting: fire a slot, let go of it, or slot a technique. The server checks everything, and answers only a press that did nothing. */
public final class CastPayloads {

    private CastPayloads() {
    }

    public record Fire(int slot) implements CustomPacketPayload {
        public static final Type<Fire> TYPE = new Type<>(Feedback.id("cast_fire"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Fire> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(Fire::new, Fire::slot).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Fire p, IPayloadContext context) {
            context.enqueueWork(() -> Casts.fire((ServerPlayer) context.player(), p.slot()));
        }
    }

    /** A cast key let go: ends a held cast on that slot. */
    public record Release(int slot) implements CustomPacketPayload {
        public static final Type<Release> TYPE = new Type<>(Feedback.id("cast_release"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Release> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(Release::new, Release::slot).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Release p, IPayloadContext context) {
            context.enqueueWork(() -> Casts.release((ServerPlayer) context.player(), p.slot()));
        }
    }

    public record Slot(int slot, String tech) implements CustomPacketPayload {
        public static final Type<Slot> TYPE = new Type<>(Feedback.id("cast_slot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Slot> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Slot::slot, ByteBufCodecs.STRING_UTF8, Slot::tech, Slot::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Slot p, IPayloadContext context) {
            context.enqueueWork(() -> Casts.slot((ServerPlayer) context.player(), p.slot(), p.tech()));
        }
    }

    /** Server to the caster: the press on {@code slot} did nothing; {@code tired} if it was for want of stamina. */
    public record Denied(int slot, boolean tired) implements CustomPacketPayload {
        public static final Type<Denied> TYPE = new Type<>(Feedback.id("cast_denied"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Denied> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Denied::slot, ByteBufCodecs.BOOL, Denied::tired, Denied::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Denied p, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.hud.CastHud.denied(p.slot(), p.tired()));
        }
    }

    /** Client to server: put modifier {@code id} (empty: none) in socket {@code slot} (a {@code Modifier.Slot} ordinal). The server checks everything. */
    public record Equip(int slot, String id) implements CustomPacketPayload {
        public static final Type<Equip> TYPE = new Type<>(Feedback.id("modifier_equip"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Equip> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Equip::slot, ByteBufCodecs.STRING_UTF8, Equip::id, Equip::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Equip p, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.combat.skill.Modifiers.equip((ServerPlayer) context.player(), p.slot(), p.id()));
        }
    }
}

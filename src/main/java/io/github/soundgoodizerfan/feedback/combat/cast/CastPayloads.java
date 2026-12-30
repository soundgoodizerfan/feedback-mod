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

    /** Client to server: the shove key went down or was let go. */
    public record ShoveKey(boolean down) implements CustomPacketPayload {
        public static final Type<ShoveKey> TYPE = new Type<>(Feedback.id("shove_key"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShoveKey> STREAM_CODEC =
                ByteBufCodecs.BOOL.map(ShoveKey::new, ShoveKey::down).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(ShoveKey p, IPayloadContext context) {
            context.enqueueWork(() -> Shove.key((ServerPlayer) context.player(), p.down()));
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

    /** Server to client: how much of the health you lost can still be won back, and for how many ticks. */
    public record Loose(float amount, int ticks) implements CustomPacketPayload {
        public static final Type<Loose> TYPE = new Type<>(Feedback.id("cast_loose"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Loose> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, Loose::amount, ByteBufCodecs.VAR_INT, Loose::ticks, Loose::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Loose p, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.hud.LooseHud.loose(p.amount(), p.ticks()));
        }
    }

    /** Server to client: Not Today holds you up for {@code ticks} more (0: over), until your health reaches {@code need}. */
    public record Stand(int ticks, float need) implements CustomPacketPayload {
        public static final Type<Stand> TYPE = new Type<>(Feedback.id("cast_stand"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Stand> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Stand::ticks, ByteBufCodecs.FLOAT, Stand::need, Stand::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Stand p, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.hud.LooseHud.stand(p.ticks(), p.need()));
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

    /** Server to client: ease the view toward this yaw and pitch (a cast that turns the player, like Mark and Fire's sweep). */
    public record Turn(float yaw, float pitch) implements CustomPacketPayload {
        public static final Type<Turn> TYPE = new Type<>(Feedback.id("cast_turn"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Turn> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, Turn::yaw, ByteBufCodecs.FLOAT, Turn::pitch, Turn::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        /** Only ever runs on the client; the work is in {@code client/}. */
        public static void handle(Turn p, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.ClientPayloads.turn(p.yaw(), p.pitch()));
        }
    }


    /** Client to server: a Mark and fire pick (0 target left, 1 target right, 2 part up, 3 part down, 4 queue a shot). */
    public record MarkInput(int action) implements CustomPacketPayload {
        public static final Type<MarkInput> TYPE = new Type<>(Feedback.id("mark_input"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MarkInput> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(MarkInput::new, MarkInput::action).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(MarkInput p, IPayloadContext context) {
            context.enqueueWork(() -> MarkAndFire.input((ServerPlayer) context.player(), p.action()));
        }
    }

    /**
     * Server to client: the volley being laid. {@code cands} are the creatures that can be picked, {@code sel} the one picked,
     * {@code part} its part (-1 whole body, 0 head, 1 chest, 2 legs, 3 feet), {@code chances} its hit chance per part
     * (whole body alone, or head to feet when parts may be picked), {@code queue} the shots laid as {@code id << 3 | part + 1}.
     * An inactive state ends the overlay.
     */
    public record MarkState(boolean on, int sel, int part, java.util.List<Integer> cands, java.util.List<Float> chances,
                            java.util.List<Integer> queue, int max, int left) implements CustomPacketPayload {
        public static final Type<MarkState> TYPE = new Type<>(Feedback.id("mark_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MarkState> STREAM_CODEC = StreamCodec.of(
                (b, m) -> {
                    b.writeBoolean(m.on);
                    b.writeVarInt(m.sel + 1);
                    b.writeVarInt(m.part + 1);
                    b.writeVarInt(m.cands.size());
                    m.cands.forEach(b::writeVarInt);
                    b.writeVarInt(m.chances.size());
                    m.chances.forEach(b::writeFloat);
                    b.writeVarInt(m.queue.size());
                    m.queue.forEach(b::writeVarInt);
                    b.writeVarInt(m.max);
                    b.writeVarInt(m.left);
                },
                b -> {
                    boolean on = b.readBoolean();
                    int sel = b.readVarInt() - 1, part = b.readVarInt() - 1;
                    var cands = new java.util.ArrayList<Integer>();
                    for (int n = b.readVarInt(); n > 0; n--)
                        cands.add(b.readVarInt());
                    var chances = new java.util.ArrayList<Float>();
                    for (int n = b.readVarInt(); n > 0; n--)
                        chances.add(b.readFloat());
                    var queue = new java.util.ArrayList<Integer>();
                    for (int n = b.readVarInt(); n > 0; n--)
                        queue.add(b.readVarInt());
                    return new MarkState(on, sel, part, cands, chances, queue, b.readVarInt(), b.readVarInt());
                });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        /** Only ever runs on the client; the work is in {@code client/}. */
        public static void handle(MarkState p, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.hud.MarkHud.take(p));
        }
    }
}

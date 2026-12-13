// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.ControlTuning;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: the Terminal's editor (zepto) writes {@code text} to {@code path}. Answered with a {@link Saved}. Only honoured while
 * that player has that Computer's desktop open; the shell's filesystem checks everything again (limits, a read-only medium, a file open in
 * the Editor).
 */
public record ComputerEditPayload(BlockPos pos, String path, String text) implements CustomPacketPayload {

    public static final Type<ComputerEditPayload> TYPE = new Type<>(Feedback.id("computer_edit"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ComputerEditPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ComputerEditPayload::pos,
            ByteBufCodecs.stringUtf8(256), ComputerEditPayload::path,
            ByteBufCodecs.stringUtf8(ControlTuning.FILE_TEXT_MAX * 4), ComputerEditPayload::text,
            ComputerEditPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ComputerEditPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof ComputerMenu menu)
                    || !menu.getPos().equals(payload.pos()) || menu.getComputer() == null)
                return;
            String failure = menu.getComputer().stashSave(payload.path(), payload.text());
            PacketDistributor.sendToPlayer(player, new Saved(payload.path(), failure));
        });
    }

    /** Server -> client: the file a {@code edit} named, with its text; {@code writable} is false for a file the shell may not change now. */
    public record Open(String path, String text, boolean writable) implements CustomPacketPayload {

        public static final Type<Open> TYPE = new Type<>(Feedback.id("computer_edit_open"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Open> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(256), Open::path,
                ByteBufCodecs.stringUtf8(ControlTuning.FILE_TEXT_MAX * 4), Open::text,
                ByteBufCodecs.BOOL, Open::writable,
                Open::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Open open, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.desktop.ComputerScreen.editOpened(open.path(), open.text(), open.writable()));
        }
    }

    /** Server -> client: a write came to nothing ({@code failure} is the message) or went through (empty). */
    public record Saved(String path, String failure) implements CustomPacketPayload {

        public static final Type<Saved> TYPE = new Type<>(Feedback.id("computer_edit_saved"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Saved> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(256), Saved::path,
                ByteBufCodecs.stringUtf8(512), Saved::failure,
                Saved::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Saved saved, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.desktop.ComputerScreen.editSaved(saved.failure()));
        }
    }
}

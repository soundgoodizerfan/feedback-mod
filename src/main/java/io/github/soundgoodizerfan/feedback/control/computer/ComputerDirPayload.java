// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import java.util.List;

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

/** Client -> server: what is in the folder {@code path} of the stash filesystem; answered with a {@link Listing} for the Desktop's file manager. */
public record ComputerDirPayload(BlockPos pos, String path) implements CustomPacketPayload {

    public static final Type<ComputerDirPayload> TYPE = new Type<>(Feedback.id("computer_dir"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ComputerDirPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ComputerDirPayload::pos,
            ByteBufCodecs.stringUtf8(ControlTuning.STASH_LINE_MAX * 4), ComputerDirPayload::path,
            ComputerDirPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ComputerDirPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof ComputerMenu menu)
                    || !menu.getPos().equals(payload.pos()) || menu.getComputer() == null)
                return;
            var entries = menu.getComputer().stashList(payload.path());
            PacketDistributor.sendToPlayer(player, new Listing(entries.path(), entries.rows()));
        });
    }

    /** Server -> client: the folder's rows, each the type letter of {@code StashFs.Stat} followed by the name; an empty path when it could not be read. */
    public record Listing(String path, List<String> rows) implements CustomPacketPayload {

        public static final Type<Listing> TYPE = new Type<>(Feedback.id("computer_dir_listing"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Listing> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(ControlTuning.STASH_LINE_MAX * 4), Listing::path,
                ByteBufCodecs.stringUtf8(ControlTuning.FILE_NAME_MAX * 4 + 8).apply(ByteBufCodecs.list(ControlTuning.STASH_GLOB_MAX)), Listing::rows,
                Listing::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Listing listing, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.desktop.ComputerScreen.dirListed(listing.path(), listing.rows()));
        }
    }
}

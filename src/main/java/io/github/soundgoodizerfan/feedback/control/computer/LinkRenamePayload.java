// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.data.DataLinkStore;
import io.github.soundgoodizerfan.feedback.control.data.DataNodeRef;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: the Links window renamed one of this Computer's links (what its program calls the device, Feedtape spec §12).
 * A blank name gives back the made one. Only honoured while the player has that Computer's desktop open, for a node it links to.
 */
public record LinkRenamePayload(BlockPos pos, DataNodeRef node, String name) implements CustomPacketPayload {

    public static final int NAME_MAX = 24;

    public static final Type<LinkRenamePayload> TYPE = new Type<>(Feedback.id("link_rename"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LinkRenamePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LinkRenamePayload::pos,
            DataNodeRef.STREAM_CODEC.cast(), LinkRenamePayload::node,
            ByteBufCodecs.stringUtf8(NAME_MAX), LinkRenamePayload::name,
            LinkRenamePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Whether a name is one a program can write: a letter or underscore, then letters, digits and underscores. */
    public static boolean valid(String name) {
        return name.isEmpty() || name.matches("[A-Za-z_][A-Za-z0-9_]*") && !io.github.soundgoodizerfan.feedback.control.feedtape.Lexer.keyword(name);
    }

    public static void handle(LinkRenamePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player().containerMenu instanceof ComputerMenu menu) || !menu.getPos().equals(payload.pos()) || menu.getComputer() == null)
                return;
            ComputerBlockEntity computer = menu.getComputer();
            String name = payload.name().strip();
            if (valid(name) && computer.getNodeLinks().contains(payload.node()) && computer.getLevel() instanceof ServerLevel level)
                DataLinkStore.rename(level, computer.getNodeRef(), payload.node(), name);
        });
    }
}

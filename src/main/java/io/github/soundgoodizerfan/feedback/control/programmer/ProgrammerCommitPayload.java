// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.programmer;


import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: the edited program text (and the node view's card positions) from a Programmer screen, replacing the Programmer's working copy in one go; sent on
 * Print and on close. {@code print} writes the medium straight after, so Print never races a separate commit.
 */
public record ProgrammerCommitPayload(BlockPos pos, String source, String layout, boolean print) implements CustomPacketPayload {

    public static final Type<ProgrammerCommitPayload> TYPE = new Type<>(Feedback.id("programmer_commit"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ProgrammerCommitPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, ProgrammerCommitPayload::pos,
                    ByteBufCodecs.stringUtf8(io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX), ProgrammerCommitPayload::source,
                    ByteBufCodecs.stringUtf8(io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX * 2), ProgrammerCommitPayload::layout,
                    ByteBufCodecs.BOOL, ProgrammerCommitPayload::print,
                    ProgrammerCommitPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ProgrammerCommitPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Menu check first: an arbitrary pos from the client must never reach getBlockEntity,
            // which would load that chunk.
            if (context.player().containerMenu instanceof ProgrammerAccess menu && menu.getPos().equals(payload.pos())
                    && menu.getProgrammer() != null)
                menu.getProgrammer().commit(payload.source(), payload.layout(), payload.print(), context.player());
        });
    }
}

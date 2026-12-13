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

/**
 * Client -> server: something typed in the Terminal. {@code RUN} a stash line, {@code COMPLETE} a tab press on a half-typed line (answered
 * with a {@link Completed}), {@code OPEN} the Terminal opened (the rc files run), {@code STOP} a followed command ends. Only honoured while
 * that player has that Computer's desktop open; the shell checks everything again.
 */
public record ComputerStashPayload(BlockPos pos, int op, String text) implements CustomPacketPayload {

    public static final int RUN = 0, COMPLETE = 1, OPEN = 2, STOP = 3;

    public static final Type<ComputerStashPayload> TYPE = new Type<>(Feedback.id("computer_stash"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ComputerStashPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ComputerStashPayload::pos,
            ByteBufCodecs.VAR_INT, ComputerStashPayload::op,
            ByteBufCodecs.stringUtf8(ControlTuning.STASH_LINE_MAX * 4), ComputerStashPayload::text,
            ComputerStashPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ComputerStashPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof ComputerMenu menu)
                    || !menu.getPos().equals(payload.pos()) || menu.getComputer() == null)
                return;
            ComputerBlockEntity computer = menu.getComputer();
            switch (payload.op()) {
                case RUN -> {
                    String t = payload.text().strip();
                    int sp = t.indexOf(' ');
                    String word = sp < 0 ? t : t.substring(0, sp);
                    if (word.equals("edit") || word.equals("zepto") || (word.equals("viz") || word.equals("edmac")) && computer.holdsApp(word))
                        computer.stashEdit(player, sp < 0 ? "" : t.substring(sp + 1).strip());
                    else
                        computer.stashLine(player, payload.text());
                }
                case COMPLETE -> {
                    var done = computer.stashComplete(payload.text());
                    PacketDistributor.sendToPlayer(player, new Completed(done.line(), done.options()));
                }
                case OPEN -> computer.stashOpen();
                case STOP -> computer.stashStop();
                default -> { }
            }
        });
    }

    /** Server -> client: the line after a tab press, and the choices left when it did not settle on one. */
    public record Completed(String line, List<String> options) implements CustomPacketPayload {

        public static final Type<Completed> TYPE = new Type<>(Feedback.id("computer_stash_completed"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Completed> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(ControlTuning.STASH_LINE_MAX * 4), Completed::line,
                ByteBufCodecs.stringUtf8(ControlTuning.FILE_NAME_MAX * 4 + 8).apply(ByteBufCodecs.list(ControlTuning.STASH_GLOB_MAX)), Completed::options,
                Completed::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(Completed done, IPayloadContext context) {
            context.enqueueWork(() -> io.github.soundgoodizerfan.feedback.client.desktop.ComputerScreen.stashCompleted(done.line(), done.options()));
        }
    }
}

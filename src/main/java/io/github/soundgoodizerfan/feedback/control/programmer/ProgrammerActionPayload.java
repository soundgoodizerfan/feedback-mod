// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.programmer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: two things the Programmer screen asks that are not an edit. {@link #ERASE} wipes a printed card of a soft medium
 * (a Floppy Disk or USB Drive) back into the working copy so it can be authored again and printed over. {@link #SAVE_FUNCTION}
 * writes the program's text onto a blank Function Card in the player's hand (a Library Rack then offers its functions).
 */
public record ProgrammerActionPayload(BlockPos pos, int action, String source) implements CustomPacketPayload {

    public static final int ERASE = 0, SAVE_FUNCTION = 1;

    public static final Type<ProgrammerActionPayload> TYPE = new Type<>(Feedback.id("programmer_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ProgrammerActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ProgrammerActionPayload::pos,
            ByteBufCodecs.VAR_INT, ProgrammerActionPayload::action,
            ByteBufCodecs.stringUtf8(io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX), ProgrammerActionPayload::source,
            ProgrammerActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ProgrammerActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player().containerMenu instanceof ProgrammerAccess menu) || !menu.getPos().equals(payload.pos()))
                return;
            var player = context.player();
            if (payload.action() == ERASE) {
                if (menu.getProgrammer() != null)
                    menu.getProgrammer().erase(player);
            } else if (payload.action() == SAVE_FUNCTION) {
                if (payload.source().isBlank() || !io.github.soundgoodizerfan.feedback.control.feedtape.Compiler.compile(payload.source(), io.github.soundgoodizerfan.feedback.control.feedtape.Compiler.Limits.NONE).runnable()) {
                    io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.function_bad"));
                    return;
                }
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack held = player.getItemInHand(hand);
                    if (held.is(FItems.FUNCTION_CARD.get())
                            && held.getOrDefault(FDataComponents.PROGRAM.get(), "").isEmpty()) {
                        held.set(FDataComponents.PROGRAM.get(), payload.source());
                        io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.function_saved"));
                        return;
                    }
                }
                io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("feedback.programmer.function_no_card"));
            }
        });
    }
}

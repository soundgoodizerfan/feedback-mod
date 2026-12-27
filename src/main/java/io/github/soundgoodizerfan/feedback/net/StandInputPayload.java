// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.potion.BrewingStandMenu;
import io.github.soundgoodizerfan.feedback.potion.BrewingStandBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * What the player is doing at the brewing stand: stirring at this pace (0 to 100) and and whether they chose to cook where the marker is or tip the pot out, pour a ladle over it. Sent a few
 * times a second while the screen is open; the stand is live, so the server applies it as it comes and answers with the map ({@link StandStatePayload}).
 * Only a pace and a choice cross: the marker, the heat and the grade are the server's.
 */
public record StandInputPayload(BlockPos pos, int stir, int action) implements CustomPacketPayload {

    /** What the player chose besides stirring: 0 nothing, work the bellows (cooks only on an effect), tip the pot out, pour a ladle over it, bottle whatever it is (a dud off an effect). */
    public static final int COOK = 1, TIP = 2, LADLE = 3, BOTTLE = 4;

    public static final Type<StandInputPayload> TYPE = new Type<>(Feedback.id("stand_input"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StandInputPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, StandInputPayload::pos,
            ByteBufCodecs.VAR_INT, StandInputPayload::stir,
            ByteBufCodecs.VAR_INT, StandInputPayload::action,
            StandInputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StandInputPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof BrewingStandMenu menu)
                    || !menu.pos().equals(payload.pos()) || !(player.level().getBlockEntity(payload.pos()) instanceof BrewingStandBlockEntity stand))
                return;
            stand.stir(player, Math.max(0, Math.min(100, payload.stir())) / 100f);
            String message = switch (payload.action()) {
                case COOK -> stand.bellows(player);
                case BOTTLE -> stand.brew(player);
                case LADLE -> stand.ladle(player);
                case TIP -> {
                    stand.empty();
                    yield null;
                }
                default -> null;
            };
            if (message != null)
                AimPayloads.screen(player, Component.translatable(message));
            PacketDistributor.sendToPlayer(player, stand.state(player));
        });
    }
}

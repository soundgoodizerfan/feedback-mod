// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.vice.ViceBlockEntity;
import io.github.soundgoodizerfan.feedback.process.DieCutting;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The family picked on the vice's screen: the die-stock ingot clamped in that vice is marked to be hand-cut into that family's die. */
public record DieCutPickPayload(BlockPos pos, String family) implements CustomPacketPayload {

    public static final Type<DieCutPickPayload> TYPE = new Type<>(Feedback.id("die_cut_pick"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DieCutPickPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DieCutPickPayload::pos,
            ByteBufCodecs.STRING_UTF8, DieCutPickPayload::family,
            DieCutPickPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DieCutPickPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.distanceToSqr(payload.pos().getCenter()) > 64
                    || !(player.level().getBlockEntity(payload.pos()) instanceof ViceBlockEntity vice))
                return;
            ItemStack piece = vice.getWorkpiece();
            if (!DieCutting.stock(piece, player.level()) || !DieCutting.family(payload.family()))
                return;
            ItemStack marked = piece.copy();
            marked.set(FDataComponents.DIE_CUT.get(), payload.family());
            // a half-filed blank restarts: the cut it had was another shape's
            marked.remove(FDataComponents.WORK.get());
            marked.remove(FDataComponents.WORK_REQUIRED.get());
            marked.remove(FDataComponents.WORK_OPERATION.get());
            vice.setWorkpiece(marked);
        });
    }
}

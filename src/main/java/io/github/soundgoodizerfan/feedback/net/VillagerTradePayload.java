// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.village.VillageEconomy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks to open Feedback's counter on a villager the player is standing beside, from a screen another mod owns (a button in its interaction screen). */
public record VillagerTradePayload(int entityId) implements CustomPacketPayload {

    public static final Type<VillagerTradePayload> TYPE = new Type<>(Feedback.id("villager_trade"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VillagerTradePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VillagerTradePayload::entityId, VillagerTradePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VillagerTradePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer p) || !(p.level().getEntity(payload.entityId()) instanceof AbstractVillager m)
                    || !m.isAlive() || m.isSleeping() || p.distanceToSqr(m) > 36 || VillageEconomy.noCounter(m))
                return;
            if (m.isTrading() && m.getTradingPlayer() != p)
                return;
            Feedback.LOGGER.debug("village: counter opened by button on {}", m.getType());
            VillageEconomy.open(p, m);
        });
    }
}

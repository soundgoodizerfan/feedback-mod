// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.village.VillageEconomy;
import io.github.soundgoodizerfan.feedback.village.VillagerMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A press on the villager screen: deliver an order ({@link #DELIVER}) buy a good ({@link #BUY}), or sell to a day's want ({@link #SELL}) or an emerald-paying offer ({@link #TRADE}), by index plus a key naming what was meant (the order's type hash, the good's table index), so a list that shifted meanwhile is refused. */
public record VillagerActionPayload(int containerId, int action, int index, int key) implements CustomPacketPayload {

    public static final int DELIVER = 0, BUY = 1, SELL = 2, HINT = 3, TRADE = 4;

    public static final Type<VillagerActionPayload> TYPE = new Type<>(Feedback.id("villager_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VillagerActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VillagerActionPayload::containerId,
            ByteBufCodecs.VAR_INT, VillagerActionPayload::action,
            ByteBufCodecs.VAR_INT, VillagerActionPayload::index,
            ByteBufCodecs.INT, VillagerActionPayload::key,
            VillagerActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VillagerActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof VillagerMenu menu)
                    || menu.containerId != payload.containerId())
                return;
            if (payload.action() == DELIVER)
                VillageEconomy.deliver(player, menu, payload.index(), payload.key());
            else if (payload.action() == SELL)
                VillageEconomy.sell(player, menu, payload.index(), payload.key());
            else if (payload.action() == TRADE)
                VillageEconomy.trade(player, menu, payload.index());
            else if (payload.action() == HINT)
                VillageEconomy.hint(player, menu, payload.index(), payload.key());
            else if (payload.action() == BUY)
                VillageEconomy.buy(player, menu, payload.index(), payload.key());
        });
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The skill screen's buy button. It asks for {@code level} of a style, so a second click before the first is answered buys nothing more; the server checks that it is the next one, the cap and the cost ({@link Skills#buy}). */
public record SkillBuyPayload(String style, int level) implements CustomPacketPayload {

    public static final Type<SkillBuyPayload> TYPE = new Type<>(Feedback.id("skill_buy"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SkillBuyPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SkillBuyPayload::style, ByteBufCodecs.VAR_INT, SkillBuyPayload::level, SkillBuyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SkillBuyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Skills.buy((ServerPlayer) context.player(), payload.style(), payload.level()));
    }
}

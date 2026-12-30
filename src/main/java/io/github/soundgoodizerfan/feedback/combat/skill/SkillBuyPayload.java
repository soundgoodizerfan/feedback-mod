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

/** The skill screen's buy button. It asks for the next level of a style; the server checks the cap and the cost ({@link Skills#buy}). */
public record SkillBuyPayload(String style) implements CustomPacketPayload {

    public static final Type<SkillBuyPayload> TYPE = new Type<>(Feedback.id("skill_buy"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SkillBuyPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SkillBuyPayload::style, SkillBuyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SkillBuyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Skills.buy((ServerPlayer) context.player(), payload.style()));
    }
}

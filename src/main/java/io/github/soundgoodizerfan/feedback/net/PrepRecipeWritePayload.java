// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepRecipe;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The Prep Table's Recipe tab's Write: the recorded steps as the player left them (which, in what order, with what material), and a name. */
public record PrepRecipeWritePayload(List<PrepRecipe.Edit> edits, String title) implements CustomPacketPayload {

    public static final Type<PrepRecipeWritePayload> TYPE = new Type<>(Feedback.id("prep_recipe_write"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PrepRecipeWritePayload> STREAM_CODEC = StreamCodec.composite(
            PrepRecipe.Edit.STREAM_CODEC.apply(ByteBufCodecs.list(PrepRecipe.MAX_STEPS)), PrepRecipeWritePayload::edits,
            ByteBufCodecs.stringUtf8(BlueprintCredit.MAX_TITLE * 4), PrepRecipeWritePayload::title,
            PrepRecipeWritePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PrepRecipeWritePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof PartBenchMenu bench)
                bench.writeRecipe(payload.edits(), payload.title(), context.player());
        });
    }
}

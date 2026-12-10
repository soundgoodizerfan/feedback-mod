// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.net;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableMenu;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The Blueprint Table screen's Print (also the Prep Table's Blueprint tab's): the design drawn, and the drafts pinned beside it. */
public record ModularBlueprintPayload(GearBuild design, java.util.List<GearBuild> variants, String title) implements CustomPacketPayload {

    /** Untitled, as the Prep Table's Blueprint tab prints. */
    public ModularBlueprintPayload(GearBuild design, java.util.List<GearBuild> variants) {
        this(design, variants, "");
    }

    public static final Type<ModularBlueprintPayload> TYPE = new Type<>(Feedback.id("modular_blueprint"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ModularBlueprintPayload> STREAM_CODEC =
            StreamCodec.composite(GearBuild.STREAM_CODEC, ModularBlueprintPayload::design,
                    GearBuild.STREAM_CODEC.apply(net.minecraft.network.codec.ByteBufCodecs.list(BlueprintTableMenu.MAX_VARIANTS)), ModularBlueprintPayload::variants,
                    net.minecraft.network.codec.ByteBufCodecs.stringUtf8(io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit.MAX_TITLE * 4), ModularBlueprintPayload::title,
                    ModularBlueprintPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ModularBlueprintPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof BlueprintTableMenu menu)
                menu.print(payload.design(), payload.variants(), payload.title(), context.player());
            else if (context.player().containerMenu instanceof io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu bench)
                bench.printBlueprint(payload.design(), payload.variants(), payload.title(), context.player());
        });
    }
}

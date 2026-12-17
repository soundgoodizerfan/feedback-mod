// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.guide;

import java.util.function.Supplier;

import guideme.Guide;
import guideme.GuideItemSettings;
import guideme.GuidesCommon;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.mojang.serialization.Codec;

/**
 * The Unified Theory: the in-game guide, a GuideME guide whose pages are wiki/ turned into markdown at build time
 * (scripts/guide_export.py). A player is given the item once on first world entry.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class UnifiedTheory {

    public static final ResourceLocation GUIDE_ID = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "unified_theory");
    /** Folder under {@code assets/feedback/} the generated pages are written to. */
    public static final String FOLDER = "unified_theory";

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Feedback.MOD_ID);

    /** Set once the player has been handed the item; kept on death, so a lost copy is crafted, not re-granted. */
    private static final Supplier<AttachmentType<Boolean>> GIVEN = ATTACHMENTS.register("unified_theory_given",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    private UnifiedTheory() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        var builder = Guide.builder(GUIDE_ID)
                .folder(FOLDER)
                .defaultNamespace(Feedback.MOD_ID)
                .startPage(ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "home.md"))
                .itemSettings(new GuideItemSettings(java.util.Optional.of(Component.translatable("item.feedback.unified_theory")),
                        java.util.List.of(), java.util.Optional.empty()));
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient())
            io.github.soundgoodizerfan.feedback.client.guide.ClientGuide.configure(builder);
        builder.build();
    }

    /** Opens the guide at its start page for this player (GuideME sends it to the client when called on the server). */
    public static void open(Player player) {
        GuidesCommon.openGuide(player, GUIDE_ID);
    }

    @SubscribeEvent
    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getData(GIVEN))
            return;
        player.setData(GIVEN, true);
        ItemStack book = new ItemStack(FItems.UNIFIED_THEORY.get());
        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, book);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;

/**
 * Other mods' campfires built on the vanilla campfire block, run as Feedback campfires: they keep their block and look. Which ones is the
 * block tag {@code feedback:foreign_campfires}; {@code mixin/CampfireTakeoverMixin} does the swap.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ForeignCampfires {

    public static final TagKey<Block> TAG = TagKey.create(Registries.BLOCK, Feedback.id("foreign_campfires"));
    /** The blocks the campfire entity type must accept; tags are not loaded when types are. */
    private static final ResourceLocation[] KNOWN = {ResourceLocation.fromNamespaceAndPath("occultism", "spirit_campfire")};

    private ForeignCampfires() {
    }

    @SubscribeEvent
    public static void addBlocks(BlockEntityTypeAddBlocksEvent event) {
        for (ResourceLocation id : KNOWN)
            BuiltInRegistries.BLOCK.getOptional(id).ifPresent(block -> event.modify(FBlockEntities.CAMPFIRE.get(), block));
    }
}

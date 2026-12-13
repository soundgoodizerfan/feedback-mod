// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FluidBuckets;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;

/**
 * Every fluid bucket shares one model, {@code item/fluid_bucket}: NeoForge's dynamic fluid container, which tints the bucket
 * with the fluid it holds. The buckets are made for whatever fluids exist, so there is no model file per bucket: the shared
 * baked model is put under each bucket's own inventory key.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FluidBucketModels {

    private static final ModelResourceLocation TEMPLATE = ModelResourceLocation.standalone(Feedback.id("item/fluid_bucket"));

    private FluidBucketModels() {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        event.register(TEMPLATE);
    }

    /** The fluid layer is grey until tinted; NeoForge's own handler does it for its buckets only. */
    @SubscribeEvent
    public static void tint(RegisterColorHandlersEvent.Item event) {
        event.register(new DynamicFluidContainerModel.Colors(), FluidBuckets.all().toArray(net.minecraft.world.level.ItemLike[]::new));
    }

    @SubscribeEvent
    public static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        var template = models.get(TEMPLATE);
        if (template == null)
            return;
        for (var bucket : FluidBuckets.all())
            models.put(ModelResourceLocation.inventory(BuiltInRegistries.ITEM.getKey(bucket)), template);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client only: how the Iron's ghoul looks. */
final class IronsEntitiesClient {

    private IronsEntitiesClient() {
    }

    private static final ResourceLocation GHOUL = Feedback.id("textures/entity/ghoul.png");

    static void register(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(IronsEntities.GHOUL.get(),
                context -> new ZombieRenderer(context) {
                    @Override
                    public ResourceLocation getTextureLocation(Zombie entity) {
                        return GHOUL;
                    }
                }));
    }
}

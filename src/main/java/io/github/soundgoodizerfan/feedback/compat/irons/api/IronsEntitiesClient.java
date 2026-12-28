// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.HostLook;
import io.redspace.ironsspellbooks.item.armor.IDisableJacket;

import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client only: how the Iron's ghoul looks, and which of its robes hide the skin's outer layer when a converted piece keeps their look. */
final class IronsEntitiesClient {

    private IronsEntitiesClient() {
    }

    private static final ResourceLocation GHOUL = Feedback.id("textures/entity/ghoul.png");

    static void register(IEventBus modBus) {
        HostLook.hidesSkin = (look, slot) -> look.getItem() instanceof IDisableJacket robe && robe.disableForSlot(slot);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(IronsEntities.GHOUL.get(),
                context -> new ZombieRenderer(context) {
                    @Override
                    public ResourceLocation getTextureLocation(Zombie entity) {
                        return GHOUL;
                    }
                }));
    }
}

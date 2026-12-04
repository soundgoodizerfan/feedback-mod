// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import com.Polarice3.Goety.client.render.ZombieServantRenderer;
import com.Polarice3.Goety.common.entities.ally.undead.zombie.ZombieServant;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client only: how Goety's ghoul and the super mutant look. */
final class GoetyEntitiesClient {

    private GoetyEntitiesClient() {
    }

    private static final ResourceLocation GHOUL = Feedback.id("textures/entity/ghoul.png"),
            MUTANT = Feedback.id("textures/entity/super_mutant.png");

    static void register(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> event.registerLayerDefinition(SuperMutantModel.LAYER,
                SuperMutantModel::layer));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(GoetyEntities.GHOUL.get(), context -> new ZombieServantRenderer(context) {
                @Override
                public ResourceLocation getTextureLocation(ZombieServant entity) {
                    return GHOUL;
                }
            });
            event.registerEntityRenderer(GoetyEntities.SUPER_MUTANT.get(), Mutant::new);
        });
    }

    /** Its own shape, flat on its back while it is down. */
    private static final class Mutant extends MobRenderer<SuperMutant, SuperMutantModel> {

        Mutant(EntityRendererProvider.Context context) {
            super(context, new SuperMutantModel(context.bakeLayer(SuperMutantModel.LAYER)), 1.2f);
        }

        @Override
        protected void scale(SuperMutant mutant, PoseStack pose, float partialTick) {
            pose.scale(1.1f, 1.1f, 1.1f);
        }

        @Override
        protected void setupRotations(SuperMutant mutant, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
            super.setupRotations(mutant, pose, bob, yBodyRot, partialTick, scale);
            if (mutant.isDowned()) {
                pose.translate(0, 0.55, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
            }
        }

        @Override
        public ResourceLocation getTextureLocation(SuperMutant mutant) {
            return MUTANT;
        }
    }
}

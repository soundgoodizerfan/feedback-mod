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
import net.minecraft.util.Mth;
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
            // Newly grown, it swells to its size, shuddering.
            float grown = Math.min(1f, mutant.born(partialTick) / (SuperMutant.BIRTH_TICKS - SuperMutant.ROAR_TICKS));
            float size = 1.1f * (0.62f + 0.38f * grown);
            float shudder = grown < 1f ? 1f + Mth.sin((mutant.tickCount + partialTick) * 2.4f) * 0.04f * (1 - grown) : 1f;
            pose.scale(size * shudder, size / shudder, size * shudder);
        }

        @Override
        protected void setupRotations(SuperMutant mutant, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
            super.setupRotations(mutant, pose, bob, yBodyRot, partialTick, scale);
            float flat = SuperMutantModel.topple(mutant.fallen(partialTick));
            if (flat > 0) {
                pose.translate(0, 0.55 * flat, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-90 * flat));
            }
        }

        @Override
        public ResourceLocation getTextureLocation(SuperMutant mutant) {
            return MUTANT;
        }
    }
}

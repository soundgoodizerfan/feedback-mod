// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.combat.cast.EmptyCoat;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** A cloak standing by itself: the worn cloak, hung on a body that is not drawn. */
public class EmptyCoatRenderer extends EntityRenderer<EmptyCoat> {

    private final HumanoidModel<EmptyCoat> body;

    public EmptyCoatRenderer(EntityRendererProvider.Context context) {
        super(context);
        body = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER));
        body.young = false;
    }

    @Override
    public void render(EmptyCoat entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        GearBuild build = ModularStacks.build(entity.cloak());
        GearType type = build == null ? null : GearData.known().types().get(build.type());
        if (type != null && CurioGeo.draws(build.type())) {
            pose.pushPose();
            // as LivingEntityRenderer sets up a body
            pose.mulPose(Axis.YP.rotationDegrees(180f - entity.getYRot()));
            pose.scale(-0.9375f, -0.9375f, 0.9375f);
            pose.translate(0f, -1.501f, 0f);
            CurioGeo.render(build, type, entity, body, pose, buffers, light, partial, true);
            pose.popPose();
        }
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(EmptyCoat entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}

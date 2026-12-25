// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.soundgoodizerfan.feedback.machine.solar.SolarMirrorBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.solar.SunField;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** The plate on a solar mirror's mount, turned half-way between the sun and its target, as a mirror must stand; flat when unaimed or turned away. */
public class SolarMirrorRenderer implements BlockEntityRenderer<SolarMirrorBlockEntity> {

    private final ItemRenderer itemRenderer;

    public SolarMirrorRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(SolarMirrorBlockEntity mirror, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (mirror.plate().isEmpty() || mirror.getLevel() == null)
            return;
        Vec3 normal = new Vec3(0, 1, 0);
        if (mirror.isEngaged() && mirror.aim() != null) {
            Vec3 sun = SunField.sunward(mirror.getLevel(), partialTick);
            Vec3 half = sun.y > 0 ? sun.add(mirror.aim()) : mirror.aim();
            // Light sent straight away from the sun has no half-way; the plate then stands to the target.
            normal = half.lengthSqr() < 1e-4 ? mirror.aim() : half.normalize();
        }
        pose.pushPose();
        pose.translate(0.5, SolarMirrorBlockEntity.PLATE_Y, 0.5);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), normal.toVector3f()));
        itemRenderer.renderStatic(mirror.plate(), ItemDisplayContext.FIXED, light, overlay, pose, buffers, mirror.getLevel(), 0);
        pose.popPose();
    }
}

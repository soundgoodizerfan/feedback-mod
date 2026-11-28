// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.soundgoodizerfan.feedback.combat.tether.SheaveBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/** Draws the two legs of a hoist rope hanging from a sheave, each from the wheel's side down to its free end. */
public class HoistRenderer implements BlockEntityRenderer<SheaveBlockEntity> {

    public HoistRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SheaveBlockEntity sheave, float partial, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (sheave.rope() <= 0f)
            return;
        for (int leg = 0; leg < 2; leg++) {
            float x = (float) (0.5 + (leg == 0 ? -SheaveBlockEntity.LEG_OFFSET : SheaveBlockEntity.LEG_OFFSET));
            float length = leg == 0 ? sheave.drop() : sheave.rope() - sheave.drop();
            pose.pushPose();
            pose.translate(x, 0.5, 0.5);
            TetherRopes.strip(buffer.getBuffer(RenderType.lineStrip()), pose.last(), 0f, -length, 0f, 0f);
            pose.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(SheaveBlockEntity sheave) {
        return sheave.legBounds();
    }

    @Override
    public boolean shouldRenderOffScreen(SheaveBlockEntity sheave) {
        return true;
    }
}

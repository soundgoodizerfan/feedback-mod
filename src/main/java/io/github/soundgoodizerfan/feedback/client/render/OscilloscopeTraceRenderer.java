// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.machine.ElectricMachineTuning;
import io.github.soundgoodizerfan.feedback.machine.phosphor.OscilloscopeBlock;
import io.github.soundgoodizerfan.feedback.machine.phosphor.OscilloscopeBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;

/**
 * Draws an oscilloscope's row on its own screen: a line of the last samples across the glass of the bezel, oldest at the viewer's left,
 * fading toward the old end by {@link ElectricMachineTuning#SCOPE_TRACE_PERSISTENCE}. The glass is the bezel's north face (model front
 * on north) at x 2 to 12 and y 5 to 9 sixteenths, turned with {@link OscilloscopeBlock#FACING} as the blockstate turns the model.
 */
public class OscilloscopeTraceRenderer implements BlockEntityRenderer<OscilloscopeBlockEntity> {
    private static final float LEFT_X = 12f / 16f;
    private static final float WIDTH = 10f / 16f;
    private static final float BOTTOM_Y = 5f / 16f;
    private static final float HEIGHT = 4f / 16f;
    /** Just proud of the glass, so the line never fights the face for depth. */
    private static final float FRONT_Z = -0.05f / 16f;

    public OscilloscopeTraceRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(OscilloscopeBlockEntity scope, float partial, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        float[] trace = scope.clientTrace();
        int n = trace.length;
        pose.pushPose();
        // Blockstate y rotation is clockwise from above (north 0, east 90); Axis.YP turns counter-clockwise, hence the minus.
        pose.translate(0.5f, 0f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-(scope.getBlockState().getValue(OscilloscopeBlock.FACING).toYRot() + 180f)));
        pose.translate(-0.5f, 0f, -0.5f);
        // Separate segments, not a line strip: a strip shared by two scopes drawn in one batch would join them.
        VertexConsumer lines = buffer.getBuffer(RenderType.lines());
        PoseStack.Pose last = pose.last();
        float step = WIDTH / (n - 1);
        for (int i = 0; i < n - 1; i++) {
            float y0 = BOTTOM_Y + Mth.clamp(trace[i], 0f, 1f) * HEIGHT;
            float y1 = BOTTOM_Y + Mth.clamp(trace[i + 1], 0f, 1f) * HEIGHT;
            float dy = y1 - y0;
            float len = Mth.sqrt(step * step + dy * dy);
            // Seen from the north the viewer's left is +x, so the oldest sample sits at the high-x end; the normal is the segment's
            // direction, which the line shader widens across.
            vertex(lines, last, LEFT_X - i * step, y0, i, n, -step / len, dy / len);
            vertex(lines, last, LEFT_X - (i + 1) * step, y1, i + 1, n, -step / len, dy / len);
        }
        pose.popPose();
    }

    private static void vertex(VertexConsumer lines, PoseStack.Pose last, float x, float y, int i, int n, float nx, float ny) {
        float fade = ElectricMachineTuning.SCOPE_TRACE_PERSISTENCE + (1f - ElectricMachineTuning.SCOPE_TRACE_PERSISTENCE) * (i / (float) (n - 1));
        lines.addVertex(last, x, y, FRONT_Z).setColor(0.55f, 1f, 0.65f, Mth.clamp(fade, 0f, 1f)).setNormal(last, nx, ny, 0f);
    }
}

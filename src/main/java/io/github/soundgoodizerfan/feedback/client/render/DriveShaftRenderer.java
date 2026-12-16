// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.vehicle.driveshaft.DriveJointBlockEntity;
import io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3d;

/** The rod between two drive joints, drawn by the joint that holds it: a square bar of the metal, turning with the joint. */
public class DriveShaftRenderer implements BlockEntityRenderer<DriveJointBlockEntity> {

    private static final double HALF = 0.125;
    private static final ResourceLocation METAL = Feedback.id("textures/block/bronze_sheet.png");

    public DriveShaftRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(DriveJointBlockEntity joint, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        // The joint itself, turning about its shaft with the run (the block is drawn here, not as a static model).
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        com.mojang.math.Axis about = switch (joint.facing().getAxis()) {
            case X -> com.mojang.math.Axis.XP;
            case Y -> com.mojang.math.Axis.YP;
            default -> com.mojang.math.Axis.ZP;
        };
        pose.mulPose(about.rotationDegrees(joint.getVisualAngle(partialTick)));
        pose.translate(-0.5, -0.5, -0.5);
        // renderSingleBlock draws nothing for an animated entity block, so the baked model goes straight to the renderer.
        var blocks = net.minecraft.client.Minecraft.getInstance().getBlockRenderer();
        var model = blocks.getBlockModel(joint.getBlockState());
        var layer = RenderType.entityCutoutNoCull(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
        blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(layer), joint.getBlockState(), model, 1f, 1f, 1f, light, overlay,
                net.neoforged.neoforge.client.model.data.ModelData.EMPTY, layer);
        pose.popPose();
        // A joint hosted in a finespace voxel has its rod drawn by the cell, in the cell's own space.
        if (joint.isFine())
            return;
        Vector3d positive = new Vector3d(Math.abs(joint.facing().getStepX()), Math.abs(joint.facing().getStepY()), Math.abs(joint.facing().getStepZ()));
        draw(joint.end(), HALF, positive, joint.getVisualAngle(partialTick), partialTick, pose, buffers, light, overlay);
    }

    /**
     * The rod {@code end} holds, if it holds one, in the space of the block the end is in (the pose is that block's): a square bar
     * {@code half} across either side of its line, turned by {@code angle} degrees about the end's positive sense {@code positive}.
     * A voxel end of a micro cell draws it at its own scale.
     */
    public static void draw(SpringEnd end, double half, Vector3d positive, double angle, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var metal = DriveJointBlockEntity.rodMetal(end.spring());
        var other = metal == null ? null : end.other();
        if (other == null)
            return;
        // Both ends in this block's own space, through the world: either may be on a body (as the spring's coil is drawn).
        Vector3d from = end.host().anchor(), to = other.host().anchor();
        if (SableCompanion.INSTANCE.getContainingClient(other.host().pos()) instanceof ClientSubLevel body)
            body.renderPose(partialTick).transformPosition(to);
        if (SableCompanion.INSTANCE.getContainingClient(end.host().pos()) instanceof ClientSubLevel body)
            body.renderPose(partialTick).transformPositionInverse(to);
        var at = end.host().pos();
        from.sub(at.getX(), at.getY(), at.getZ());
        to.sub(at.getX(), at.getY(), at.getZ());
        Vector3d axis = new Vector3d(to).sub(from);
        double length = axis.length();
        if (length < 1e-6)
            return;
        axis.div(length);
        // The turn about the rod: with the end's positive sense where that runs along the rod, against it where it runs back.
        double turn = Math.toRadians(angle * (positive.dot(axis) < 0 ? -1 : 1));
        Vector3d u = new Vector3d(Math.abs(axis.y) > 0.9 ? new Vector3d(1, 0, 0) : new Vector3d(0, 1, 0)).cross(axis).normalize();
        Vector3d v = new Vector3d(axis).cross(u).normalize();
        Vector3d a = new Vector3d(u).mul(Math.cos(turn)).fma(Math.sin(turn), v).mul(half);
        Vector3d b = new Vector3d(v).mul(Math.cos(turn)).fma(-Math.sin(turn), u).mul(half);
        int colour = 0xFFFFFF; // the shaft's own sheet, so the rod and a shaft blend
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(METAL));
        // Four sides, alternately dark, so the turn shows.
        Vector3d[] corner = {new Vector3d(a).add(b), new Vector3d(a).sub(b), new Vector3d(a).negate().sub(b), new Vector3d(a).negate().add(b)};
        for (int side = 0; side < 4; side++) {
            Vector3d p = corner[side], q = corner[(side + 1) % 4];
            Vector3d n = new Vector3d(p).add(q).normalize();
            int shade = side % 2 == 0 ? colour : darker(colour);
            vertex(out, pose, new Vector3d(from).add(p), 0.375f, 0, n, shade, light, overlay);
            vertex(out, pose, new Vector3d(from).add(q), 0.625f, 0, n, shade, light, overlay);
            vertex(out, pose, new Vector3d(to).add(q), 0.625f, (float) length, n, shade, light, overlay);
            vertex(out, pose, new Vector3d(to).add(p), 0.375f, (float) length, n, shade, light, overlay);
        }
    }

    private static int darker(int rgb) {
        return (((rgb >> 16 & 0xFF) * 6 / 10) << 16) | (((rgb >> 8 & 0xFF) * 6 / 10) << 8) | ((rgb & 0xFF) * 6 / 10);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, Vector3d p, float s, float t, Vector3d n, int colour, int light, int overlay) {
        out.addVertex(pose.last(), (float) p.x, (float) p.y, (float) p.z).setColor(0xFF000000 | colour).setUv(s, t).setOverlay(overlay)
                .setLight(light).setNormal(pose.last(), (float) n.x, (float) n.y, (float) n.z);
    }

    @Override
    public AABB getRenderBoundingBox(DriveJointBlockEntity joint) {
        return new AABB(joint.getBlockPos()).inflate(12);
    }
}

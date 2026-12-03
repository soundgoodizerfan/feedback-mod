// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.vehicle.spring.SpringEnd;
import io.github.soundgoodizerfan.feedback.vehicle.spring.SpringMountBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3d;

/** The coil between two mounts, drawn by the end that holds the spring: a square wire of the metal wound about the line between them. */
public class SpringRenderer implements BlockEntityRenderer<SpringMountBlockEntity> {

    private static final int COILS = 7, STEPS = COILS * 16;
    private static final double RADIUS = 0.22, WIRE = 0.045;
    private static final ResourceLocation METAL = Feedback.id("textures/block/form/block.png");

    public SpringRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SpringMountBlockEntity mount, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        draw(mount.end(), partialTick, pose, buffers, light, overlay);
    }

    /** Draws the spring {@code end} holds, if it holds one, in the space of the block the end is in (the pose is that block's). */
    public static void draw(SpringEnd end, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var metal = SpringEnd.metalOf(end.spring());
        var far = metal == null ? null : end.other();
        if (far == null)
            return;
        // Both ends in this block's own space, through the world: either may be on a body.
        Vector3d from = end.host().anchor(), to = far.host().anchor();
        if (SableCompanion.INSTANCE.getContainingClient(far.host().pos()) instanceof ClientSubLevel body)
            body.renderPose(partialTick).transformPosition(to);
        if (SableCompanion.INSTANCE.getContainingClient(end.host().pos()) instanceof ClientSubLevel body)
            body.renderPose(partialTick).transformPositionInverse(to);
        var at = end.host().pos();
        from.sub(at.getX(), at.getY(), at.getZ());
        to.sub(at.getX(), at.getY(), at.getZ());
        Vector3d axis = new Vector3d(to).sub(from);
        if (axis.lengthSquared() < 1e-6)
            return;
        Vector3d u = new Vector3d(Math.abs(axis.y) > 0.9 * axis.length() ? new Vector3d(1, 0, 0) : new Vector3d(0, 1, 0));
        u.cross(axis).normalize();
        Vector3d v = new Vector3d(axis).cross(u).normalize();
        int colour = MaterialColors.of(metal);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(METAL));
        Vector3d[] last = ring(from, axis, u, v, 0);
        for (int i = 1; i <= STEPS; i++) {
            Vector3d[] next = ring(from, axis, u, v, (double) i / STEPS);
            for (int side = 0; side < 4; side++) {
                int after = (side + 1) % 4;
                // The face's normal: from the wire's centre line to the middle of this side.
                Vector3d n = new Vector3d(last[side]).add(last[after]).mul(0.5).sub(new Vector3d(last[0]).add(last[2]).mul(0.5)).normalize();
                vertex(out, pose, last[side], 0, 0, n, colour, light, overlay);
                vertex(out, pose, last[after], 0, 0.25f, n, colour, light, overlay);
                vertex(out, pose, next[after], 0.25f, 0.25f, n, colour, light, overlay);
                vertex(out, pose, next[side], 0.25f, 0, n, colour, light, overlay);
            }
            last = next;
        }
    }

    private static void vertex(VertexConsumer out, PoseStack pose, Vector3d p, float s, float t, Vector3d n, int colour, int light, int overlay) {
        out.addVertex(pose.last(), (float) p.x, (float) p.y, (float) p.z).setColor(0xFF000000 | colour).setUv(s, t).setOverlay(overlay)
                .setLight(light).setNormal(pose.last(), (float) n.x, (float) n.y, (float) n.z);
    }

    /** The four corners of the wire's square section, {@code along} the coil from 0 to 1. */
    private static Vector3d[] ring(Vector3d from, Vector3d axis, Vector3d u, Vector3d v, double along) {
        Vector3d centre = point(from, axis, u, v, RADIUS, along);
        Vector3d out = new Vector3d(centre).sub(new Vector3d(from).fma(along, axis)).normalize().mul(WIRE);
        Vector3d up = new Vector3d(axis).normalize().mul(WIRE);
        return new Vector3d[] {new Vector3d(centre).add(out).add(up), new Vector3d(centre).sub(out).add(up),
                new Vector3d(centre).sub(out).sub(up), new Vector3d(centre).add(out).sub(up)};
    }

    private static Vector3d point(Vector3d from, Vector3d axis, Vector3d u, Vector3d v, double radius, double along) {
        double turn = along * COILS * 2 * Math.PI;
        return new Vector3d(from).fma(along, axis).fma(radius * Math.cos(turn), u).fma(radius * Math.sin(turn), v);
    }

    @Override
    public AABB getRenderBoundingBox(SpringMountBlockEntity mount) {
        return new AABB(mount.getBlockPos()).inflate(10);
    }
}

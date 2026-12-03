// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.fitting.mount.InstrumentStore;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import org.joml.Quaternionf;
import org.joml.Vector3d;

/**
 * Draws each mounted instrument as its own item, laid flat on the face that carries it, so the player sees what they left where.
 * Drawn from the client's mirror once a frame, only within {@link #RANGE} blocks; one in a vehicle's plot follows the body's pose.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class InstrumentRenderer {

    private static final double RANGE = 48;
    private static final float SIZE = 0.45f;

    private InstrumentRenderer() {
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null)
            return;
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean drew = false;
        for (Mount mount : InstrumentStore.clientMounts(mc.level)) {
            Direction face = mount.face();
            Vector3d at = new Vector3d(mount.pos().getX() + 0.5 + face.getStepX() * 0.515,
                    mount.pos().getY() + 0.5 + face.getStepY() * 0.515, mount.pos().getZ() + 0.5 + face.getStepZ() * 0.515);
            Quaternionf body = null;
            if (SableCompanion.INSTANCE.getContainingClient(mount.pos()) instanceof ClientSubLevel sub) {
                var placed = sub.renderPose(partial);
                placed.transformPosition(at);
                body = new Quaternionf(placed.orientation());
            }
            if (camera.distanceToSqr(at.x, at.y, at.z) > RANGE * RANGE)
                continue;
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            if (body != null)
                pose.mulPose(body);
            // As an item frame stands its item: facing out of the face.
            if (face.getAxis().isVertical())
                pose.mulPose(Axis.XP.rotationDegrees(face == Direction.UP ? -90 : 90));
            pose.mulPose(Axis.YP.rotationDegrees(face.getAxis().isVertical() ? 180 : 180 - face.toYRot()));
            pose.scale(SIZE, SIZE, SIZE);
            int light = LevelRenderer.getLightColor(mc.level, mount.pos().relative(face));
            mc.getItemRenderer().renderStatic(mount.stack(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
            pose.popPose();
            drew = true;
        }
        if (drew)
            buffers.endBatch();
    }
}

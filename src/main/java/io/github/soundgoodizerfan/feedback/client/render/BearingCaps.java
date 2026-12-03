// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.bearing.Joint;
import io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nullable;

/**
 * The Rotary Bearing's cap, the wide plate on its front, turns with the body the bearing holds, so a look says what is
 * on which bearing. The housing is the block's own model; the cap is drawn here, full size and finespace alike.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BearingCaps {

    public static final ModelResourceLocation HOUSING = ModelResourceLocation.standalone(Feedback.id("block/rotary_bearing_housing"));
    private static final ModelResourceLocation CAP = ModelResourceLocation.standalone(Feedback.id("block/rotary_bearing_cap"));

    private BearingCaps() {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        event.register(HOUSING);
        event.register(CAP);
    }

    /** The full-size block's renderer: its fittings, then its cap. */
    public static final class Renderer extends FittingRenderer {
        public Renderer(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(BlockEntity holder, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            super.render(holder, partialTick, pose, buffers, light, overlay);
            if (!(holder instanceof RotaryBearingBlockEntity bearing))
                return;
            Direction f = holder.getBlockState().getValue(io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlock.FACING);
            pose.pushPose();
            orient(pose, f);
            part(pose, buffers, CAP, angle(holder, bearing.joint(), f, partialTick), light, overlay);
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(BlockEntity holder) {
            return new AABB(holder.getBlockPos()).inflate(1.0);
        }
    }

    /** A finespace bearing voxel, at a pose scaled to the voxel: the housing, and the cap turned with its body. */
    static void voxel(BlockEntity cell, @Nullable Joint joint, Direction f, float partialTick, PoseStack pose, MultiBufferSource buffers,
                      int light, int overlay) {
        pose.pushPose();
        orient(pose, f);
        part(pose, buffers, HOUSING, 0f, light, overlay);
        part(pose, buffers, CAP, angle(cell, joint, f, partialTick), light, overlay);
        pose.popPose();
    }

    /** Degrees about the facing the held body stands turned against the bearing's own frame; 0 with no body in sight. */
    private static float angle(BlockEntity holder, @Nullable Joint joint, Direction f, float partialTick) {
        var level = Minecraft.getInstance().level;
        if (joint == null || level == null)
            return 0f;
        var container = SubLevelContainer.getContainer(level);
        if (container == null || !(container.getSubLevel(joint.bodyId()) instanceof ClientSubLevel body))
            return 0f;
        var parent = SableCompanion.INSTANCE.getContainingClient(holder) instanceof ClientSubLevel p ? p.renderPose(partialTick) : null;
        return joint.turned(body.renderPose(partialTick), parent, f);
    }

    /** The models are made facing up: turn them about the block's centre onto the facing. */
    private static void orient(PoseStack pose, Direction f) {
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(f.getRotation());
        pose.translate(-0.5f, -0.5f, -0.5f);
    }

    private static void part(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation id, float spin, int light, int overlay) {
        var minecraft = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.translate(-0.5f, -0.5f, -0.5f);
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(RenderTypeHelper.getEntityRenderType(RenderType.solid(), false)),
                null, minecraft.getModelManager().getModel(id), 1f, 1f, 1f, light, overlay, ModelData.EMPTY, RenderType.solid());
        pose.popPose();
    }
}

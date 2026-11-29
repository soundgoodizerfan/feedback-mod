// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.linkage.Crank;
import io.github.soundgoodizerfan.feedback.machine.linkage.CrankLinkageBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.linkage.Throw;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * The crank linkage's moving parts over its still frame: the input shaft and its crown cog turn with the shaft behind them (the node's own
 * angle, so the two read as one piece), the pinion and disc turn once a stroke, and the pin, rod and ram follow {@link Crank}. The throw
 * only moves the pin to the disc's other hole, drawn by turning the disc a quarter so that hole comes under the pin.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class CrankLinkageRenderer implements BlockEntityRenderer<CrankLinkageBlockEntity> {

    private static final ModelResourceLocation INPUT = MovingParts.part("crank_linkage_input"),
            WHEEL = MovingParts.part("crank_linkage_wheel"),
            PIN = MovingParts.part("crank_linkage_pin"),
            ROD = MovingParts.part("crank_linkage_rod"),
            RAM = MovingParts.part("crank_linkage_ram");

    public CrankLinkageRenderer(BlockEntityRendererProvider.Context context) {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation id : new ModelResourceLocation[]{INPUT, WHEEL, PIN, ROD, RAM})
            event.register(id);
    }

    @Override
    public void render(CrankLinkageBlockEntity linkage, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction facing = linkage.getFacing();
        Throw installed = linkage.getThrow();
        // The model's +z is the back of the block, so a turn about the positive axis is negated when the back is a negative direction.
        float backSign = facing.getOpposite().getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1f : -1f;
        float spin = backSign * (linkage.getRpm().value() < 0 ? -1f : 1f);
        float angle = spin * linkage.getStrokePhase(partialTick) * Mth.TWO_PI;

        pose.pushPose();
        MovingParts.face(pose, facing);

        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(Axis.ZP.rotationDegrees(backSign * linkage.getVisualAngle(partialTick)));
        pose.translate(-0.5f, -0.5f, -0.5f);
        MovingParts.draw(pose, buffers, INPUT, light, overlay);
        pose.popPose();

        float centre = Crank.CENTRE / 16f;
        pose.pushPose();
        pose.translate(centre, 0f, centre);
        pose.mulPose(Axis.YP.rotation(installed == Throw.SHORT ? angle + Mth.HALF_PI : angle));
        pose.translate(-centre, 0f, -centre);
        MovingParts.draw(pose, buffers, WHEEL, light, overlay);
        pose.popPose();

        float radius = Crank.radius(installed);
        float pinX = Crank.CENTRE - radius * Mth.sin(angle), pinZ = Crank.CENTRE - radius * Mth.cos(angle);
        pose.pushPose();
        pose.translate((pinX - Crank.CENTRE) / 16f, 0f, (pinZ - Crank.CENTRE) / 16f);
        MovingParts.draw(pose, buffers, PIN, light, overlay);
        pose.popPose();

        float joint = Crank.joint(installed, angle);
        // The rod model runs from (8, 8) toward +z: put that end on the ram's joint and aim the other at the pin.
        pose.pushPose();
        pose.translate(centre, 0f, joint / 16f);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(pinX - Crank.CENTRE, pinZ - joint)));
        pose.translate(-centre, 0f, -centre);
        MovingParts.draw(pose, buffers, ROD, light, overlay);
        pose.popPose();

        // The ram model's tip is at z = 0.
        pose.pushPose();
        pose.translate(0f, 0f, (joint - Crank.RAM_NOSE) / 16f);
        MovingParts.draw(pose, buffers, RAM, light, overlay);
        pose.popPose();

        pose.popPose();
    }

    /** The ram reaches into the next block. */
    @Override
    public AABB getRenderBoundingBox(CrankLinkageBlockEntity linkage) {
        return new AABB(linkage.getBlockPos()).inflate(0.5);
    }
}

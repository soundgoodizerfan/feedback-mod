// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.bellows.BellowsBlock;
import io.github.soundgoodizerfan.feedback.machine.bellows.BellowsBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.linkage.Crank;
import io.github.soundgoodizerfan.feedback.machine.linkage.CrankLinkageBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * The powered bellows' moving half: the push board slides in as far as the ram of the linkage on its facing side reaches, and the leather
 * pleats between it and the back board close up. The linkage's pose is the only input, so the two touch at every frame and stop together.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class BellowsRenderer implements BlockEntityRenderer<BellowsBlockEntity> {

    private static final ModelResourceLocation PLATE = MovingParts.part("bellows_plate"),
            WIDE = MovingParts.part("bellows_pleat_wide"),
            NARROW = MovingParts.part("bellows_pleat_narrow");

    /** The model's push board is {@code BOARD} thick from z = 0, and the back board starts at {@code BACK}; a pleat model is {@code PLEAT} long from z = 0. */
    private static final float BOARD = 2f, BACK = 13f, PLEAT = 2f;
    private static final int PLEATS = 5;

    public BellowsRenderer(BlockEntityRendererProvider.Context context) {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation id : new ModelResourceLocation[]{PLATE, WIDE, NARROW})
            event.register(id);
    }

    @Override
    public void render(BellowsBlockEntity bellows, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction facing = bellows.getBlockState().getValue(BellowsBlock.FACING);
        float push = 0;
        if (bellows.getLevel() != null
                && bellows.getLevel().getBlockEntity(bellows.getBlockPos().relative(facing)) instanceof CrankLinkageBlockEntity linkage
                && linkage.getFacing() == facing.getOpposite())
            push = Crank.reach(linkage.getThrow(), linkage.getStrokePhase(partialTick));

        pose.pushPose();
        MovingParts.face(pose, facing);

        pose.pushPose();
        pose.translate(0f, 0f, push / 16f);
        MovingParts.draw(pose, buffers, PLATE, light, overlay);
        pose.popPose();

        float length = (BACK - BOARD - push) / PLEATS;
        for (int i = 0; i < PLEATS; i++) {
            pose.pushPose();
            pose.translate(0f, 0f, (BOARD + push + i * length) / 16f);
            pose.scale(1f, 1f, length / PLEAT);
            MovingParts.draw(pose, buffers, i % 2 == 0 ? NARROW : WIDE, light, overlay);
            pose.popPose();
        }

        pose.popPose();
    }
}

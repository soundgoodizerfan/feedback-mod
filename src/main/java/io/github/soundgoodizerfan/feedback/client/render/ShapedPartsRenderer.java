// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.item.FigureTint;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.item.ArcWelderItem;
import io.github.soundgoodizerfan.feedback.machine.HeadedShopMachineBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.dynamo.DynamotorBlock;
import io.github.soundgoodizerfan.feedback.machine.dynamo.DynamotorBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.rollingmill.RollingMillBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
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
 * Moving parts of the rolling mill (the two rolls), the wire drawer (die and capstan drum) and the dynamotor (armature). The rolls and
 * die are the seated head, drawn in its metal and only while there is one. Numbers mirror {@code scripts/shaped_models.py}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ShapedPartsRenderer {

    private static final ModelResourceLocation ROLL_LOW = MovingParts.part("rolling_mill_roll_low"),
            ROLL_HIGH = MovingParts.part("rolling_mill_roll_high"),
            DIE = MovingParts.part("wire_drawer_die"),
            DRUM = MovingParts.part("wire_drawer_drum"),
            ARMATURE = MovingParts.part("dynamotor_armature");

    private ShapedPartsRenderer() {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation id : new ModelResourceLocation[]{ROLL_LOW, ROLL_HIGH, DIE, DRUM, ARMATURE})
            event.register(id);
    }

    /** The seated head's metal, grey when it names none. */
    private static int headColour(HeadedShopMachineBlockEntity machine) {
        var material = ArcWelderItem.wearMaterial(machine.getLevel(), machine.getHead().get());
        return material == null ? 0xB0B0B0 : MaterialColors.of(material);
    }

    /** Draws a part turned about the axis through ({@code x}, {@code y}, {@code z}) sixteenths. */
    private static void spun(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation id, Axis axis, float degrees,
                             float x, float y, float z, int rgb, int light, int overlay) {
        pose.pushPose();
        pose.translate(x / 16f, y / 16f, z / 16f);
        pose.mulPose(axis.rotationDegrees(degrees));
        pose.translate(-x / 16f, -y / 16f, -z / 16f);
        MovingParts.draw(pose, buffers, id, rgb, light, overlay);
        pose.popPose();
    }

    /** The mill's rolls turning against each other, and the stock between them. */
    public static class Mill extends WorkpieceRenderer<RollingMillBlockEntity> {

        public Mill(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(RollingMillBlockEntity mill, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            super.render(mill, partialTick, pose, buffers, light, overlay);
            if (mill.getHead().isEmpty())
                return;
            int rgb = headColour(mill);
            float angle = mill.getVisualAngle(partialTick);
            spun(pose, buffers, ROLL_LOW, Axis.XP, angle, 8, 6, 8, rgb, light, overlay);
            spun(pose, buffers, ROLL_HIGH, Axis.XP, -angle, 8, 13, 8, rgb, light, overlay);
        }

        @Override
        protected boolean showsHead() {
            return false;
        }
    }

    /** The drawer's capstan drum turning on its upright spindle, and the die in its stand. */
    public static class Drawer<T extends HeadedShopMachineBlockEntity> extends WorkpieceRenderer<T> {

        public Drawer(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(T drawer, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            super.render(drawer, partialTick, pose, buffers, light, overlay);
            spun(pose, buffers, DRUM, Axis.YP, drawer.getVisualAngle(partialTick), 11, 8, 8, 0xFFFFFF, light, overlay);
            if (!drawer.getHead().isEmpty())
                MovingParts.draw(pose, buffers, DIE, headColour(drawer), light, overlay);
        }

        @Override
        protected boolean showsHead() {
            return false;
        }
    }

    /** The armature, turning with whatever shaft meets the shaft face: the dynamotor is not a rotation node of its own. */
    public static class Armature implements BlockEntityRenderer<DynamotorBlockEntity> {

        public Armature(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(DynamotorBlockEntity dynamotor, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            Direction facing = dynamotor.getBlockState().getValue(DynamotorBlock.FACING);
            float angle = 0;
            var shaft = dynamotor.getLevel() == null ? null
                    : io.github.soundgoodizerfan.feedback.core.rotation.RotationPorts.at(dynamotor.getLevel(), dynamotor.getBlockPos().relative(facing));
            if (shaft != null)
                angle = shaft.getVisualAngle(partialTick);
            if (facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE)
                angle = -angle;
            pose.pushPose();
            pose.translate(0.5f, 0.5f, 0.5f);
            // The blockstate's turn, for a model whose axis is +Y: x about X, then y about Y.
            if (facing.getAxis().isHorizontal()) {
                pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
                pose.mulPose(Axis.XP.rotationDegrees(-90));
            } else if (facing == Direction.DOWN) {
                pose.mulPose(Axis.XP.rotationDegrees(-180));
            }
            pose.translate(-0.5f, -0.5f, -0.5f);
            int winding = FigureTint.colour(dynamotor.getBlockState().getBlock(), dynamotor.design(), 1);
            spun(pose, buffers, ARMATURE, Axis.YP, angle, 8, 8, 8, winding, light, overlay);
            pose.popPose();
        }
    }
}

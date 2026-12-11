// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.machine.compressor.CompressorBlock;
import io.github.soundgoodizerfan.feedback.machine.pump.PumpBlock;
import io.github.soundgoodizerfan.feedback.machine.steamengine.SteamEngineBlock;
import io.github.soundgoodizerfan.feedback.machine.steamturbine.SteamTurbineBlock;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * The moving parts of the steam engine (crankshaft, flywheel, connecting rod and piston), the steam turbine (bladed rotor), the pump
 * (impeller) and the compressor (lobed rotor), drawn over each block's still body at the shaft's own angle, full size and in finespace.
 * The engine's crank is a slider-crank: pin {@link #THROW} from the axle, rod {@link #ROD} long, the piston sliding toward the cylinder.
 * Numbers mirror {@code scripts/rotating_models.py}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachinePartsRenderer {

    private static final ModelResourceLocation CRANK = MovingParts.part("steam_engine_crank"),
            PIN = MovingParts.part("steam_engine_pin"),
            ROD_PART = MovingParts.part("steam_engine_rod"),
            PISTON = MovingParts.part("steam_engine_piston"),
            TURBINE = MovingParts.part("steam_turbine_rotor"),
            IMPELLER = MovingParts.part("pump_rotor"),
            LOBES = MovingParts.part("compressor_rotor");

    private static final float THROW = 2f, ROD = 4f;

    /** Where the models draw the piston's joint, which the renderer slides it from. */
    private static final float PISTON_AT = 8.5f;

    private MachinePartsRenderer() {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation id : new ModelResourceLocation[]{CRANK, PIN, ROD_PART, PISTON, TURBINE, IMPELLER, LOBES})
            event.register(id);
    }

    /** Whether {@code state} is drawn here: its model is only the still body. */
    public static boolean draws(BlockState state) {
        return state.getBlock() instanceof SteamEngineBlock || state.getBlock() instanceof PumpBlock
                || state.getBlock() instanceof CompressorBlock;
    }

    /**
     * The moving parts in a unit cube at the pose, the node at {@code angle} degrees about its axis's positive direction.
     * {@code rgb} colours the faces a modular rotor marks as tinted; {@code voxel} is its place in a micro cell, null at full size.
     */
    public static void parts(PoseStack pose, MultiBufferSource buffers, BlockState state, float angle, int rgb, int light, int overlay,
                             int[] voxel) {
        boolean engine = state.getBlock() instanceof SteamEngineBlock;
        Direction facing = state.getValue(engine ? SteamEngineBlock.FACING : PumpBlock.FACING);
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        // The blockstate's turn (see MovingParts.face), written for models whose axis is +Y: x about X, then y about Y.
        if (facing.getAxis().isHorizontal()) {
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(-90));
        } else if (facing == Direction.DOWN) {
            pose.mulPose(Axis.XP.rotationDegrees(-180));
        }
        pose.translate(-0.5f, -0.5f, -0.5f);

        if (state.getBlock() instanceof SteamTurbineBlock) {
            spun(pose, buffers, TURBINE, Axis.YP, along(facing) * angle, rgb, light, overlay, voxel);
        } else if (engine) {
            engine(pose, buffers, along(facing) * angle, light, overlay, voxel);
        } else {
            // Pumps and compressors: the shaft lies along local Z, or along X (a quarter turn of the same part) when flowing up or down.
            if (facing.getAxis() == Direction.Axis.Y) {
                pose.translate(0.5f, 0.5f, 0.5f);
                pose.mulPose(Axis.YP.rotationDegrees(90));
                pose.translate(-0.5f, -0.5f, -0.5f);
            }
            spun(pose, buffers, state.getBlock() instanceof PumpBlock ? IMPELLER : LOBES, Axis.ZP, angle, rgb, light, overlay, voxel);
        }
        pose.popPose();
    }

    private static float along(Direction facing) {
        return facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1f : -1f;
    }

    private static void spun(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation id, Axis axis, float degrees, int rgb,
                             int light, int overlay, int[] voxel) {
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(axis.rotationDegrees(degrees));
        pose.translate(-0.5f, -0.5f, -0.5f);
        draw(pose, buffers, id, rgb, light, overlay, voxel);
        pose.popPose();
    }

    private static void engine(PoseStack pose, MultiBufferSource buffers, float degrees, int light, int overlay, int[] voxel) {
        spun(pose, buffers, CRANK, Axis.YP, degrees, 0xFFFFFF, light, overlay, voxel);
        float a = degrees * Mth.DEG_TO_RAD;
        float pinX = 8 + THROW * Mth.cos(a), pinZ = 8 - THROW * Mth.sin(a);
        float joint = pinX + (float) Math.sqrt(ROD * ROD - (pinZ - 8) * (pinZ - 8));
        pose.pushPose();
        pose.translate((pinX - 8) / 16f, 0, (pinZ - 8) / 16f);
        draw(pose, buffers, PIN, 0xFFFFFF, light, overlay, voxel);
        // The rod model reaches from the centre line toward +x: turn it about the pin toward the piston's joint.
        pose.translate(0.5f, 0, 0.5f);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(pinZ - 8, joint - pinX)));
        pose.translate(-0.5f, 0, -0.5f);
        draw(pose, buffers, ROD_PART, 0xFFFFFF, light, overlay, voxel);
        pose.popPose();
        pose.pushPose();
        pose.translate((joint - PISTON_AT) / 16f, 0, 0);
        draw(pose, buffers, PISTON, 0xFFFFFF, light, overlay, voxel);
        pose.popPose();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation id, int rgb, int light, int overlay, int[] voxel) {
        if (voxel != null)
            SpinningParts.draw(pose, buffers, id, light, overlay, voxel);
        else
            MovingParts.draw(pose, buffers, id, rgb, light, overlay);
    }

    /** Draws a placed machine's parts and its fittings. */
    public static class Renderer<T extends RotationNode> implements BlockEntityRenderer<T> {

        public Renderer(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(T node, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            FittingRenderer.draw(node, pose, buffers, light, overlay);
            // The rotor's own metal, as FigureTint colours the body: copper for a block built from no design.
            var design = node instanceof FigureHolder holder ? holder.figures().design() : null;
            // shortcut: the first socket is the rotor body ("S" before); name it when a rotor type has more.
            var part = design == null || design.fills().isEmpty() ? null : design.fills().get(0);
            int rgb = part == null ? MaterialColors.of(Feedback.id("copper")) : MaterialColors.of(part);
            parts(pose, buffers, node.getBlockState(), node.getVisualAngle(partialTick), rgb, light, overlay, null);
        }
    }
}

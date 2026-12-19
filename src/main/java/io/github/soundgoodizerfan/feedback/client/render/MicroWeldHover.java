// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.companion.SableCompanion;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.bearing.JointPart;
import io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlock;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCoreItem;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroWelds;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MoteItem;
import io.github.soundgoodizerfan.feedback.vehicle.micro.WeldToolItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.Set;

/**
 * Looking at a mote with the Weld Tool, a Micro Core or a mote in hand: the motes welded to it glow, and the
 * count shows ({@link MicroWelds}). Looking at a joint that holds nothing yet shows what it would move when
 * assembled. The glow is drawn only in the world's own space (a mote on a moving body gets the count alone).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class MicroWeldHover {

    private static final int MAX_BOXES = 1024;
    private static final int REFRESH_TICKS = 10;

    private static BlockPos cell;
    private static int index = -1;
    private static long computedAt;
    private static Set<BlockPos> group = Set.of();
    private static BlockPos hovered;
    private static boolean glow;
    private static Component shown;

    private MicroWeldHover() {
    }

    private static boolean holding(ItemStack stack) {
        return stack.getItem() instanceof WeldToolItem || stack.getItem() instanceof MicroCoreItem || stack.getItem() instanceof MoteItem;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !(holding(mc.player.getMainHandItem()) || holding(mc.player.getOffhandItem()))
                || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof MicroCellBlockEntity be)) {
            clear();
            return;
        }
        int i = be.pick(hit.getLocation(), hit.getDirection());
        if (i < 0 || be.get(i) == null) {
            clear();
            return;
        }
        long now = mc.level.getGameTime();
        if (hit.getBlockPos().equals(cell) && i == index && now - computedAt < REFRESH_TICKS)
            return;
        cell = hit.getBlockPos().immutable();
        index = i;
        computedAt = now;
        hovered = MicroWelds.voxel(cell, i);
        BlockState state = be.get(i);
        boolean joint = state.getBlock() instanceof JointPart && state.hasProperty(RotaryBearingBlock.FACING) && be.bearing(i) == null;
        group = joint ? MicroWelds.moving(mc.level, hovered, state.getValue(RotaryBearingBlock.FACING))
                : MicroWelds.component(mc.level, hovered, Set.of(), MicroWelds.MAX);
        glow = SableCompanion.INSTANCE.getContaining(mc.level, cell) == null;
        int count = group.size();
        Component message = joint
                ? (count == 0 ? Component.translatable("message.feedback.weld.hover_joint_none")
                : Component.translatable("message.feedback.weld.hover_joint", count))
                : Component.translatable("message.feedback.weld.hover", count);
        // Only said again when it changes, so it does not flicker over a build.
        if (!message.equals(shown)) {
            shown = message;
            mc.gui.setOverlayMessage(message, false);
        }
    }

    private static void clear() {
        cell = null;
        index = -1;
        group = Set.of();
        hovered = null;
        shown = null;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !glow || group.isEmpty())
            return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffer.getBuffer(RenderType.lines());
        double s = 1.0 / MicroCellBlockEntity.N, grow = 0.004;
        int drawn = 0;
        for (BlockPos v : group) {
            if (++drawn > MAX_BOXES)
                break;
            boolean here = v.equals(hovered);
            LevelRenderer.renderLineBox(pose, lines,
                    v.getX() * s - grow - camera.x, v.getY() * s - grow - camera.y, v.getZ() * s - grow - camera.z,
                    (v.getX() + 1) * s + grow - camera.x, (v.getY() + 1) * s + grow - camera.y, (v.getZ() + 1) * s + grow - camera.z,
                    here ? 1f : 0.25f, here ? 1f : 0.9f, here ? 1f : 0.55f, 1f);
        }
        buffer.endBatch(RenderType.lines());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.suit;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.suit.Wrist;
import io.github.soundgoodizerfan.feedback.suit.WristState;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The Breadcrumbs blob: while its disk is on and the bracer powered, the wearer's own client keeps a point every few blocks walked and
 * draws the last of them as faint dots just above the ground, older ones fainter, hidden by walls. One trail, of one dimension, gone at
 * logout.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class Breadcrumbs {

    private static final String BLOB = "breadcrumbs";
    private static final int POINTS = 256;
    private static final double SPACING = 4, SEEN = 64;
    private static final float LIFT = 0.08f, HALF = 0.06f;
    private static final int ALPHA_OLD = 0x20, ALPHA_NEW = 0x90;

    /** A ring of x, y, z. {@link #next} is the slot the next point takes. */
    private static final double[] TRAIL = new double[POINTS * 3];
    private static int next, count;
    private static ResourceKey<Level> dimension;
    /** Whether the dots are shown and points added, read once a tick. */
    private static boolean on;

    private Breadcrumbs() {
    }

    static void clear() {
        next = count = 0;
        dimension = null;
        on = false;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            on = false;
            return;
        }
        if (dimension != mc.level.dimension()) {
            dimension = mc.level.dimension();
            next = count = 0;
        }
        on = switchedOn(mc);
        if (!on || !mc.player.onGround())
            return;
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        if (count > 0) {
            int last = Math.floorMod(next - 1, POINTS) * 3;
            double dx = x - TRAIL[last], dy = y - TRAIL[last + 1], dz = z - TRAIL[last + 2];
            if (dx * dx + dy * dy + dz * dz < SPACING * SPACING)
                return;
        }
        TRAIL[next * 3] = x;
        TRAIL[next * 3 + 1] = y;
        TRAIL[next * 3 + 2] = z;
        next = (next + 1) % POINTS;
        count = Math.min(count + 1, POINTS);
    }

    private static boolean switchedOn(Minecraft mc) {
        if (!WristClient.view().powered())
            return false;
        ItemStack bracer = Wrist.worn(mc.player);
        if (bracer.isEmpty())
            return false;
        GearBuild design = ModularStacks.build(bracer);
        WristState state = WristState.of(bracer);
        for (int i = 0; i < WristState.DISKS; i++)
            if (state.on(WristState.disk(i)) && BLOB.equals(WristClient.blob(design, i)))
                return true;
        return false;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || !on || count == 0)
            return;
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        Vector3f left = camera.getLeftVector(), up = camera.getUpVector();
        float lx = left.x() * HALF, ly = left.y() * HALF, lz = left.z() * HALF;
        float ux = up.x() * HALF, uy = up.y() * HALF, uz = up.z() * HALF;
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        int rgb = GuiSkin.SUIT.accent() & 0xFFFFFF;
        for (int age = 0; age < count; age++) { // 0 is the newest
            int at = Math.floorMod(next - 1 - age, POINTS) * 3;
            double dx = TRAIL[at] - cam.x, dy = TRAIL[at + 1] + LIFT - cam.y, dz = TRAIL[at + 2] - cam.z;
            if (dx * dx + dy * dy + dz * dz > SEEN * SEEN)
                continue;
            float x = (float) dx, y = (float) dy, z = (float) dz;
            int argb = ALPHA_NEW - (ALPHA_NEW - ALPHA_OLD) * age / POINTS << 24 | rgb;
            // this stage's pose is the camera itself, so the corners go in camera-relative
            vc.addVertex(x + lx + ux, y + ly + uy, z + lz + uz).setColor(argb);
            vc.addVertex(x + lx - ux, y + ly - uy, z + lz - uz).setColor(argb);
            vc.addVertex(x - lx - ux, y - ly - uy, z - lz - uz).setColor(argb);
            vc.addVertex(x - lx + ux, y - ly + uy, z - lz + uz).setColor(argb);
        }
        buffers.endBatch(RenderType.debugQuads());
    }
}

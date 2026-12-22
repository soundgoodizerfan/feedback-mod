// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gun.GunFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The solid half of {@link CastVisuals}: the looks that must darken or cover what is behind them (cracks, a black cut, a shield, a
 * silhouette), which the glow quads cannot, and the two drawn on the caster's own screen.
 */
final class CastMarks {

    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final ResourceLocation VIGNETTE = ResourceLocation.withDefaultNamespace("textures/misc/vignette.png");

    /** How long a block hop lasts and how high it goes, and how long the crack takes to run its length, in ticks and blocks. */
    private static final float HOP_TICKS = 7f, HOP = 0.35f, RUN_TICKS = 5f;

    private CastMarks() {
    }

    /** One run of a crack: points on the ground, each with how far along the whole crack it lies (0 to 1). */
    record Vein(List<Vec3> points, List<Float> along, float width) {
    }

    /** A block the crack passes under, and how far along it lies. */
    record Hop(BlockPos pos, float along) {
    }

    /** How a body stood when it left its shadow behind. */
    record Stance(float body, float head, float pitch, float limb, float swing, float bob) {
        static Stance of(LivingEntity e) {
            return new Stance(e.yBodyRot, Mth.wrapDegrees(e.yHeadRot - e.yBodyRot), e.getXRot(), e.walkAnimation.position(),
                    Math.min(1f, e.walkAnimation.speed()), e.tickCount);
        }
    }

    // ------------------------------------------------------------ cracks

    /** Traces the crack over the ground once: a trunk along {@code b} with side branches, or spokes all round when {@code b} is zero. */
    static void trace(Level level, CastVisuals.Fx f) {
        RandomSource r = RandomSource.create(f.seed);
        if (f.b.lengthSqr() < 1e-6) {
            for (int i = 0; i < 7; i++)
                vein(level, f, r, f.a, Math.PI * 2 * (i + r.nextFloat() * 0.6) / 7, f.scale * (0.6f + 0.4f * r.nextFloat()), 0f, 0.07f);
            return;
        }
        double yaw = Math.atan2(f.b.z, f.b.x);
        Vein trunk = vein(level, f, r, f.a, yaw, f.scale, 0f, 0.12f);
        for (int i = 2; i < trunk.points.size() - 1; i += 2)
            vein(level, f, r, trunk.points.get(i), yaw + (r.nextBoolean() ? 1 : -1) * (0.5 + r.nextFloat() * 0.6), 0.8f + r.nextFloat() * 1.2f,
                    trunk.along.get(i), 0.06f);
        if (f.rgb == 0)
            return;
        for (int i = 1; i < trunk.points.size(); i++) {
            BlockPos under = BlockPos.containing(trunk.points.get(i).subtract(0, 0.1, 0));
            BlockState s = level.getBlockState(under);
            if (f.hops.stream().noneMatch(h -> h.pos.equals(under)) && s.getRenderShape() == RenderShape.MODEL && !s.hasBlockEntity()
                    && s.isCollisionShapeFullBlock(level, under))
                f.hops.add(new Hop(under, trunk.along.get(i)));
        }
    }

    private static Vein vein(Level level, CastVisuals.Fx f, RandomSource r, Vec3 from, double yaw, float length, float start, float width) {
        Vein v = new Vein(new ArrayList<>(), new ArrayList<>(), width);
        f.veins.add(v);
        double x = from.x, y = from.y, z = from.z, turn = 0;
        int n = Math.max(2, (int) (length / 0.45f));
        for (int i = 0; i <= n; i++) {
            BlockHitResult hit = level.clip(new ClipContext(new Vec3(x, y + 1, z), new Vec3(x, y - 1.5, z), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() == HitResult.Type.MISS || hit.isInside())
                break; // a drop or a wall ends it
            y = hit.getLocation().y;
            v.points.add(new Vec3(x, y + 0.02, z));
            v.along.add(Math.min(1f, start + (1f - start) * i / n));
            turn = -turn * 0.5 + (r.nextFloat() - 0.5) * 1.3; // jagged, but it keeps its heading
            x += Math.cos(yaw + turn) * length / n;
            z += Math.sin(yaw + turn) * length / n;
        }
        return v;
    }

    static void crack(Matrix4f m, VertexConsumer vc, CastVisuals.Fx f, float age) {
        float run = Mth.clamp(age / RUN_TICKS, 0f, 1f), fade = Mth.clamp((f.life - age) / (f.life * 0.3f), 0f, 1f);
        float ember = f.rgb == 0 ? 0f : Mth.clamp(1f - age / (f.life * 0.4f), 0f, 1f);
        for (Vein v : f.veins) {
            for (int i = 0; i + 1 < v.points.size() && v.along.get(i) <= run; i++) {
                float k0 = 1f - i / (float) (v.points.size() - 1), k1 = 1f - (i + 1) / (float) (v.points.size() - 1);
                Vec3 p0 = v.points.get(i), p1 = v.points.get(i + 1);
                flat(m, vc, p0, p1, v.width * k0, v.width * k1, 0f, 0x120E0C, 0.85f * fade);
                if (ember > 0)
                    flat(m, vc, p0, p1, v.width * k0 * 0.4f, v.width * k1 * 0.4f, 0.01f, f.rgb, ember);
            }
        }
    }

    /** A strip lying on the ground from p0 to p1. */
    private static void flat(Matrix4f m, VertexConsumer vc, Vec3 p0, Vec3 p1, float w0, float w1, float lift, int rgb, float a) {
        Vec3 side = new Vec3(p0.z - p1.z, 0, p1.x - p0.x);
        if (side.lengthSqr() < 1e-8)
            return;
        side = side.normalize();
        Vec3 up = new Vec3(0, lift, 0), q0 = p0.add(up), q1 = p1.add(up);
        quad(m, vc, q0.subtract(side.scale(w0)), q1.subtract(side.scale(w1)), q1.add(side.scale(w1)), q0.add(side.scale(w0)), rgb, a, a);
    }

    /** The blocks along the crack, each thrown up as it reaches them. The real block stays where it is; this is a copy of it. */
    static void hops(PoseStack pose, MultiBufferSource buffers, CastVisuals.Fx f, float age) {
        Minecraft mc = Minecraft.getInstance();
        for (Hop h : f.hops) {
            float t = (age - h.along * RUN_TICKS) / HOP_TICKS;
            if (t <= 0 || t >= 1)
                continue;
            BlockState s = mc.level.getBlockState(h.pos);
            if (s.getRenderShape() != RenderShape.MODEL)
                continue; // broken since
            pose.pushPose();
            pose.translate(h.pos.getX(), h.pos.getY() + HOP * 4 * t * (1 - t) * (1f - h.along * 0.5f), h.pos.getZ());
            mc.getBlockRenderer().renderBatched(s, h.pos, mc.level, pose, buffers.getBuffer(ItemBlockRenderTypes.getMovingBlockRenderType(s)), false,
                    RandomSource.create(s.getSeed(h.pos)));
            pose.popPose();
        }
    }

    // ------------------------------------------------------------ cut, shield, shadow

    /** One straight cut from a to b, seen edge on from anywhere: it opens at once, then closes to a hair. */
    static void cut(Matrix4f m, VertexConsumer vc, CastVisuals.Fx f, float t, Vec3 cam) {
        float open = Math.min(1f, t / 0.15f), w = f.scale * (1f - t) * (1f - t);
        Vec3 end = f.a.add(f.b.subtract(f.a).scale(open)), mid = f.a.add(end).scale(0.5);
        Vec3 side = end.subtract(f.a).cross(cam.subtract(mid));
        if (side.lengthSqr() < 1e-8)
            return;
        side = side.normalize().scale(w);
        quad(m, vc, f.a, mid.subtract(side), end, mid.add(side), f.rgb, 0.95f, 0.95f);
    }

    /** A tall curved shield standing before the body, see-through, with a bright rim. Fainter to the one behind it in first person. */
    static void shield(Matrix4f m, VertexConsumer vc, CastVisuals.Fx f, Entity e, float age, float partial) {
        Minecraft mc = Minecraft.getInstance();
        float up = Mth.clamp(age / 3f, 0f, 1f), fade = Mth.clamp((f.life - age) / 8f, 0f, 1f);
        float dim = e == mc.player && mc.options.getCameraType().isFirstPerson() ? 0.4f : 1f;
        Vec3 feet = e.getPosition(partial).add(0, 0.05, 0);
        double yaw = (e.getViewYRot(partial) + 90) * Mth.DEG_TO_RAD;
        int n = 8;
        Vec3[] lo = new Vec3[n + 1], hi = new Vec3[n + 1];
        for (int i = 0; i <= n; i++) {
            double k = i * 2.0 / n - 1, a = yaw + k * 0.65;
            Vec3 out = feet.add(Math.cos(a) * 1.4, 0, Math.sin(a) * 1.4);
            lo[i] = out.add(0, 0.35 * k * k, 0);
            hi[i] = out.add(0, up * (f.scale - 0.3 * k * k), 0);
        }
        for (int i = 0; i < n; i++) {
            quad(m, vc, lo[i], lo[i + 1], hi[i + 1], hi[i], f.rgb, 0.14f * fade * dim, 0.3f * fade * dim);
            rim(m, vc, hi[i], hi[i + 1], fade * dim);
            rim(m, vc, lo[i], lo[i + 1], fade * dim);
        }
        for (int i : new int[]{0, n}) {
            Vec3 in = lo[n - i].subtract(lo[i]).normalize().scale(0.05);
            quad(m, vc, lo[i], hi[i], hi[i].add(in), lo[i].add(in), 0xFFFFFF, 0.8f * fade * dim, 0.8f * fade * dim);
        }
    }

    private static void rim(Matrix4f m, VertexConsumer vc, Vec3 p0, Vec3 p1, float a) {
        Vec3 th = new Vec3(0, 0.05, 0);
        quad(m, vc, p0, p1, p1.subtract(th), p0.subtract(th), 0xFFFFFF, 0.8f * a, 0.8f * a);
    }

    /** The body as a flat dark figure where it stood, fading. Drawn from the bare model, so no other layer or event runs for it. */
    static void ghost(PoseStack pose, MultiBufferSource buffers, CastVisuals.Fx f, Entity e, float t) {
        if (!(e instanceof AbstractClientPlayer p) || f.stance == null
                || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer renderer))
            return;
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        Stance s = f.stance;
        model.setAllVisible(true);
        model.prepareMobModel(p, s.limb, s.swing, 0f);
        ((EntityModel<AbstractClientPlayer>) model).setupAnim(p, s.limb, s.swing, s.bob, s.head, s.pitch);
        pose.pushPose();
        pose.translate(f.a.x, f.a.y, f.a.z);
        pose.mulPose(Axis.YP.rotationDegrees(180f - s.body));
        pose.scale(-0.9375f, -0.9375f, 0.9375f);
        pose.translate(0f, -1.501f, 0f);
        int alpha = (int) (200 * (1f - t));
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(WHITE)), LevelRenderer.getLightColor(p.level(), BlockPos.containing(f.a)),
                OverlayTexture.NO_OVERLAY, alpha << 24 | f.rgb);
        pose.popPose();
    }

    static void quad(Matrix4f m, VertexConsumer vc, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, int rgb, float aFrom, float aTo) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        GunFx.quadV(m, vc, p0, r, g, b, aFrom);
        GunFx.quadV(m, vc, p1, r, g, b, aFrom);
        GunFx.quadV(m, vc, p2, r, g, b, aTo);
        GunFx.quadV(m, vc, p3, r, g, b, aTo);
    }

    // ------------------------------------------------------------ the caster's own screen

    /** The world dims for a blink. Not drawn with reduce motion on. */
    static void dim(GuiGraphics g, float t) {
        if (!ClientSettings.reduceMotion())
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (0x99 * (1f - t)) << 24);
    }

    /** A red edge round the screen, the way the world border warns; it beats faster as it runs out, and holds still with reduce motion on. */
    static void edge(GuiGraphics g, float age, int life) {
        float left = Mth.clamp((life - age) / 10f, 0f, 1f), t = Math.min(1f, age / life);
        float beat = ClientSettings.reduceMotion() ? 0.5f : 0.5f + 0.5f * Mth.sin(age * (0.45f + 0.35f * t));
        float f = left * (0.4f + 0.3f * beat);
        g.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        g.setColor(0f, f, f, 1f);
        g.blit(VIGNETTE, 0, 0, -90, 0f, 0f, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight());
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}

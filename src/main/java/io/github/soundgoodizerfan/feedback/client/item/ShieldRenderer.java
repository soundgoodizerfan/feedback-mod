// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;

/**
 * A modular shield, built a texel at a time: the face is an outline of whole texels (the variant's shape at the {@code face_size} axis's size),
 * the rim is the ring of texels round it, standing proud of the front, and the boss, grip and strap are boxes. Every face samples the sheet at its
 * own texel, so no size or shape stretches the art. The sheet ({@code textures/entity/modular_shield.png}, made by {@code art/shield_sheet.py})
 * is vanilla's shield in grey, tinted per part; the display transforms and the blocking pose are vanilla's ({@code models/item/shield.json},
 * {@code shield_blocking.json}). Coordinates are vanilla's shield model's: pixels, y down, the front toward -z, the plate from z -2 to -1.
 */
public final class ShieldRenderer extends BlockEntityWithoutLevelRenderer {

    private static final ResourceLocation TEXTURE = io.github.soundgoodizerfan.feedback.Feedback.id("textures/entity/modular_shield.png");
    private static final float SHEET_W = 128f, SHEET_H = 64f;
    /** The sheet's fields: face front, face back and metal, each this many texels, and where the handle and strap start. */
    private static final int FIELD_W = 24, FIELD_H = 40, FRONT_U = 0, BACK_U = 24, METAL_U = 48, SMALL_U = 72, STRAP_V = 12;
    /** Vanilla's plate in texels, and the tallest shield an inventory slot shows at vanilla's scale. */
    private static final int PLATE_W = 12, PLATE_H = 22, SLOT_H = 24;
    /** Share of the tint a texel keeps: edges lit from the upper left, dark at the lower right, and the face's shadow under the rim. */
    private static final float LIT = 1f, BODY = 0.9f, DARK = 0.7f;
    private static ShieldRenderer instance;

    private ShieldRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    /** Lets the shield item draw through this renderer. */
    public static final class Extension implements IClientItemExtensions {
        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (instance == null)
                instance = new ShieldRenderer();
            return instance;
        }
    }

    /** A face of the model: four corners (x, y, z, u, v), its normal and its share of the tint. */
    private record Quad(float[][] corners, float nx, float ny, float nz, float shade) {
    }

    /** What a mesh depends on: the outline, the face's size in texels and the rim's width. */
    private record Shape(String variant, int w, int h, int rim) {
    }

    private static final Map<Shape, Map<String, List<Quad>>> MESHES = new HashMap<>();

    private static Shape shape(GearBuild.Fill face, GearBuild.Fill rim) {
        int band = rim == null ? 1 : Math.clamp(Math.round(rim.axis("rim_width", 1f)), 1, 3);
        if (face == null)
            return new Shape("", PLATE_W, PLATE_H, band);
        var view = GearBake.View.of(face, GearData.known());
        GearAxis axis = view == null ? null : view.axes().get("face_size");
        float scale = axis == null ? 1f : Math.clamp(axis.clamp(view.axis("face_size")) / axis.def(), 0.6f, 1.6f);
        float[] of = switch (face.variant()) {
            case "kite" -> new float[]{1f, 1.2f};
            case "heater" -> new float[]{1.1f, 0.85f};
            case "rectangular" -> new float[]{1f, 1.1f};
            default -> new float[]{1f, 1f};
        };
        // Even widths keep the middle line between two texels, where the point and the boss sit; the field holds the largest with its rim.
        int w = Math.clamp(2 * Math.round(PLATE_W * of[0] * scale / 2f), 6, FIELD_W - 4), h = Math.clamp(Math.round(PLATE_H * of[1] * scale), 8, FIELD_H - 4);
        return new Shape(face.variant(), w, h, band);
    }

    /** Half the outline's width, in texels, on row {@code y} of a shape (rim included). */
    private static int half(Shape s, int y) {
        int w = s.w + 2 * s.rim, h = s.h + 2 * s.rim;
        float full = w / 2f, at = (y + 0.5f) / h;
        float half = switch (s.variant) {
            // square shoulders, then two curves meeting in a point
            case "heater" -> at < 0.45f ? full : full * Mth.sqrt(Math.max(0f, 1f - (float) Math.pow((at - 0.45f) / 0.55f, 2)));
            // a round head over a long straight taper
            case "kite" -> at < 0.22f ? full * Mth.sqrt(Math.max(0f, 1f - (float) Math.pow((0.22f - at) / 0.22f * 0.9f, 2)))
                    : full * (1f - 0.92f * (float) Math.pow((at - 0.22f) / 0.78f, 1.5));
            default -> full;
        };
        return Math.max(1, Math.round(half));
    }

    private static Map<String, List<Quad>> build(Shape s) {
        int w = s.w + 2 * s.rim, h = s.h + 2 * s.rim;
        boolean[][] in = new boolean[w + 2][h + 2];
        for (int y = 0; y < h; y++)
            for (int x = w / 2 - half(s, y); x < w / 2 + half(s, y); x++)
                in[x + 1][y + 1] = true;
        // a texel within the rim's width of the outside is rim
        boolean[][] ring = new boolean[w + 2][h + 2];
        for (int x = 1; x <= w; x++)
            for (int y = 1; y <= h; y++)
                for (int dx = -s.rim; dx <= s.rim && in[x][y]; dx++)
                    for (int dy = -s.rim; dy <= s.rim; dy++) {
                        int ax = x + dx, ay = y + dy;
                        ring[x][y] |= Math.abs(dx) + Math.abs(dy) <= s.rim && (ax < 0 || ay < 0 || ax >= w + 2 || ay >= h + 2 || !in[ax][ay]);
                    }
        Map<String, List<Quad>> out = new HashMap<>();
        List<Quad> face = new ArrayList<>(), rim = new ArrayList<>();
        out.put("face", face);
        out.put("rim", rim);
        // A rectangular board is bowed: its outer thirds step back a texel. The rim follows.
        int bow = s.variant.equals("rectangular") ? Math.max(2, w / 5) : 0;
        for (int x = 1; x <= w; x++)
            for (int y = 1; y <= h; y++) {
                if (!in[x][y])
                    continue;
                boolean r = ring[x][y];
                float[] z = depth(x, w, bow, r);
                float px = x - 1 - w / 2f, py = y - 1 - h / 2f;
                int u = (r ? METAL_U : FRONT_U) + (x - 1) % FIELD_W, v = (y - 1) % FIELD_H, back = (r ? METAL_U : BACK_U) + (x - 1) % FIELD_W;
                boolean up = !in[x][y - 1], left = !in[x - 1][y], down = !in[x][y + 1], right = !in[x + 1][y];
                float shade = r ? up || left ? LIT : down || right ? DARK : BODY : ring[x][y - 1] || ring[x - 1][y] ? DARK : LIT;
                List<Quad> to = r ? rim : face;
                to.add(flat(px, py, z[0], u, v, -1, shade));
                to.add(flat(px, py, z[1], back, v, 1, r ? BODY : shade));
                side(to, z, in[x - 1][y] ? depth(x - 1, w, bow, ring[x - 1][y]) : null, px, py, py + 1, true, -1, u, v, LIT);
                side(to, z, in[x + 1][y] ? depth(x + 1, w, bow, ring[x + 1][y]) : null, px + 1, py, py + 1, true, 1, u, v, DARK);
                side(to, z, in[x][y - 1] ? depth(x, w, bow, ring[x][y - 1]) : null, py, px, px + 1, false, -1, u, v, LIT);
                side(to, z, in[x][y + 1] ? depth(x, w, bow, ring[x][y + 1]) : null, py + 1, px, px + 1, false, 1, u, v, DARK);
            }
        // The boss sits where the hand is behind it: a stepped dome, its foot sunk in the plate.
        List<Quad> boss = new ArrayList<>();
        int b = s.w >= 10 ? 3 : 2;
        box(boss, 1 - b, -b, -3, b - 1, b, -2, METAL_U, 0);
        box(boss, -b, 1 - b, -3, 1 - b, b - 1, -2, METAL_U, 1);
        box(boss, b - 1, 1 - b, -3, b, b - 1, -2, METAL_U, 1);
        box(boss, 1 - b, 1 - b, -4, b - 1, b - 1, -3, METAL_U, 2);
        out.put("boss", boss);
        List<Quad> grip = new ArrayList<>();
        unwrap(grip, -1, -3, -1, 2, 6, 6, SMALL_U, 0);
        out.put("grip", grip);
        // The strap runs across the back above the grip, standing off the board so an arm goes through it.
        List<Quad> strap = new ArrayList<>();
        int arm = Math.min(5, s.w / 2 - 1), top = -Math.min(8, s.h / 2 - 2);
        box(strap, -arm, top, 1, arm, top + 2, 2, SMALL_U, STRAP_V);
        box(strap, -arm, top, -1, 1 - arm, top + 2, 1, SMALL_U, STRAP_V);
        box(strap, arm - 1, top, -1, arm, top + 2, 1, SMALL_U, STRAP_V);
        out.put("strap", strap);
        return out;
    }

    /** The front and back of the column {@code x}: the plate one texel deep, the rim a texel proud of its front. */
    private static float[] depth(int x, int w, int bow, boolean rim) {
        float back = x <= bow || x > w - bow ? 1f : 0f;
        return new float[]{(rim ? -3f : -2f) + back, -1f + back};
    }

    /** One texel of the front (normal -1) or the back (1). */
    private static Quad flat(float x, float y, float z, int u, int v, int n, float shade) {
        float[] a = {x, y, z, u, v}, b = {x + 1, y, z, u + 1, v}, c = {x + 1, y + 1, z, u + 1, v + 1}, d = {x, y + 1, z, u, v + 1};
        return new Quad(n < 0 ? new float[][]{b, a, d, c} : new float[][]{a, b, c, d}, 0, 0, n, shade);
    }

    /**
     * The side of a texel toward its neighbour, drawn where the neighbour (its depths {@code next}, null for none) leaves it bare: in front of the
     * neighbour's front and behind its back. {@code at} is the side's place along its normal's axis, {@code from} to {@code to} its run along the other.
     */
    private static void side(List<Quad> out, float[] z, float[] next, float at, float from, float to, boolean alongY, int n, int u, int v, float shade) {
        if (next == null) {
            strip(out, z[0], z[1], at, from, to, alongY, n, u, v, shade);
            return;
        }
        if (z[0] < next[0])
            strip(out, z[0], Math.min(z[1], next[0]), at, from, to, alongY, n, u, v, shade);
        if (z[1] > next[1])
            strip(out, Math.max(z[0], next[1]), z[1], at, from, to, alongY, n, u, v, shade);
    }

    private static void strip(List<Quad> out, float z0, float z1, float at, float from, float to, boolean alongY, int n, int u, int v, float shade) {
        // one texel of the sheet for each texel of depth, so a deep edge is not one texel pulled long
        for (float z = z0; z < z1; z++) {
            float end = Math.min(z1, z + 1);
            float[] a = alongY ? new float[]{at, from, z, u, v} : new float[]{from, at, z, u, v};
            float[] b = alongY ? new float[]{at, to, z, u, v + 1} : new float[]{to, at, z, u + 1, v};
            float[] c = alongY ? new float[]{at, to, end, u + 1, v + 1} : new float[]{to, at, end, u + 1, v + 1};
            float[] d = alongY ? new float[]{at, from, end, u + 1, v} : new float[]{from, at, end, u, v + 1};
            out.add(new Quad(new float[][]{a, b, c, d}, alongY ? n : 0, alongY ? 0 : n, 0, shade));
        }
    }

    /** A box whose every face samples the sheet from (u, v), one texel a pixel. */
    private static void box(List<Quad> out, float x0, float y0, float z0, float x1, float y1, float z1, int u, int v) {
        float w = x1 - x0, h = y1 - y0, d = z1 - z0;
        face(out, new float[]{x1, y0, z0}, new float[]{-w, 0, 0}, new float[]{0, h, 0}, u, v, w, h, 0, 0, -1, LIT);
        face(out, new float[]{x0, y0, z1}, new float[]{w, 0, 0}, new float[]{0, h, 0}, u, v, w, h, 0, 0, 1, BODY);
        face(out, new float[]{x0, y0, z1}, new float[]{0, 0, -d}, new float[]{0, h, 0}, u, v, d, h, -1, 0, 0, LIT);
        face(out, new float[]{x1, y0, z0}, new float[]{0, 0, d}, new float[]{0, h, 0}, u, v, d, h, 1, 0, 0, DARK);
        face(out, new float[]{x0, y0, z1}, new float[]{w, 0, 0}, new float[]{0, 0, -d}, u, v, w, d, 0, -1, 0, LIT);
        face(out, new float[]{x0, y1, z0}, new float[]{w, 0, 0}, new float[]{0, 0, d}, u, v, w, d, 0, 1, 0, DARK);
    }

    /** A box textured with vanilla's box unwrap from (u, v): the handle, whose art is drawn for it. */
    private static void unwrap(List<Quad> out, float x, float y, float z, int w, int h, int d, int u, int v) {
        float x1 = x + w, y1 = y + h, z1 = z + d;
        face(out, new float[]{x, y, z1}, new float[]{w, 0, 0}, new float[]{0, 0, -d}, u + d, v, w, d, 0, -1, 0, LIT);
        face(out, new float[]{x, y1, z1}, new float[]{w, 0, 0}, new float[]{0, 0, -d}, u + d + w, v, w, d, 0, 1, 0, LIT);
        face(out, new float[]{x, y, z1}, new float[]{0, 0, -d}, new float[]{0, h, 0}, u, v + d, d, h, -1, 0, 0, LIT);
        face(out, new float[]{x, y, z}, new float[]{w, 0, 0}, new float[]{0, h, 0}, u + d, v + d, w, h, 0, 0, -1, LIT);
        face(out, new float[]{x1, y, z}, new float[]{0, 0, d}, new float[]{0, h, 0}, u + d + w, v + d, d, h, 1, 0, 0, LIT);
        face(out, new float[]{x1, y, z1}, new float[]{-w, 0, 0}, new float[]{0, h, 0}, u + 2 * d + w, v + d, w, h, 0, 0, 1, LIT);
    }

    /** A rectangle from {@code at}, its u side along {@code a} and its v side along {@code b}, sampling {@code uw} by {@code vh} texels. */
    private static void face(List<Quad> out, float[] at, float[] a, float[] b, float u, float v, float uw, float vh, int nx, int ny, int nz, float shade) {
        float[][] c = new float[4][];
        for (int i = 0; i < 4; i++) {
            float s = i == 1 || i == 2 ? 1 : 0, t = i >= 2 ? 1 : 0;
            c[i] = new float[]{at[0] + a[0] * s + b[0] * t, at[1] + a[1] * s + b[1] * t, at[2] + a[2] * s + b[2] * t, u + uw * s, v + vh * t};
        }
        out.add(new Quad(c, nx, ny, nz, shade));
    }

    private static void draw(List<Quad> quads, PoseStack.Pose pose, VertexConsumer out, int light, int argb) {
        for (Quad q : quads) {
            int colour = FastColor.ARGB32.color(255, Math.round(FastColor.ARGB32.red(argb) * q.shade), Math.round(FastColor.ARGB32.green(argb) * q.shade),
                    Math.round(FastColor.ARGB32.blue(argb) * q.shade));
            for (float[] c : q.corners)
                out.addVertex(pose, c[0] / 16f, c[1] / 16f, c[2] / 16f).setColor(colour).setUv(c[3] / SHEET_W, c[4] / SHEET_H)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, q.nx, q.ny, q.nz);
        }
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        if (io.github.soundgoodizerfan.feedback.client.combat.SurfBoard.hides(stack, context))
            return;
        GearBuild design = ModularStacks.build(stack);
        GearBuild.Fill face = design == null ? null : design.fill("face"), rim = design == null ? null : design.fill("rim"),
                grip = design == null ? null : design.fill("grip"), boss = design == null ? null : design.fill("boss"),
                strap = design == null ? null : design.fill("strap");
        int faceColour = colour(face, 0xFFFFFFFF), rimColour = colour(rim, faceColour);
        Shape shape = shape(face, rim);
        Map<String, List<Quad>> mesh = MESHES.computeIfAbsent(shape, ShieldRenderer::build);

        pose.pushPose();
        pose.scale(1f, -1f, -1f);
        int tall = shape.h + 2 * shape.rim;
        if (context == ItemDisplayContext.GUI && tall > SLOT_H) {
            float fit = SLOT_H / (float) tall;
            pose.scale(fit, fit, fit);
        }
        io.github.soundgoodizerfan.feedback.client.render.AttunedGlint.pass(buffers, stack.hasFoil(), source -> {
        VertexConsumer out = source.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PartTrace.frame(pose);
        PartTrace.part("face");
        draw(mesh.get("face"), pose.last(), out, light, faceColour);
        PartTrace.part("rim");
        draw(mesh.get("rim"), pose.last(), out, light, rimColour);
        // a shield with no grip of its own is held by a bare bar of the face's stuff
        PartTrace.part(grip == null ? null : "grip");
        draw(mesh.get("grip"), pose.last(), out, light, colour(grip, faceColour));
        if (boss != null) {
            PartTrace.part("boss");
            draw(mesh.get("boss"), pose.last(), out, light, colour(boss, rimColour));
        }
        if (strap != null) {
            PartTrace.part("strap");
            draw(mesh.get("strap"), pose.last(), out, light, colour(strap, faceColour));
        }
        PartTrace.part(null);
        });
        pose.popPose();
    }

    private static int colour(GearBuild.Fill part, int otherwise) {
        return part == null ? otherwise : 0xFF000000 | MaterialColors.of(part);
    }
}

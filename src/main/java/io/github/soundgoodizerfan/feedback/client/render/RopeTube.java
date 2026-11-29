// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.util.Mth;

/**
 * A rope or wire as a thin tube: two crossed ribbons along a polyline, drawn into a {@code RenderType.leash()} buffer (a triangle
 * strip with no culling), so it reads from every side. Every other segment is a shade darker, which gives the lay of a braid.
 */
public final class RopeTube {

    private RopeTube() {
    }

    /** A line from the pose's origin to the offset, hanging {@code sag} blocks at its middle. */
    public static void hanging(VertexConsumer vc, PoseStack.Pose pose, float dx, float dy, float dz, float sag, int segments, float half,
            int rgb, int light) {
        float[][] pts = new float[segments + 1][];
        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            pts[i] = new float[] { dx * t, dy * t - sag * 4f * t * (1f - t), dz * t };
        }
        tube(vc, pose, pts, half, rgb, light);
    }

    /** A closed ring of radius {@code r} in the plane facing +z, centred at (cx, cy, cz): a hand loop. */
    public static void ring(VertexConsumer vc, PoseStack.Pose pose, float cx, float cy, float cz, float r, float half, int rgb, int light) {
        int n = 10;
        float[][] pts = new float[n + 1][];
        for (int i = 0; i <= n; i++) {
            double a = Math.PI * 2 * i / n;
            pts[i] = new float[] { cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, cz };
        }
        tube(vc, pose, pts, half, rgb, light);
    }

    public static void tube(VertexConsumer vc, PoseStack.Pose pose, float[][] pts, float half, int rgb, int light) {
        for (int i = 0; i + 1 < pts.length; i++) {
            float[] a = pts[i], b = pts[i + 1];
            float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
            float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1e-5f)
                continue;
            dx /= len;
            dy /= len;
            dz /= len;
            // u is sideways to the run, v is at right angles to both; a vertical run falls back to the x axis for u.
            float ux = -dz, uy = 0f, uz = dx, ul = Mth.sqrt(ux * ux + uz * uz);
            if (ul < 1e-4f) {
                ux = 1f;
                uz = 0f;
            } else {
                ux /= ul;
                uz /= ul;
            }
            float vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
            int shade = i % 2 == 0 ? 255 : 205;
            int col = 0xFF000000 | (((rgb >> 16 & 0xFF) * shade / 255) << 16) | (((rgb >> 8 & 0xFF) * shade / 255) << 8) | ((rgb & 0xFF) * shade / 255);
            ribbon(vc, pose, a, b, ux * half, uy * half, uz * half, col, light);
            ribbon(vc, pose, a, b, vx * half, vy * half, vz * half, col, light);
        }
    }

    /** One quad as two triangles (the leash type is a triangle strip, so a degenerate pair joins separate quads). */
    private static void ribbon(VertexConsumer vc, PoseStack.Pose pose, float[] a, float[] b, float ox, float oy, float oz, int col, int light) {
        float[][] v = { { a[0] - ox, a[1] - oy, a[2] - oz }, { a[0] + ox, a[1] + oy, a[2] + oz }, { b[0] - ox, b[1] - oy, b[2] - oz },
                { b[0] + ox, b[1] + oy, b[2] + oz } };
        vertex(vc, pose, v[0], col, light);
        vertex(vc, pose, v[0], col, light);
        vertex(vc, pose, v[1], col, light);
        vertex(vc, pose, v[2], col, light);
        vertex(vc, pose, v[3], col, light);
        vertex(vc, pose, v[3], col, light);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float[] p, int col, int light) {
        vc.addVertex(pose, p[0], p[1], p[2]).setColor(col).setLight(light);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.space;

import java.util.Random;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The sky of the three destination worlds, drawn in place of vanilla's, from nothing but code: every figure here is a pure function of the
 * day time, the tick and a per-world seed, so two clients see the same sky and no art file is read (the two small textures are generated
 * once at start-up from seeded noise).
 * <ul>
 * <li><b>Acid cloud world</b>: thick sulfur haze, no stars through it, a dim orange smudge for a sun, two scrolling cloud decks, and
 * lightning on a seeded timetable that lights the deck from inside and draws a forked bolt.</li>
 * <li><b>Frozen moon</b>: airless, so the sky is black even at noon and the stars stay out in daylight, steady and sharp; a hard
 * sun with no atmosphere to scatter it; the Overworld hangs fixed in the sky (the moon keeps one face to it) as a turning cube whose
 * phase is whatever the sun does to it; a dusk dust glow and zodiacal cone.</li>
 * <li><b>Crystal world</b>: thin clear violet air full of ice-like crystal, so the sun carries a 22 degree halo, sundogs, a pillar and
 * prismatic rays; stars twinkle and glint; a meteor shower radiates from a fixed point; aurora curtains at night; high cirrus streaks; the
 * Overworld is an inner planet that swings out from the sun as an evening and morning star.</li>
 * </ul>
 * Directions are fixed in the world (the view matrix is only the camera's rotation) and the celestial group turns about the world Z axis as
 * vanilla's does, so the sun's path matches the day time everywhere. It reuses {@link GapSky}'s sphere helpers and its turning cube.
 * <p>
 * shortcut: stars and meshes are rebuilt through the Tesselator every frame, as {@link GapSky} does; upload once into a VertexBuffer if the
 * sky ever shows up in a profile.
 */
final class PlanetSky {
    private static final float R = GapSky.R;

    /** One world's figures: colours are 0xRRGGBB. */
    enum Look {
        // seed, fogDay, fogNight, zenithDay, zenithNight, sunset, sunsetGlow, scatter (how much daylight washes the stars out), twinkle, starScale, stars, bandStars
        ACID(0xAC1DL, 0xA4B045, 0x14170A, 0x7E8230, 0x0B0D05, 0xFF8A2A, 1.0f, 1.0f, 0.3f, 0.12f, 700, 0),
        MOON(0x300D5L, 0x161C28, 0x020306, 0x010204, 0x000000, 0x000000, 0.0f, 0.0f, 0.0f, 1.0f, 3600, 3800),
        CRYSTAL(0xC4157A1L, 0xB8A3FF, 0x0E0A24, 0x6C5CDC, 0x05031A, 0xFF70B8, 1.0f, 0.85f, 0.55f, 1.0f, 3000, 2600);

        final long seed;
        final float[] fogDay, fogNight, zenithDay, zenithNight, sunset;
        final float glow, scatter, twinkle, starScale;
        final int starCount, bandCount;
        float[] stars; // x, y, z, size, r, g, b, a, phase per star

        Look(long seed, int fogDay, int fogNight, int zenithDay, int zenithNight, int sunset, float glow, float scatter, float twinkle,
                float starScale, int starCount, int bandCount) {
            this.seed = seed;
            this.fogDay = rgb(fogDay);
            this.fogNight = rgb(fogNight);
            this.zenithDay = rgb(zenithDay);
            this.zenithNight = rgb(zenithNight);
            this.sunset = rgb(sunset);
            this.glow = glow;
            this.scatter = scatter;
            this.twinkle = twinkle;
            this.starScale = starScale;
            this.starCount = starCount;
            this.bandCount = bandCount;
        }

        /** The distant-terrain fog colour at day brightness {@code d} (0 night, 1 day); the dome's horizon is the same, so terrain melts into it. */
        Vec3 fog(float d) {
            return new Vec3(Mth.lerp(d, fogNight[0], fogDay[0]), Mth.lerp(d, fogNight[1], fogDay[1]), Mth.lerp(d, fogNight[2], fogDay[2]));
        }
    }

    private record Flash(float yaw, float power, int seed) {
    }

    /** One cloud deck: texture scale along each axis, drift per tick, colours by day and night, opacity. */
    private record Layer(float ku, float kv, float vu, float vv, int day, int night, float alpha) {
    }

    private static final Layer[] ACID_DECKS = { new Layer(1.3f, 1.3f, 0.0007f, 0.0003f, 0xD2B44A, 0x2A2410, 0.7f),
            new Layer(2.6f, 2.6f, 0.0016f, -0.0006f, 0xA08A32, 0x14110A, 0.88f) };
    private static final Layer[] CRYSTAL_DECKS = { new Layer(0.5f, 2.0f, 0.0004f, 0.0002f, 0xF0E6FF, 0x3C3070, 0.34f) };

    private static final Vector3f MOON_EARTH = GapSky.dir(60f, 30f);
    private static final Vector3f METEOR_RADIANT = GapSky.dir(200f, 38f);
    /** Days an inner planet takes to swing from one side of the sun to the other and back. */
    private static final float INNER_PERIOD_DAYS = 5f;
    private static final float INNER_MAX_ELONGATION_DEG = 38f;

    private static ResourceLocation cloudTexture, earthTexture;

    private PlanetSky() {
    }

    // ---- frame ----

    static void render(Look look, ClientLevel level, Matrix4f view, float time, float partial) {
        ensureTextures();
        if (look.stars == null)
            look.stars = buildStars(look);
        float angle = level.getTimeOfDay(partial) * Mth.TWO_PI;
        float day = Mth.clamp(Mth.cos(angle) * 2f + 0.5f, 0f, 1f);
        float rain = level.getRainLevel(partial), thunder = level.getThunderLevel(partial);
        Vector3f sun = new Vector3f(-Mth.sin(angle), Mth.cos(angle), 0f);
        float sunVis = Mth.clamp((sun.y + 0.1f) * 4f, 0f, 1f);
        Matrix4f celestial = new Matrix4f(view).rotateZ(angle);
        Flash flash = look == Look.ACID ? flash(look, time, thunder) : null;

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();

        // The dome.
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        dome(b, view, look, day, sun);
        BufferUploader.drawWithShader(b.buildOrThrow());

        // Light that adds.
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float starVis = Math.max(0f, 1f - look.scatter * day) * look.starScale * (1f - rain * 0.7f);
        stars(b, celestial, look, time, starVis);
        switch (look) {
            case ACID -> {
                glow(b, view, sun, 40f, 1f, 0.62f, 0.2f, 0.38f * sunVis);
                if (flash != null) {
                    glow(b, view, GapSky.dir(flash.yaw, 12f), 55f, 1f, 0.95f, 0.65f, 0.5f * flash.power);
                    if (flash.power > 0.5f)
                        bolt(b, view, flash);
                }
            }
            case MOON -> {
                glow(b, view, sun, 16f, 1f, 0.96f, 0.85f, 0.22f * sunVis);
                glow(b, view, sun, 6.5f, 1f, 1f, 0.95f, 0.5f * sunVis);
                dust(b, view, sun);
            }
            case CRYSTAL -> {
                glow(b, view, sun, 26f, 1f, 0.85f, 1f, 0.3f * sunVis);
                float night = 1f - day;
                aurora(b, view, time, night * night * (0.65f + 0.35f * Mth.sin(time * 0.004f)));
                meteors(b, view, look, time, Math.max(0f, night * 1.1f - 0.1f));
                halo(b, view, sun, time, sunVis * Math.min(1f, day * 1.4f));
            }
        }
        BufferUploader.drawWithShader(b.buildOrThrow());

        // Sprites.
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        if (look == Look.MOON)
            GapSky.cube(view, earthTexture, MOON_EARTH, 8f, false, time * 0.004f, sun, 0.1f);
        else if (look == Look.CRYSTAL)
            GapSky.cube(view, earthTexture, inner(level, sun), 1f, false, time * 0.01f, sun, 0.08f);
        if (look != Look.ACID && sun.y > -0.2f) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            float half = look == Look.MOON ? 5f : 7f;
            square(b, view, sun, half, look == Look.MOON ? 0xFFFFE9B0 : 0xFFFFD6F0);
            square(b, view, sun, half * 0.7f, 0xFFFFFFF4);
            BufferUploader.drawWithShader(b.buildOrThrow());
        }

        // Cloud decks over it, lit from within by the day or the lightning.
        Layer[] decks = look == Look.ACID ? ACID_DECKS : look == Look.CRYSTAL ? CRYSTAL_DECKS : null;
        if (decks != null) {
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, cloudTexture);
            for (Layer layer : decks)
                deck(look, view, layer, time, day, flash, rain);
        }

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    // ---- dome ----

    private static final float[] DOME_PITCH = { -90f, -40f, -12f, -3f, 0f, 3f, 8f, 16f, 28f, 45f, 65f, 90f };
    private static final int DOME_SEGS = 48;

    /** Zenith to horizon gradient in the fog's colour, with a warm band round the sun's bearing while it is low. */
    private static void dome(BufferBuilder b, Matrix4f m, Look look, float day, Vector3f sun) {
        float hl = (float) Math.sqrt(sun.x * sun.x + sun.z * sun.z);
        float shx = hl < 1e-4f ? 1f : sun.x / hl, shz = hl < 1e-4f ? 0f : sun.z / hl;
        float low = (float) Math.pow(Math.max(0f, 1f - Math.abs(sun.y) / 0.28f), 1.5) * look.glow;
        for (int i = 0; i < DOME_PITCH.length - 1; i++)
            for (int s = 0; s < DOME_SEGS; s++) {
                float ya = s * 360f / DOME_SEGS, yb = (s + 1) * 360f / DOME_SEGS;
                int a0 = domeColour(look, day, low, shx, shz, ya, DOME_PITCH[i]), b0 = domeColour(look, day, low, shx, shz, yb, DOME_PITCH[i]);
                int a1 = domeColour(look, day, low, shx, shz, ya, DOME_PITCH[i + 1]), b1 = domeColour(look, day, low, shx, shz, yb, DOME_PITCH[i + 1]);
                GapSky.vert(b, m, GapSky.dir(ya, DOME_PITCH[i]), a0);
                GapSky.vert(b, m, GapSky.dir(yb, DOME_PITCH[i]), b0);
                GapSky.vert(b, m, GapSky.dir(yb, DOME_PITCH[i + 1]), b1);
                GapSky.vert(b, m, GapSky.dir(ya, DOME_PITCH[i + 1]), a1);
            }
    }

    private static int domeColour(Look look, float day, float low, float shx, float shz, float yaw, float pitch) {
        Vec3 hz = look.fog(day);
        float t = pitch <= 0f ? 0f : (float) Math.pow(Math.sin(Math.toRadians(pitch)), 0.55);
        float under = pitch < 0f ? 1f - 0.5f * Math.min(1f, -pitch / 40f) : 1f;
        float[] c = new float[3];
        float[] hzf = { (float) hz.x, (float) hz.y, (float) hz.z };
        float[] zen = { Mth.lerp(day, look.zenithNight[0], look.zenithDay[0]), Mth.lerp(day, look.zenithNight[1], look.zenithDay[1]),
                Mth.lerp(day, look.zenithNight[2], look.zenithDay[2]) };
        float az = (float) Math.max(0.0, Math.sin(Math.toRadians(yaw)) * shx - Math.cos(Math.toRadians(yaw)) * shz);
        float warm = low * (0.15f + 0.85f * az * az * az) * (float) Math.exp(-Math.abs(pitch) / 14.0);
        for (int k = 0; k < 3; k++)
            c[k] = Math.min(1f, (Mth.lerp(t, hzf[k], zen[k])) * under + look.sunset[k] * warm * 0.9f);
        return GapSky.argb(1f, c[0], c[1], c[2]);
    }

    // ---- stars ----

    private static float[] buildStars(Look look) {
        Random rnd = new Random(look.seed);
        int total = look.starCount + look.bandCount;
        float[] out = new float[total * 9];
        Vector3f n = look == Look.CRYSTAL ? new Vector3f(-0.5f, 0.6f, 0.62f).normalize() : new Vector3f(0.35f, 0.8f, 0.5f).normalize();
        Vector3f e1 = new Vector3f(n).cross(0f, 1f, 0f).normalize();
        Vector3f e2 = new Vector3f(n).cross(e1).normalize();
        int[] tints = look == Look.CRYSTAL ? new int[] { 0xFFF0C8F0, 0xFFC8E8FF, 0xFFE0D0FF, 0xFFFFFFFF, 0xFFFFB8E0 }
                : new int[] { 0xFFB4C8FF, 0xFFFFFFFF, 0xFFFFF0D2, 0xFFFFC8A0 };
        for (int i = 0; i < total; i++) {
            Vector3f d;
            float bright;
            if (i < look.starCount) {
                d = new Vector3f(rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1, rnd.nextFloat() * 2 - 1);
                if (d.lengthSquared() > 1f || d.lengthSquared() < 1e-4f) {
                    i--;
                    continue;
                }
                d.normalize();
                bright = (float) (Math.pow(rnd.nextFloat(), 3) * 0.8 + 0.2);
            } else {
                // A great circle thickened by a bell, thickest toward one side: the galaxy edge on.
                double t = rnd.nextDouble() * Math.PI * 2;
                double thick = 0.09 * (0.75 + 0.5 * Math.cos(t));
                d = new Vector3f(e1).mul((float) Math.cos(t)).add(new Vector3f(e2).mul((float) Math.sin(t)))
                        .add(new Vector3f(n).mul((float) (rnd.nextGaussian() * thick))).normalize();
                bright = 0.15f + rnd.nextFloat() * 0.35f;
            }
            int c = tints[rnd.nextInt(tints.length)];
            int o = i * 9;
            out[o] = d.x;
            out[o + 1] = d.y;
            out[o + 2] = d.z;
            out[o + 3] = (0.15f + 0.4f * bright) * (look == Look.MOON ? 1.2f : 1f);
            out[o + 4] = (c >> 16 & 255) / 255f;
            out[o + 5] = (c >> 8 & 255) / 255f;
            out[o + 6] = (c & 255) / 255f;
            out[o + 7] = Math.min(1f, bright);
            out[o + 8] = rnd.nextFloat();
        }
        return out;
    }

    private static void stars(BufferBuilder b, Matrix4f m, Look look, float time, float vis) {
        if (vis <= 0.01f)
            return;
        float[] st = look.stars;
        for (int o = 0, i = 0; o < st.length; o += 9, i++) {
            float dx = st[o], dy = st[o + 1], dz = st[o + 2], s = st[o + 3], phase = st[o + 8];
            float tw = 1f - look.twinkle + look.twinkle * (0.5f + 0.5f * Mth.sin(time * 0.35f + phase * Mth.TWO_PI));
            float alpha = st[o + 7] * vis * tw;
            // r = d x up, u = d x r
            float rx = -dz, rz = dx, rl = (float) Math.sqrt(rx * rx + rz * rz);
            if (rl < 1e-4f) {
                rx = 1f;
                rz = 0f;
            } else {
                rx /= rl;
                rz /= rl;
            }
            float ux = dy * rz, uy = dz * rx - dx * rz, uz = -dy * rx;
            point(b, m, dx, dy, dz, rx, 0f, rz, ux, uy, uz, s, s, GapSky.argb(alpha, st[o + 4], st[o + 5], st[o + 6]));
            if (look == Look.CRYSTAL && i % 23 == 0) {
                float g = (float) Math.pow(Math.max(0f, Mth.sin(time * 0.08f + phase * Mth.TWO_PI)), 6);
                if (g > 0.02f) {
                    int c = GapSky.argb(Math.min(1f, g * 0.8f * vis), st[o + 4], st[o + 5], st[o + 6]);
                    point(b, m, dx, dy, dz, rx, 0f, rz, ux, uy, uz, s * 6f, s * 0.22f, c);
                    point(b, m, dx, dy, dz, rx, 0f, rz, ux, uy, uz, s * 0.22f, s * 6f, c);
                }
            }
        }
    }

    /** A quad at bearing d, {@code hr} wide along r and {@code hu} tall along u. */
    private static void point(BufferBuilder b, Matrix4f m, float dx, float dy, float dz, float rx, float ry, float rz, float ux, float uy, float uz,
            float hr, float hu, int c) {
        float cx = dx * R, cy = dy * R, cz = dz * R;
        b.addVertex(m, cx - rx * hr - ux * hu, cy - ry * hr - uy * hu, cz - rz * hr - uz * hu).setColor(c);
        b.addVertex(m, cx + rx * hr - ux * hu, cy + ry * hr - uy * hu, cz + rz * hr - uz * hu).setColor(c);
        b.addVertex(m, cx + rx * hr + ux * hu, cy + ry * hr + uy * hu, cz + rz * hr + uz * hu).setColor(c);
        b.addVertex(m, cx - rx * hr + ux * hu, cy - ry * hr + uy * hu, cz - rz * hr + uz * hu).setColor(c);
    }

    // ---- glows and shapes ----

    /** A soft disc of light at bearing c, {@code radius} blocks across at the sky's radius: bright core, long falloff. */
    private static void glow(BufferBuilder b, Matrix4f m, Vector3f c, float radius, float r, float g, float bl, float a) {
        if (a <= 0.003f)
            return;
        Vector3f s = GapSky.side(c), u = new Vector3f(c).cross(s);
        int seg = 20;
        int core = GapSky.argb(a, r, g, bl), mid = GapSky.argb(a * 0.28f, r, g, bl), edge = GapSky.argb(0f, r, g, bl);
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            Vector3f m0 = ringPoint(c, s, u, radius * 0.45f, a0), m1 = ringPoint(c, s, u, radius * 0.45f, a1);
            Vector3f o0 = ringPoint(c, s, u, radius, a0), o1 = ringPoint(c, s, u, radius, a1);
            put(b, m, c.x * R, c.y * R, c.z * R, core);
            put(b, m, m0.x, m0.y, m0.z, mid);
            put(b, m, m1.x, m1.y, m1.z, mid);
            put(b, m, m1.x, m1.y, m1.z, mid);
            put(b, m, m0.x, m0.y, m0.z, mid);
            put(b, m, o0.x, o0.y, o0.z, edge);
            put(b, m, o1.x, o1.y, o1.z, edge);
            put(b, m, m1.x, m1.y, m1.z, mid);
        }
    }

    /** The point {@code radius} blocks from bearing c, at angle {@code ang} round it, in blocks from the camera. */
    private static Vector3f ringPoint(Vector3f c, Vector3f s, Vector3f u, float radius, float ang) {
        float cs = Mth.cos(ang) * radius, sn = Mth.sin(ang) * radius;
        return new Vector3f(c.x * R + s.x * cs + u.x * sn, c.y * R + s.y * cs + u.y * sn, c.z * R + s.z * cs + u.z * sn);
    }

    private static void put(BufferBuilder b, Matrix4f m, float x, float y, float z, int colour) {
        b.addVertex(m, x, y, z).setColor(colour);
    }

    /** A flat square facing the camera. */
    private static void square(BufferBuilder b, Matrix4f m, Vector3f c, float half, int colour) {
        Vector3f s = GapSky.side(c).mul(half), u = new Vector3f(c).cross(GapSky.side(c)).mul(half);
        float cx = c.x * R, cy = c.y * R, cz = c.z * R;
        put(b, m, cx - s.x - u.x, cy - s.y - u.y, cz - s.z - u.z, colour);
        put(b, m, cx + s.x - u.x, cy + s.y - u.y, cz + s.z - u.z, colour);
        put(b, m, cx + s.x + u.x, cy + s.y + u.y, cz + s.z + u.z, colour);
        put(b, m, cx - s.x + u.x, cy - s.y + u.y, cz - s.z + u.z, colour);
    }

    /** A strip from bearing d0 to d1, {@code half} blocks to each side, colour fading from c0 to c1. */
    private static void strip(BufferBuilder b, Matrix4f m, Vector3f d0, Vector3f d1, float half, int c0, int c1) {
        Vector3f w = new Vector3f(d1).sub(d0).cross(d0).normalize().mul(half);
        put(b, m, d0.x * R - w.x, d0.y * R - w.y, d0.z * R - w.z, c0);
        put(b, m, d0.x * R + w.x, d0.y * R + w.y, d0.z * R + w.z, c0);
        put(b, m, d1.x * R + w.x, d1.y * R + w.y, d1.z * R + w.z, c1);
        put(b, m, d1.x * R - w.x, d1.y * R - w.y, d1.z * R - w.z, c1);
    }

    private static Vector3f around(Vector3f axis, Vector3f e1, Vector3f e2, float theta, float phi) {
        float ct = Mth.cos(theta), st = Mth.sin(theta), cp = Mth.cos(phi), sp = Mth.sin(phi);
        return new Vector3f(axis.x * ct + (e1.x * cp + e2.x * sp) * st, axis.y * ct + (e1.y * cp + e2.y * sp) * st,
                axis.z * ct + (e1.z * cp + e2.z * sp) * st).normalize();
    }

    // ---- acid: lightning ----

    /** The flash of this moment, if any: a seeded timetable of one candidate per slot, a double pulse then a decay. */
    private static Flash flash(Look look, float time, float thunder) {
        final float slotLen = 40f;
        int slot = (int) Math.floor(time / slotLen);
        int h = hash(slot, (int) look.seed);
        if (Math.floorMod(h, 100) >= 22 + (int) (40 * thunder))
            return null;
        float dt = time - slot * slotLen - Math.floorMod(h >> 8, 24);
        float p = dt < 0f ? 0f : dt < 2f ? 1f : dt < 4f ? 0.25f : dt < 6f ? 0.85f : dt < 14f ? 0.85f * (1f - (dt - 6f) / 8f) : 0f;
        return p <= 0f ? null : new Flash(Math.floorMod(h >> 16, 360), p, h);
    }

    /** A forked bolt from under the deck to the horizon at the flash's bearing. */
    private static void bolt(BufferBuilder b, Matrix4f m, Flash f) {
        Random r = new Random(f.seed);
        float yaw = f.yaw, pitch = 34f;
        for (int i = 0; i < 9; i++) {
            float ny = yaw + (r.nextFloat() - 0.5f) * 5f, np = pitch - 3.6f;
            float w = 0.45f * (1f - i / 14f);
            int c0 = GapSky.argb(f.power, 1f, 0.97f, 0.8f), c1 = GapSky.argb(f.power * 0.9f, 1f, 0.95f, 0.7f);
            strip(b, m, GapSky.dir(yaw, pitch), GapSky.dir(ny, np), w, c0, c1);
            if (i == 3 || i == 5) {
                float by = ny + (r.nextBoolean() ? 1 : -1) * (3f + r.nextFloat() * 3f), bp = np - 6f - r.nextFloat() * 4f;
                strip(b, m, GapSky.dir(ny, np), GapSky.dir(by, bp), w * 0.55f, c1, GapSky.argb(0f, 1f, 0.95f, 0.7f));
            }
            yaw = ny;
            pitch = np;
        }
    }

    // ---- acid and crystal: decks ----

    private static final float[] DECK_PITCH = { 1.5f, 3f, 5f, 8f, 12f, 17f, 24f, 33f, 45f, 60f, 75f, 90f };
    private static final int DECK_SEGS = 56;

    private static void deck(Look look, Matrix4f m, Layer l, float time, float day, Flash fl, float rain) {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float du = (time * l.vu) % 1f, dv = (time * l.vv) % 1f;
        for (int i = 0; i < DECK_PITCH.length - 1; i++)
            for (int s = 0; s < DECK_SEGS; s++) {
                float ya = s * 360f / DECK_SEGS, yb = (s + 1) * 360f / DECK_SEGS;
                deckVertex(b, m, look, l, ya, DECK_PITCH[i], du, dv, day, fl, rain);
                deckVertex(b, m, look, l, yb, DECK_PITCH[i], du, dv, day, fl, rain);
                deckVertex(b, m, look, l, yb, DECK_PITCH[i + 1], du, dv, day, fl, rain);
                deckVertex(b, m, look, l, ya, DECK_PITCH[i + 1], du, dv, day, fl, rain);
            }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    private static void deckVertex(BufferBuilder b, Matrix4f m, Look look, Layer l, float yaw, float pitch, float du, float dv, float day, Flash fl,
            float rain) {
        Vector3f d = GapSky.dir(yaw, pitch);
        float inv = 1f / Math.max(0.02f, d.y);
        float u = d.x * inv * l.ku + du, v = d.z * inv * l.kv + dv;
        float[] dayC = rgb(l.day), nightC = rgb(l.night);
        float lit = 1f, add = 0f;
        if (fl != null) {
            float w = 0.3f + 0.7f * (float) Math.pow(Math.cos(Math.toRadians(yaw - fl.yaw) / 2.0), 2);
            lit += fl.power * 2.4f * w;
            add = 0.25f * fl.power * w;
        }
        float fade = Mth.clamp(pitch / 14f, 0f, 1f);
        float alpha = l.alpha * fade * (look == Look.ACID ? 0.9f + 0.1f * rain : 1f);
        b.addVertex(m, d.x * R, d.y * R, d.z * R).setUv(u, v).setColor(Math.min(1f, Mth.lerp(day, nightC[0], dayC[0]) * lit + add),
                Math.min(1f, Mth.lerp(day, nightC[1], dayC[1]) * lit + add * 0.95f), Math.min(1f, Mth.lerp(day, nightC[2], dayC[2]) * lit + add * 0.7f),
                alpha);
    }

    // ---- moon: dust ----

    /** The dusk and dawn glow of levitated dust along the horizon, and the zodiacal cone rising from the sun's bearing. */
    private static void dust(BufferBuilder b, Matrix4f m, Vector3f sun) {
        float g = Mth.clamp(1f - Math.abs(sun.y + 0.05f) / 0.25f, 0f, 1f);
        g *= g;
        if (g <= 0.01f)
            return;
        float yaw = (float) Math.toDegrees(Math.atan2(sun.x, -sun.z));
        for (int s = 0; s < 36; s++) {
            float ya = s * 10f, yb = ya + 10f;
            float fa = Mth.cos((float) Math.toRadians(ya - yaw)), fb = Mth.cos((float) Math.toRadians(yb - yaw));
            float aa = 0.22f * g * (0.4f + 0.6f * Math.max(0f, fa) * Math.max(0f, fa)), ab = 0.22f * g * (0.4f + 0.6f * Math.max(0f, fb) * Math.max(0f, fb));
            GapSky.vert(b, m, GapSky.dir(ya, 0f), GapSky.tint(aa, 0xFFE9C8));
            GapSky.vert(b, m, GapSky.dir(yb, 0f), GapSky.tint(ab, 0xFFE9C8));
            GapSky.vert(b, m, GapSky.dir(yb, 6f), GapSky.tint(0f, 0xFFE9C8));
            GapSky.vert(b, m, GapSky.dir(ya, 6f), GapSky.tint(0f, 0xFFE9C8));
        }
        GapSky.vert(b, m, GapSky.dir(yaw - 18f, 0f), GapSky.tint(0.16f * g, 0xFFE6BE));
        GapSky.vert(b, m, GapSky.dir(yaw + 18f, 0f), GapSky.tint(0.16f * g, 0xFFE6BE));
        GapSky.vert(b, m, GapSky.dir(yaw + 3f, 45f), GapSky.tint(0f, 0xFFE6BE));
        GapSky.vert(b, m, GapSky.dir(yaw - 3f, 45f), GapSky.tint(0f, 0xFFE6BE));
    }

    // ---- crystal: halo, aurora, meteors, inner planet ----

    /** Ice-crystal optics round the sun: a 22 degree ring graded red to violet, a fainter 46 degree one, sundogs, a pillar and rays. */
    private static void halo(BufferBuilder b, Matrix4f m, Vector3f sun, float time, float vis) {
        if (vis <= 0.01f)
            return;
        Vector3f e1 = GapSky.side(sun), e2 = new Vector3f(sun).cross(e1).normalize();
        ring(b, m, sun, e1, e2, new float[] { 20f, 21.5f, 22.5f, 23.5f, 25f },
                new int[] { GapSky.tint(0f, 0xFF5050), GapSky.tint(0.22f * vis, 0xFF5A4A), GapSky.tint(0.15f * vis, 0x7CFF8A),
                        GapSky.tint(0.2f * vis, 0x6A8CFF), GapSky.tint(0f, 0xB060FF) });
        ring(b, m, sun, e1, e2, new float[] { 44f, 46f, 48f }, new int[] { GapSky.tint(0f, 0xB0A0FF), GapSky.tint(0.07f * vis, 0xC8B8FF), GapSky.tint(0f, 0xB0A0FF) });
        float elev = (float) Math.toDegrees(Math.asin(Mth.clamp(sun.y, -1f, 1f)));
        float yaw = (float) Math.toDegrees(Math.atan2(sun.x, -sun.z));
        float spread = 22f / Math.max(0.35f, Mth.cos((float) Math.toRadians(elev)));
        for (int side = -1; side <= 1; side += 2) {
            Vector3f dog = new Vector3f(sun).rotateY((float) Math.toRadians(side * spread));
            glow(b, m, dog, 5.5f, 1f, 0.9f, 0.8f, 0.5f * vis);
            glow(b, m, dog, 2.2f, 1f, 1f, 1f, 0.7f * vis);
        }
        if (sun.y < 0.45f) {
            float pv = vis * Mth.clamp((0.45f - sun.y) * 3f, 0f, 1f);
            strip(b, m, sun, GapSky.dir(yaw, elev + 24f), 1.2f, GapSky.tint(0.4f * pv, 0xFFE0F0), GapSky.tint(0f, 0xFFE0F0));
            strip(b, m, sun, GapSky.dir(yaw, elev - 14f), 1.2f, GapSky.tint(0.4f * pv, 0xFFE0F0), GapSky.tint(0f, 0xFFE0F0));
        }
        int rays = 14;
        for (int i = 0; i < rays; i++) {
            float phi = i * Mth.TWO_PI / rays + time * 0.0006f, w = 0.11f;
            int c = GapSky.tint(0.12f * vis, hue(i / (float) rays));
            int tip = GapSky.tint(0f, hue(i / (float) rays));
            Vector3f l = around(sun, e1, e2, (float) Math.toRadians(26), phi - w), r = around(sun, e1, e2, (float) Math.toRadians(26), phi + w);
            put(b, m, sun.x * R, sun.y * R, sun.z * R, c);
            put(b, m, l.x * R, l.y * R, l.z * R, tip);
            put(b, m, r.x * R, r.y * R, r.z * R, tip);
            put(b, m, r.x * R, r.y * R, r.z * R, tip);
        }
    }

    private static void ring(BufferBuilder b, Matrix4f m, Vector3f axis, Vector3f e1, Vector3f e2, float[] deg, int[] col) {
        int segs = 72;
        for (int s = 0; s < segs; s++) {
            float p0 = s * Mth.TWO_PI / segs, p1 = (s + 1) * Mth.TWO_PI / segs;
            for (int k = 0; k < deg.length - 1; k++) {
                float t0 = (float) Math.toRadians(deg[k]), t1 = (float) Math.toRadians(deg[k + 1]);
                GapSky.vert(b, m, around(axis, e1, e2, t0, p0), col[k]);
                GapSky.vert(b, m, around(axis, e1, e2, t0, p1), col[k]);
                GapSky.vert(b, m, around(axis, e1, e2, t1, p1), col[k + 1]);
                GapSky.vert(b, m, around(axis, e1, e2, t1, p0), col[k + 1]);
            }
        }
    }

    /** Three curtains of light standing on the horizon, swaying; bright pink at the foot, cyan in the middle, fading to violet. */
    private static void aurora(BufferBuilder b, Matrix4f m, float time, float vis) {
        if (vis <= 0.02f)
            return;
        float[] y0 = { 20f, 150f, 250f }, span = { 80f, 70f, 90f }, base = { 7f, 10f, 6f };
        int n = 40;
        for (int c = 0; c < 3; c++)
            for (int i = 0; i < n; i++) {
                float ya = y0[c] + span[c] * i / n, yb = y0[c] + span[c] * (i + 1) / n;
                float ha = curtain(c, ya, time), hb = curtain(c, yb, time);
                float sa = 0.55f + 0.45f * Mth.sin(ya * 0.21f + time * 0.03f + c * 2f);
                float edge = Math.min(1f, Math.min(i + 1, n - i) / 6f);
                float a = 0.5f * vis * sa * edge;
                Vector3f f0 = GapSky.dir(ya, base[c]), f1 = GapSky.dir(yb, base[c]);
                Vector3f m0 = GapSky.dir(ya, base[c] + ha * 0.45f), m1 = GapSky.dir(yb, base[c] + hb * 0.45f);
                Vector3f t0 = GapSky.dir(ya, base[c] + ha), t1 = GapSky.dir(yb, base[c] + hb);
                int foot = GapSky.tint(a, 0xFF70D0), mid = GapSky.tint(a * 0.7f, 0x66FFD0), top = GapSky.tint(0f, 0x9A6BFF);
                GapSky.vert(b, m, f0, foot);
                GapSky.vert(b, m, f1, foot);
                GapSky.vert(b, m, m1, mid);
                GapSky.vert(b, m, m0, mid);
                GapSky.vert(b, m, m0, mid);
                GapSky.vert(b, m, m1, mid);
                GapSky.vert(b, m, t1, top);
                GapSky.vert(b, m, t0, top);
            }
    }

    private static float curtain(int c, float yaw, float time) {
        return 14f + 10f * Mth.sin(yaw * 0.09f + time * 0.012f + c) + 6f * Mth.sin(yaw * 0.23f - time * 0.02f + 2f * c);
    }

    /** A shower: every meteor is a streak leaving one fixed radiant, on a seeded timetable. */
    private static void meteors(BufferBuilder b, Matrix4f m, Look look, float time, float vis) {
        if (vis <= 0.02f)
            return;
        final float slotLen = 26f, life = 14f;
        Vector3f e1 = GapSky.side(METEOR_RADIANT), e2 = new Vector3f(METEOR_RADIANT).cross(e1).normalize();
        int slot0 = (int) Math.floor(time / slotLen);
        for (int slot = slot0 - 1; slot <= slot0; slot++) {
            int h = hash(slot, (int) look.seed ^ 0x5EED);
            if (Math.floorMod(h, 10) >= 6)
                continue;
            float t = (time - slot * slotLen - Math.floorMod(h >> 4, 12)) / life;
            if (t < 0f || t > 1.35f)
                continue;
            boolean big = Math.floorMod(h >> 9, 9) == 0;
            float theta0 = (float) Math.toRadians(6 + Math.floorMod(h >> 13, 30));
            float phi = (float) Math.toRadians(Math.floorMod(h >> 20, 360));
            float len = (float) Math.toRadians((14 + Math.floorMod(h >> 7, 16)) * (big ? 1.8f : 0.8f));
            Vector3f head = around(METEOR_RADIANT, e1, e2, theta0 + len * Math.min(t, 1f), phi);
            Vector3f tail = around(METEOR_RADIANT, e1, e2, theta0 + len * Math.max(0f, t - 0.4f), phi);
            float a = vis * (t < 1f ? Math.min(1f, t * 4f) : (1.35f - t) / 0.35f);
            int tint = big ? 0x9CFFD8 : 0xE6E0FF;
            strip(b, m, tail, head, big ? 0.4f : 0.18f, GapSky.tint(0f, tint), GapSky.tint(a, tint));
        }
    }

    /** The Overworld as an inner planet: swings out from the sun and back, so it is an evening star, then lost in the glare, then a morning star. */
    private static Vector3f inner(ClientLevel level, Vector3f sun) {
        float days = (float) (level.getDayTime() / 24000.0);
        float e = (float) Math.toRadians(INNER_MAX_ELONGATION_DEG) * Mth.sin(Mth.TWO_PI * days / INNER_PERIOD_DAYS);
        Vector3f east = new Vector3f(0f, 1f, 0f).cross(sun);
        if (east.lengthSquared() < 1e-6f)
            east.set(0f, 0f, 1f);
        east.normalize();
        return new Vector3f(sun).mul(Mth.cos(e)).add(east.mul(Mth.sin(e))).normalize();
    }

    // ---- generated textures ----

    private static void ensureTextures() {
        if (cloudTexture != null)
            return;
        cloudTexture = register("sky/clouds", cloudImage(), true);
        earthTexture = register("sky/earth", earthImage(), false);
    }

    private static ResourceLocation register(String name, NativeImage image, boolean smooth) {
        ResourceLocation id = Feedback.id(name);
        DynamicTexture texture = new DynamicTexture(image);
        if (smooth)
            texture.setFilter(true, false);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return id;
    }

    /** 128 square tiling cloud noise: white, lighter on top, opaque where the noise is high. Tinted per deck by vertex colour. */
    private static NativeImage cloudImage() {
        int size = 128;
        NativeImage img = new NativeImage(size, size, false);
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                float n = fbm(x / (float) size * 6f, y / (float) size * 6f, 6, 4, 11);
                float shade = fbm(x / (float) size * 6f + 0.35f, y / (float) size * 6f + 0.35f, 6, 4, 11);
                float alpha = smooth(0.4f, 0.75f, n);
                float l = Mth.clamp(0.62f + (n - shade) * 2.2f, 0.35f, 1f);
                int v = Math.round(l * 255f);
                img.setPixelRGBA(x, y, (Math.round(alpha * 255f) << 24) | (v << 16) | (v << 8) | v);
            }
        return img;
    }

    /** 32 square map of the Overworld seen from space: ocean, two kinds of land, polar ice and dithered cloud. */
    private static NativeImage earthImage() {
        int size = 32;
        NativeImage img = new NativeImage(size, size, false);
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                float n = fbm(x / (float) size * 3f, y / (float) size * 3f, 1024, 4, 29);
                int rgb;
                if (n > 0.64f)
                    rgb = 0x9A8452;
                else if (n > 0.52f)
                    rgb = 0x4F9440;
                else
                    rgb = n < 0.35f ? 0x1F4A9A : 0x2B5FB5;
                if (y < 3 || y > size - 4)
                    rgb = 0xEAF2FF;
                float c = fbm(x / (float) size * 4f + 7f, y / (float) size * 4f + 3f, 1024, 3, 53);
                if (c > 0.68f || (c > 0.6f && ((x + y) & 1) == 0))
                    rgb = 0xFFFFFF;
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, bl = rgb & 255;
                img.setPixelRGBA(x, y, 0xFF000000 | (bl << 16) | (g << 8) | r);
            }
        return img;
    }

    /** Value noise that tiles every {@code period} lattice cells, summed over octaves, in 0..1. */
    private static float fbm(float x, float y, int period, int octaves, int seed) {
        float sum = 0f, amp = 0.5f, norm = 0f;
        int p = period;
        float fx = x, fy = y;
        for (int o = 0; o < octaves; o++) {
            sum += amp * vnoise(fx, fy, p, seed + o);
            norm += amp;
            amp *= 0.5f;
            fx *= 2f;
            fy *= 2f;
            p *= 2;
        }
        return sum / norm;
    }

    private static float vnoise(float x, float y, int period, int seed) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        float tx = x - x0, ty = y - y0;
        tx = tx * tx * (3f - 2f * tx);
        ty = ty * ty * (3f - 2f * ty);
        float a = lattice(x0, y0, period, seed), b = lattice(x0 + 1, y0, period, seed);
        float c = lattice(x0, y0 + 1, period, seed), d = lattice(x0 + 1, y0 + 1, period, seed);
        return Mth.lerp(ty, Mth.lerp(tx, a, b), Mth.lerp(tx, c, d));
    }

    private static float lattice(int x, int y, int period, int seed) {
        return (hash(Math.floorMod(x, period), Math.floorMod(y, period) + seed * 7919) & 0xFFFF) / 65535f;
    }

    // ---- small helpers ----

    private static float smooth(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static float[] rgb(int c) {
        return new float[] { (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f };
    }

    /** Fully saturated colour at hue h in 0..1, as 0xRRGGBB. */
    private static int hue(float h) {
        float r = Mth.clamp(Math.abs(h * 6f - 3f) - 1f, 0f, 1f), g = Mth.clamp(2f - Math.abs(h * 6f - 2f), 0f, 1f),
                bl = Mth.clamp(2f - Math.abs(h * 6f - 4f), 0f, 1f);
        return (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(bl * 255f);
    }

    private static int hash(int a, int b) {
        int x = a * 0x9E3779B1 ^ b * 0x85EBCA6B;
        x ^= x >>> 15;
        x *= 0x2C1B3C6D;
        x ^= x >>> 12;
        x *= 0x297A2D39;
        x ^= x >>> 15;
        return x;
    }
}

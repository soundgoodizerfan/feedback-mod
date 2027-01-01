// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gun.GunFx;
import io.github.soundgoodizerfan.feedback.net.CastShowPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The cast techniques' own effects, drawn procedurally in the style of the gun tracers (lightning-type glow quads, a
 * coloured body around a white core): tapered streaks, jagged bolts, expanding rings, slash crescents, shard bursts,
 * pillars and trails that follow a body. Every shape is built each frame from the kind, two points, a colour, a size and a
 * seed, so the server sends one message per effect. What must darken or cover is {@link CastMarks}. Pure show: nothing here
 * changes a figure.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class CastVisuals {

    /** A tapered tracer flying from a to b over its life. */
    public static final byte STREAK = 0;
    /** A jagged bolt from a to b that flickers; scale is its width. */
    public static final byte BOLT = 1;
    /** A flat ring at a on the plane facing b (up if b is zero), growing to scale blocks. */
    public static final byte RING = 2;
    /** A crescent swept round a, facing along b, radius scale. */
    public static final byte SLASH = 3;
    /** Shards thrown out of a, reaching scale blocks. */
    public static final byte BURST = 4;
    /** A pillar rising from a, scale blocks tall. */
    public static final byte COLUMN = 5;
    /** A ribbon trailing the entity (a is an offset from its feet), scale its width, for life ticks. */
    public static final byte TRAIL = 6;
    /** Rings closing in on a from scale blocks: a charge gathering. */
    public static final byte GATHER = 7;
    /** Cracks over the ground from a along b (all round if b is zero), reaching scale blocks; a colour glows in them and makes the blocks hop, 0 does neither. */
    public static final byte CRACK = 8;
    /** One straight cut from a to b, scale its half width, in its own colour however dark. */
    public static final byte CUT = 9;
    /** A tall see-through shield standing before the entity, scale blocks high. */
    public static final byte SHIELD = 10;
    /** The entity's feet sunk in the ground, a ring of its dust round them. */
    public static final byte ROOTED = 11;
    /** The entity's own shape left at its place, fading. */
    public static final byte GHOST = 12;
    /** A glow along what the entity holds, scale (0 to 1) its strength. A new one replaces the last. */
    public static final byte CHARGE = 13;
    /** One unbroken ribbon once round the entity, radius scale. */
    public static final byte SPIN = 14;
    /** The entity's own screen dims for a blink. */
    public static final byte DIM = 15;
    /** Heat rising off the entity's hands and a red edge on its own screen. */
    public static final byte FRENZY = 16;

    /** The entity itself is not drawn while this lasts. */
    public static final byte UNDER = 17;

    private static final int MAX = 160, TRAIL_POINTS = 14;

    static final class Fx {
        byte kind;
        int entity, rgb, age, life;
        Vec3 a, b;
        float scale;
        long seed;
        final List<Vec3> trail = new ArrayList<>();
        final List<CastMarks.Vein> veins = new ArrayList<>();
        final List<CastMarks.Hop> hops = new ArrayList<>();
        CastMarks.Stance stance;
    }

    private static final List<Fx> LIVE = new ArrayList<>();

    private CastVisuals() {
    }

    public static void show(CastShowPayload p) {
        Fx f = new Fx();
        f.kind = p.kind();
        f.entity = p.entity();
        f.a = new Vec3(p.ax(), p.ay(), p.az());
        f.b = new Vec3(p.bx(), p.by(), p.bz());
        f.rgb = p.rgb();
        f.scale = p.scale();
        f.life = Math.max(1, p.life());
        f.seed = p.seed();
        var level = Minecraft.getInstance().level;
        if (level == null)
            return;
        if (f.kind == CRACK)
            CastMarks.trace(level, f);
        else if (f.kind == GHOST && level.getEntity(f.entity) instanceof LivingEntity e) {
            f.a = e.position();
            f.stance = CastMarks.Stance.of(e);
        } else if (f.kind == CHARGE || f.kind == FRENZY || f.kind == UNDER)
            LIVE.removeIf(o -> o.kind == f.kind && o.entity == f.entity);
        if (LIVE.size() >= MAX)
            LIVE.remove(0);
        LIVE.add(f);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            LIVE.clear();
            return;
        }
        if (mc.isPaused())
            return;
        for (Fx f : LIVE) {
            f.age++;
            if (f.kind == TRAIL) {
                Entity e = mc.level.getEntity(f.entity);
                if (e != null) {
                    f.trail.add(0, e.position().add(f.a));
                    if (f.trail.size() > TRAIL_POINTS)
                        f.trail.remove(f.trail.size() - 1);
                }
            } else if (f.kind == ROOTED && mc.level.getEntity(f.entity) instanceof LivingEntity e && e.onGround()) {
                double a = e.getRandom().nextDouble() * Math.PI * 2;
                for (int i = 0; i < 3; i++, a += Math.PI * 2 / 3)
                    mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, e.getBlockStateOn()), e.getX() + Math.cos(a) * 0.9, e.getY() + 0.1,
                            e.getZ() + Math.sin(a) * 0.9, 0, 0.1, 0);
            }
        }
        LIVE.removeIf(f -> f.age > f.life + (f.kind == TRAIL ? TRAIL_POINTS : 0));
    }

    @SubscribeEvent
    public static void onBody(net.neoforged.neoforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        for (Fx f : LIVE)
            if (f.kind == UNDER && f.entity == event.getEntity().getId()) {
                event.setCanceled(true);
                return;
            }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || LIVE.isEmpty())
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null)
            return;
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = pose.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        for (Fx f : LIVE) {
            float t = Mth.clamp((f.age + partial) / f.life, 0f, 1f);
            float cr = (f.rgb >> 16 & 255) / 255f, cg = (f.rgb >> 8 & 255) / 255f, cb = (f.rgb & 255) / 255f;
            switch (f.kind) {
                case STREAK -> streak(m, vc, f, t, cr, cg, cb);
                case BOLT -> bolt(m, vc, f, cr, cg, cb);
                case RING -> ring(m, vc, f.a, f.b, f.scale * ease(t), f.scale * 0.12f, cr, cg, cb, 1f - t * t);
                case SLASH -> slash(m, vc, f, t, cr, cg, cb);
                case BURST -> burst(m, vc, f, t, cr, cg, cb);
                case COLUMN -> column(m, vc, f, t, cr, cg, cb);
                case TRAIL -> trail(m, vc, f, partial, cr, cg, cb);
                case GATHER -> {
                    for (int i = 0; i < 3; i++) {
                        float tt = Mth.clamp(t * 1.4f - i * 0.18f, 0f, 1f);
                        if (tt > 0 && tt < 1)
                            ring(m, vc, f.a, f.b, f.scale * (1f - tt), f.scale * 0.06f, cr, cg, cb, tt);
                    }
                }
                case CHARGE, SPIN, FRENZY -> {
                    if (mc.level.getEntity(f.entity) instanceof LivingEntity e && e.isAlive() && !e.isInvisible())
                        switch (f.kind) {
                            case CHARGE -> charge(m, vc, f, e, partial, cr, cg, cb);
                            case SPIN -> spin(m, vc, f, e, t, partial, cr, cg, cb);
                            default -> heat(m, vc, f, e, partial, cr, cg, cb);
                        }
                }
                default -> {
                }
            }
        }
        buffers.endBatch(RenderType.lightning());
        // What darkens or covers, in ordinary blending.
        for (Fx f : LIVE)
            switch (f.kind) {
                case CRACK -> CastMarks.hops(pose, buffers, f, f.age + partial);
                case GHOST -> CastMarks.ghost(pose, buffers, f, mc.level.getEntity(f.entity), Mth.clamp((f.age + partial) / f.life, 0f, 1f));
                default -> {
                }
            }
        buffers.endBatch();
        vc = buffers.getBuffer(RenderType.debugQuads());
        for (Fx f : LIVE)
            switch (f.kind) {
                case CRACK -> CastMarks.crack(m, vc, f, f.age + partial);
                case CUT -> CastMarks.cut(m, vc, f, Mth.clamp((f.age + partial) / f.life, 0f, 1f), cam);
                case SHIELD -> {
                    if (mc.level.getEntity(f.entity) instanceof LivingEntity e && e.isAlive())
                        CastMarks.shield(m, vc, f, e, f.age + partial, partial);
                }
                default -> {
                }
            }
        buffers.endBatch(RenderType.debugQuads());
        pose.popPose();
    }

    /** The caster's own screen: Execute's blink and Frenzy's red edge, under the HUD. */
    public static void register(RegisterGuiLayersEvent event) {
        event.registerBelowAll(Feedback.id("cast_screen"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (LIVE.isEmpty() || mc.player == null || !mc.player.isAlive())
                return;
            for (Fx f : LIVE) {
                if (f.entity != mc.player.getId())
                    continue;
                float age = f.age + delta.getGameTimeDeltaPartialTick(false);
                if (f.kind == DIM)
                    CastMarks.dim(g, Math.min(1f, age / f.life));
                else if (f.kind == FRENZY)
                    CastMarks.edge(g, age, f.life);
            }
        });
    }

    /** Whether {@code entity} is drawn sunk into the ground now (Unmoved). */
    static boolean rooted(int entity) {
        for (Fx f : LIVE)
            if (f.kind == ROOTED && f.entity == entity)
                return true;
        return false;
    }

    /** About where the hand on {@code side} (1 right, -1 left) is: before the camera for the owner in first person, at the hip for anyone else. */
    private static Vec3 hand(LivingEntity e, int side, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (e == mc.player && mc.options.getCameraType().isFirstPerson()) {
            Vec3 look = e.getViewVector(partial), right = Vec3.directionFromRotation(0, e.getViewYRot(partial) + 90);
            return e.getEyePosition(partial).add(look.scale(0.8)).add(right.scale(0.45 * side)).add(right.cross(look).scale(-0.4));
        }
        float yaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        return e.getPosition(partial).add(Vec3.directionFromRotation(0, yaw + 90).scale(0.4 * side)).add(Vec3.directionFromRotation(0, yaw).scale(0.25))
                .add(0, e.getBbHeight() * 0.42, 0);
    }

    /** The stored blow, a glow running up the weapon from the hand, breathing. */
    private static void charge(Matrix4f m, VertexConsumer vc, Fx f, LivingEntity e, float partial, float cr, float cg, float cb) {
        float age = f.age + partial, a = Math.min(1f, (f.life - age) / 10f) * (0.75f + 0.25f * Mth.sin(age * 0.5f));
        if (a <= 0)
            return;
        Vec3 from = hand(e, e.getMainArm() == HumanoidArm.RIGHT ? 1 : -1, partial);
        Vec3 dir = e.getViewVector(partial).multiply(1, 0, 1).normalize().scale(0.6).add(0, 0.8, 0).normalize();
        Vec3 tip = from.add(dir.scale(0.7 + 0.5 * f.scale));
        float w = 0.05f + 0.09f * f.scale;
        GunFx.beam(m, vc, tip, from, dir, w, cr, cg, cb, a * (0.3f + 0.5f * f.scale), a * 0.2f);
        GunFx.beam(m, vc, tip, from, dir, w * 0.35f, 1f, 1f, 0.9f, a * (0.4f + 0.6f * f.scale), a * 0.3f);
    }

    /** One ribbon run once round the body, its tail closing after its head. */
    private static void spin(Matrix4f m, VertexConsumer vc, Fx f, LivingEntity e, float t, float partial, float cr, float cg, float cb) {
        Vec3 c = e.getPosition(partial).add(0, e.getBbHeight() * 0.55, 0);
        float head = ease(Math.min(1f, t / 0.7f)), tail = Math.max(0f, (t - 0.45f) / 0.55f), fade = 1f - t * t;
        int seg = 48;
        for (int i = (int) (tail * seg); i < head * seg; i++) {
            float k0 = i / (float) seg, k1 = (i + 1) / (float) seg;
            float a = fade * (0.25f + 0.75f * (k0 - tail) / Math.max(0.01f, head - tail));
            Vec3 d0 = round(f.b, k0), d1 = round(f.b, k1);
            Vec3 o0 = c.add(d0.scale(f.scale)), o1 = c.add(d1.scale(f.scale)), i0 = c.add(d0.scale(f.scale * 0.75)), i1 = c.add(d1.scale(f.scale * 0.75));
            // Both faces: the glow quads show one side only.
            band(m, vc, i0, i1, o1, o0, cr, cg, cb, 0f, a);
            band(m, vc, i1, i0, o0, o1, cr, cg, cb, 0f, a);
            Vec3 lip = new Vec3(0, 0.05, 0);
            band(m, vc, o0.subtract(lip), o1.subtract(lip), o1.add(lip), o0.add(lip), 1f, 1f, 1f, a, a);
            band(m, vc, o1.subtract(lip), o0.subtract(lip), o0.add(lip), o1.add(lip), 1f, 1f, 1f, a, a);
        }
    }

    private static Vec3 round(Vec3 from, float turn) {
        return from.yRot(-turn * Mth.TWO_PI).add(0, 0.12 * Mth.sin(turn * Mth.TWO_PI), 0);
    }

    /** Thin wavering wisps rising off both hands. */
    private static void heat(Matrix4f m, VertexConsumer vc, Fx f, LivingEntity e, float partial, float cr, float cg, float cb) {
        float age = f.age + partial, a = 0.5f * Math.min(1f, (f.life - age) / 8f);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 h = hand(e, side, partial);
            for (int i = 0; i < 3; i++) {
                float k = (age * 0.07f + i / 3f) % 1f;
                Vec3 last = null;
                for (int j = 0; j <= 4; j++) {
                    double y = k * 0.5 + j * 0.06, sway = Math.sin(age * 0.4 + i * 2.1 + y * 14) * 0.05;
                    Vec3 p = h.add(sway + (i - 1) * 0.05, y, sway * 0.6);
                    if (last != null)
                        GunFx.tube(m, vc, last, p, 0.012f, cr, cg, cb, a * (1f - k));
                    last = p;
                }
            }
        }
    }

    /** Fast out, slow in. */
    private static float ease(float t) {
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    // ------------------------------------------------------------ shapes

    private static void streak(Matrix4f m, VertexConsumer vc, Fx f, float t, float cr, float cg, float cb) {
        Vec3 d = f.b.subtract(f.a);
        double len = d.length();
        if (len < 1e-4)
            return;
        Vec3 dir = d.scale(1 / len);
        // The head flies out over the first 60% of the life, the tail catches it after.
        double head = len * Math.min(1f, t / 0.6f), tail = len * Math.max(0f, (t - 0.25f) / 0.75f);
        if (tail >= head)
            return;
        Vec3 hp = f.a.add(dir.scale(head)), tp = f.a.add(dir.scale(tail));
        float w = f.scale <= 0 ? 0.04f : f.scale;
        GunFx.beam(m, vc, hp, tp, dir, w, cr, cg, cb, 0.9f, 0f);
        GunFx.beam(m, vc, hp, tp, dir, w * 0.4f, 1f, 1f, 0.95f, 0.9f, 0f);
    }

    private static void bolt(Matrix4f m, VertexConsumer vc, Fx f, float cr, float cg, float cb) {
        Vec3 axis = f.b.subtract(f.a);
        double len = axis.length();
        if (len < 1e-4)
            return;
        Vec3 dir = axis.scale(1 / len);
        float a = 1f - f.age / (float) (f.life + 1);
        RandomSource r = RandomSource.create(f.seed + f.age * 7919L);
        List<Vec3> path = GunFx.bolt(f.a, f.b, dir, len, 0.12 + len * 0.02, r);
        float w = f.scale <= 0 ? 0.03f : f.scale;
        for (int i = 0; i + 1 < path.size(); i++) {
            GunFx.tube(m, vc, path.get(i), path.get(i + 1), w * 3f, cr, cg, cb, a * 0.5f);
            GunFx.tube(m, vc, path.get(i), path.get(i + 1), w, 1f, 1f, 1f, a);
        }
    }

    /** A flat annulus of radius {@code r} and half-thickness {@code w}: bright on the rim, clear to either side. */
    private static void ring(Matrix4f m, VertexConsumer vc, Vec3 c, Vec3 n, float r, float w, float cr, float cg, float cb, float a) {
        if (r < 0.02f || a <= 0f)
            return;
        Vec3 up = n.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : n.normalize();
        Vec3 u = Math.abs(up.y) > 0.95 ? new Vec3(1, 0, 0) : up.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 v = up.cross(u).normalize();
        int seg = Mth.clamp((int) (r * 14), 16, 48);
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            Vec3 d0 = u.scale(Math.cos(a0)).add(v.scale(Math.sin(a0))), d1 = u.scale(Math.cos(a1)).add(v.scale(Math.sin(a1)));
            Vec3 in0 = c.add(d0.scale(r - w * 2)), in1 = c.add(d1.scale(r - w * 2)), mid0 = c.add(d0.scale(r)), mid1 = c.add(d1.scale(r));
            Vec3 out0 = c.add(d0.scale(r + w * 0.5)), out1 = c.add(d1.scale(r + w * 0.5));
            band(m, vc, in0, in1, mid1, mid0, cr, cg, cb, 0f, a * 0.8f);
            band(m, vc, mid0, mid1, out1, out0, 1f, 1f, 1f, a, 0f);
        }
    }

    private static void band(Matrix4f m, VertexConsumer vc, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float cr, float cg, float cb, float aFrom, float aTo) {
        GunFx.quadV(m, vc, p0, cr, cg, cb, aFrom);
        GunFx.quadV(m, vc, p1, cr, cg, cb, aFrom);
        GunFx.quadV(m, vc, p2, cr, cg, cb, aTo);
        GunFx.quadV(m, vc, p3, cr, cg, cb, aTo);
    }

    /** A crescent swept through 140 degrees round {@code a}, facing along {@code b}, its head leading and its tail fading. */
    private static void slash(Matrix4f m, VertexConsumer vc, Fx f, float t, float cr, float cg, float cb) {
        Vec3 fwd = f.b.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.b.normalize();
        Vec3 side = Math.abs(fwd.y) > 0.95 ? new Vec3(1, 0, 0) : fwd.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(fwd).normalize();
        RandomSource r = RandomSource.create(f.seed);
        // The plane of the sweep is tilted a random way round the forward axis, so repeated slashes differ.
        double tilt = (r.nextDouble() - 0.5) * Math.PI * 0.9;
        Vec3 s = side.scale(Math.cos(tilt)).add(up.scale(Math.sin(tilt)));
        float span = 2.4f, from = -span / 2;
        float head = ease(Math.min(1f, t / 0.55f)), tail = Math.max(0f, (t - 0.2f) / 0.8f);
        int seg = 18;
        float fade = 1f - t * t;
        for (int i = 0; i < seg; i++) {
            float k0 = i / (float) seg, k1 = (i + 1) / (float) seg;
            if (k1 < tail || k0 > head)
                continue;
            float g0 = Math.max(k0, tail), g1 = Math.min(k1, head);
            float e0 = Mth.sin(g0 * Mth.PI), e1 = Mth.sin(g1 * Mth.PI);
            float th0 = from + span * g0, th1 = from + span * g1;
            float rad = f.scale;
            Vec3 o0 = f.a.add(fwd.scale(Mth.cos(th0) * rad)).add(s.scale(Mth.sin(th0) * rad));
            Vec3 o1 = f.a.add(fwd.scale(Mth.cos(th1) * rad)).add(s.scale(Mth.sin(th1) * rad));
            float th = rad * 0.2f;
            Vec3 i0 = f.a.add(fwd.scale(Mth.cos(th0) * (rad - th * e0))).add(s.scale(Mth.sin(th0) * (rad - th * e0)));
            Vec3 i1 = f.a.add(fwd.scale(Mth.cos(th1) * (rad - th * e1))).add(s.scale(Mth.sin(th1) * (rad - th * e1)));
            float al = fade * (0.35f + 0.65f * ((g0 - tail) / Math.max(0.01f, head - tail)));
            band(m, vc, i0, i1, o1, o0, cr, cg, cb, 0f, al);
            // The cutting edge is white.
            Vec3 e0v = o0.subtract(i0).scale(0.25), e1v = o1.subtract(i1).scale(0.25);
            band(m, vc, o0.subtract(e0v), o1.subtract(e1v), o1, o0, 1f, 1f, 1f, al * 0.9f, al);
        }
    }

    private static void burst(Matrix4f m, VertexConsumer vc, Fx f, float t, float cr, float cg, float cb) {
        RandomSource r = RandomSource.create(f.seed);
        int n = 12 + (int) (f.scale * 3);
        float a = 1f - t;
        for (int i = 0; i < n; i++) {
            Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian() * 0.6, r.nextGaussian());
            if (d.lengthSqr() < 1e-6)
                continue;
            d = d.normalize();
            float reach = f.scale * (0.5f + 0.5f * r.nextFloat());
            float head = reach * ease(t), tail = reach * Math.max(0f, ease(t) - 0.35f);
            if (head - tail < 0.02f)
                continue;
            Vec3 hp = f.a.add(d.scale(head)), tp = f.a.add(d.scale(tail));
            GunFx.beam(m, vc, hp, tp, d, 0.018f, cr, cg, cb, a, 0f);
            GunFx.beam(m, vc, hp, tp, d, 0.007f, 1f, 1f, 1f, a, 0f);
        }
    }

    private static void column(Matrix4f m, VertexConsumer vc, Fx f, float t, float cr, float cg, float cb) {
        float h = f.scale * ease(Math.min(1f, t / 0.4f)), a = 1f - Math.max(0f, (t - 0.4f) / 0.6f);
        if (h < 0.05f)
            return;
        Vec3 top = f.a.add(0, h, 0);
        float w = 0.18f * (1f - t * 0.6f);
        GunFx.beam(m, vc, top, f.a, new Vec3(0, 1, 0), w, cr, cg, cb, a * 0.55f, a * 0.1f);
        GunFx.beam(m, vc, top, f.a, new Vec3(0, 1, 0), w * 0.35f, 1f, 1f, 1f, a, a * 0.3f);
    }

    private static void trail(Matrix4f m, VertexConsumer vc, Fx f, float partial, float cr, float cg, float cb) {
        Entity e = Minecraft.getInstance().level.getEntity(f.entity);
        if (f.trail.size() < 2)
            return;
        // While the entity lives the head follows it exactly; after the effect's life the ribbon drains from the head.
        int drain = Math.max(0, f.age - f.life);
        float w = f.scale <= 0 ? 0.08f : f.scale;
        int n = f.trail.size();
        for (int i = drain; i + 1 < n; i++) {
            Vec3 p0 = f.trail.get(i), p1 = f.trail.get(i + 1);
            if (i == 0 && e != null && drain == 0)
                p0 = e.getPosition(partial).add(f.a);
            float k0 = 1f - i / (float) n, k1 = 1f - (i + 1) / (float) n;
            Vec3 axis = p0.subtract(p1);
            if (axis.lengthSqr() < 1e-8)
                continue;
            Vec3 dir = axis.normalize();
            GunFx.beam(m, vc, p0, p1, dir, w * k0, cr, cg, cb, 0.7f * k0, 0.7f * k1);
            GunFx.beam(m, vc, p0, p1, dir, w * k0 * 0.35f, 1f, 1f, 1f, 0.9f * k0, 0.9f * k1);
        }
    }
}

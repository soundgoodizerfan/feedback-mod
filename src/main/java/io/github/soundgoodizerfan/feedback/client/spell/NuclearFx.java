// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.spell;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gun.GunFx;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearCore;
import io.github.soundgoodizerfan.feedback.compat.magic.SpellLook;
import io.github.soundgoodizerfan.feedback.net.SpellFxPayload;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The look of the nuclear spells and of the super mutant's blows: glowing ribbons, rings, orbs and motes drawn additively, as the gun
 * streaks are ({@link GunFx}, whose beam geometry this uses), plus a screen tint and a shake of the view. Everything is told by the
 * server and decides nothing. Reduced motion drops the shake and most of the flash.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class NuclearFx {

    private NuclearFx() {
    }

    private static final int GREEN = 0x73FF4D, BLUE = 0x408CFF, PALE = 0xC8B4FF, AMBER = 0xFFC060, ORANGE = 0xFF7A20, WHITE = 0xFFFFFF;
    private static final int FX_MAX = 128, MOTE_MAX = 700;

    private static final class Fx {
        SpellLook look;
        Vec3 from, to;
        float size;
        int age, life;
        long seed;
    }

    private static final class Mote {
        Vec3 pos, prev, vel;
        int rgb, age, life;
        float size, rise, keep;
    }

    private static final List<Fx> EFFECTS = new ArrayList<>();
    private static final List<Mote> MOTES = new ArrayList<>();

    private static float flash, flashBefore, shake, shakeBefore;
    private static int flashRgb = WHITE;

    // ---------------------------------------------------------------- arrival

    public static void add(SpellFxPayload p) {
        Minecraft mc = Minecraft.getInstance();
        SpellLook[] looks = SpellLook.values();
        if (mc.level == null || mc.player == null || p.look() < 0 || p.look() >= looks.length)
            return;
        Fx fx = new Fx();
        fx.look = looks[p.look()];
        fx.from = p.from();
        fx.to = p.to();
        fx.size = p.size();
        fx.seed = mc.level.random.nextLong();
        fx.life = switch (fx.look) {
            case DART -> 6;
            case SPRAY -> 8;
            case LANCE -> 10;
            case BEAM -> 3;
            case NEUTRON -> 10;
            case FLASH -> 16;
            case CLOUD, TRAIL, TAINT, HOT -> 14;
            case CHAIN -> 8;
            case MELT -> 12;
            case BLAST -> 36;
            case WARD -> 24;
            case HALF_LIFE -> 18;
            case TRANSFUSE -> 20;
            case VENT -> 18;
            case STEP -> 14;
            case RISE -> 30;
            case SIGHT -> 24;
            case SLAM -> 12;
            case THUD -> 1;
        };
        if (EFFECTS.size() >= FX_MAX)
            EFFECTS.remove(0);
        EFFECTS.add(fx);
        burst(mc.level, fx);
        screen(mc, fx, p.source());
    }

    /** The motes and smoke an effect throws as it starts. */
    private static void burst(Level level, Fx fx) {
        RandomSource r = level.random;
        Vec3 to = fx.to, way = fx.to.subtract(fx.from);
        switch (fx.look) {
            case DART -> scatter(to, 8, 0.18, AMBER, 0.04f, 8, -0.01f, r);
            case SPRAY -> {
                Vec3 look = way.normalize();
                for (int i = 0; i < 50; i++)
                    mote(fx.from.add(look.scale(0.6)), look.add(gauss(r, 0.25)).scale(0.45 + r.nextDouble() * 0.35), i % 3 == 0 ? WHITE : BLUE,
                            0.035f, 7 + r.nextInt(6), 0f, 0.86f);
            }
            case LANCE -> {
                scatter(to, 18, 0.2, GREEN, 0.06f, 14, 0f, r);
                along(fx.from, to, 1.2, GREEN, 0.04f, 16, r);
            }
            case NEUTRON -> {
                scatter(to, 14, 0.14, PALE, 0.05f, 14, 0f, r);
                along(fx.from, to, 0.8, PALE, 0.03f, 12, r);
            }
            case FLASH -> scatter(fx.from, 90, fx.size * 0.12, BLUE, 0.07f, 22, 0f, r);
            case CLOUD -> cloud(to, fx.size, 26, GREEN, 0.14f, 0.004f, r);
            case TRAIL -> cloud(to, fx.size, 6, BLUE, 0.06f, 0.006f, r);
            case TAINT -> ground(to, fx.size, (int) (fx.size * 5), GREEN, 0.05f, 0.012f, r);
            case HOT -> {
                ground(to, fx.size, (int) (fx.size * 9), GREEN, 0.08f, 0.03f, r);
                level.addParticle(ParticleTypes.SMOKE, to.x + r.nextGaussian(), to.y + 0.2, to.z + r.nextGaussian(), 0, 0.04, 0);
            }
            case CHAIN -> scatter(to, 12, 0.16, GREEN, 0.05f, 10, -0.01f, r);
            case MELT -> {
                ground(to, fx.size, 18, ORANGE, 0.09f, 0.05f, r);
                for (int i = 0; i < 6; i++)
                    level.addParticle(i < 2 ? ParticleTypes.LAVA : ParticleTypes.FLAME, to.x + r.nextGaussian() * fx.size * 0.35, to.y + 0.15,
                            to.z + r.nextGaussian() * fx.size * 0.35, 0, 0.03, 0);
            }
            case BLAST -> {
                scatter(to.add(0, 0.8, 0), 160, fx.size * 0.09, GREEN, 0.11f, 34, -0.008f, r);
                scatter(to.add(0, 0.8, 0), 50, fx.size * 0.06, AMBER, 0.14f, 24, 0f, r);
                for (int i = 0; i < 40; i++)
                    level.addParticle(ParticleTypes.LARGE_SMOKE, to.x + r.nextGaussian(), to.y + 0.4 + r.nextDouble() * 2,
                            to.z + r.nextGaussian(), r.nextGaussian() * 0.12, 0.08 + r.nextDouble() * 0.15, r.nextGaussian() * 0.12);
            }
            case WARD -> cloud(to, 0.7f, 30, BLUE, 0.05f, 0.04f, r);
            case HALF_LIFE -> scatter(to, 30, 0.08, GREEN, 0.05f, 22, -0.012f, r);
            case VENT -> scatter(to, 110, fx.size * 0.1, GREEN, 0.09f, 20, 0f, r);
            case STEP -> along(fx.from.add(0, 1, 0), to.add(0, 1, 0), 0.25, BLUE, 0.06f, 18, r);
            case RISE -> {
                ground(to, fx.size, 40, GREEN, 0.08f, 0.09f, r);
                dust(level, to, fx.size, 30, r);
            }
            case SIGHT -> scatter(fx.from, 20, 0.2, GREEN, 0.04f, 16, 0f, r);
            case SLAM -> {
                dust(level, to, fx.size, 70, r);
                for (int i = 0; i < 16; i++) {
                    double a = i / 16.0 * Math.PI * 2;
                    level.addParticle(ParticleTypes.POOF, to.x + Math.cos(a), to.y + 0.15, to.z + Math.sin(a), Math.cos(a) * 0.25, 0.02,
                            Math.sin(a) * 0.25);
                }
            }
            case THUD -> dust(level, to, fx.size, 6, r);
            case BEAM -> {
            }
        }
    }

    // ---------------------------------------------------------------- screen

    private static void screen(Minecraft mc, Fx fx, int source) {
        Vec3 eye = mc.player.getEyePosition();
        double near = eye.distanceTo(fx.to);
        boolean own = mc.player.getId() == source;
        switch (fx.look) {
            case FLASH -> {
                flash(WHITE, (own ? 0.5f : 0.85f) * falloff(near, fx.size * 4));
                shake(0.5f * falloff(near, fx.size * 4));
            }
            case BLAST -> {
                flash(0xE8FFD8, 0.9f * falloff(near, fx.size * 6));
                shake(1.4f * falloff(near, fx.size * 5));
            }
            case VENT -> {
                flash(GREEN, 0.3f * falloff(near, fx.size * 3));
                shake(0.35f * falloff(near, fx.size * 3));
            }
            case SLAM -> shake(0.9f * falloff(near, 14));
            case THUD -> shake(0.18f * falloff(near, 10));
            case LANCE, NEUTRON, DART, SPRAY, CHAIN, HALF_LIFE, TRANSFUSE -> {
                if (own && fx.look == SpellLook.LANCE)
                    shake(0.2f);
                if (!own && struck(mc.player.getBoundingBox(), fx)) {
                    flash(fx.look == SpellLook.NEUTRON ? PALE : fx.look == SpellLook.DART ? AMBER : GREEN, 0.35f);
                    shake(0.25f);
                }
            }
            case CLOUD, TAINT, HOT, TRAIL -> {
                double dx = eye.x - fx.to.x, dz = eye.z - fx.to.z;
                if (dx * dx + dz * dz < fx.size * fx.size && Math.abs(eye.y - fx.to.y) < 3)
                    flash(fx.look == SpellLook.TRAIL ? BLUE : GREEN, 0.14f);
            }
            default -> {
            }
        }
    }

    private static boolean struck(AABB body, Fx fx) {
        AABB wide = body.inflate(0.4);
        if (fx.look == SpellLook.SPRAY) {
            Vec3 to = body.getCenter().subtract(fx.from);
            return to.length() < fx.size && to.normalize().dot(fx.to.subtract(fx.from).normalize()) > 0.8;
        }
        return wide.contains(fx.to) || wide.contains(fx.from) || wide.clip(fx.from, fx.to).isPresent();
    }

    private static float falloff(double distance, double reach) {
        return (float) Mth.clamp(1 - distance / reach, 0, 1);
    }

    private static void flash(int rgb, float strength) {
        if (ClientSettings.reduceMotion())
            strength *= 0.25f;
        if (strength > flash) {
            flash = flashBefore = Math.min(0.9f, strength);
            flashRgb = rgb;
        }
    }

    private static void shake(float strength) {
        if (!ClientSettings.reduceMotion() && strength > shake)
            shake = shakeBefore = Math.min(1.5f, strength);
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Feedback.id("spell_flash"), NuclearFx::renderFlash);
    }

    private static void renderFlash(GuiGraphics g, DeltaTracker delta) {
        float a = Mth.lerp(delta.getGameTimeDeltaPartialTick(false), flashBefore, flash);
        if (a > 0.01f)
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), ((int) (a * 255f) << 24) | flashRgb);
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        float partial = (float) event.getPartialTick();
        float s = Mth.lerp(partial, shakeBefore, shake);
        if (s <= 0.01f)
            return;
        Minecraft mc = Minecraft.getInstance();
        float t = (mc.level == null ? 0 : mc.level.getGameTime() % 24000) + partial;
        event.setYaw(event.getYaw() + Mth.sin(t * 2.9f) * s * 1.2f);
        event.setPitch(event.getPitch() + Mth.sin(t * 3.7f + 1f) * s * 1.5f);
        event.setRoll(event.getRoll() + Mth.sin(t * 2.3f + 2f) * s * 2f);
    }

    // ---------------------------------------------------------------- motes

    private static Vec3 gauss(RandomSource r, double s) {
        return new Vec3(r.nextGaussian() * s, r.nextGaussian() * s, r.nextGaussian() * s);
    }

    private static void mote(Vec3 at, Vec3 vel, int rgb, float size, int life, float rise, float keep) {
        if (MOTES.size() >= MOTE_MAX)
            MOTES.remove(0);
        Mote m = new Mote();
        m.pos = m.prev = at;
        m.vel = vel;
        m.rgb = rgb;
        m.size = size;
        m.life = Math.max(1, life);
        m.rise = rise;
        m.keep = keep;
        MOTES.add(m);
    }

    private static void scatter(Vec3 at, int n, double speed, int rgb, float size, int life, float rise, RandomSource r) {
        for (int i = 0; i < n; i++)
            mote(at, gauss(r, 1).normalize().scale(speed * (0.4 + r.nextDouble())), rgb, size * (0.6f + r.nextFloat() * 0.8f),
                    life / 2 + r.nextInt(life / 2 + 1), rise, 0.86f);
    }

    private static void along(Vec3 from, Vec3 to, double step, int rgb, float size, int life, RandomSource r) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        for (double d = 0.6; d < length; d += step)
            mote(from.add(way.scale(d / length)).add(gauss(r, 0.08)), gauss(r, 0.015), rgb, size, life / 2 + r.nextInt(life / 2 + 1), 0f, 0.9f);
    }

    private static void cloud(Vec3 at, float radius, int n, int rgb, float size, float rise, RandomSource r) {
        for (int i = 0; i < n; i++) {
            Vec3 off = gauss(r, 0.45).scale(radius);
            mote(at.add(off.x, Math.abs(off.y) * 0.5 + 0.2, off.z), gauss(r, 0.012), rgb, size * (0.5f + r.nextFloat()), 14 + r.nextInt(14),
                    rise * 0.2f, 0.95f);
        }
    }

    private static void ground(Vec3 at, float radius, int n, int rgb, float size, float rise, RandomSource r) {
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * radius;
            mote(at.add(Math.cos(a) * d, 0.08, Math.sin(a) * d), new Vec3(0, rise * r.nextDouble(), 0), rgb, size * (0.5f + r.nextFloat()),
                    12 + r.nextInt(14), rise * 0.08f, 0.96f);
        }
    }

    /** Chips of whatever lies under {@code at}. */
    private static void dust(Level level, Vec3 at, float radius, int n, RandomSource r) {
        BlockPos under = BlockPos.containing(at.x, at.y - 0.5, at.z);
        BlockState state = level.getBlockState(under);
        if (state.isAir())
            return;
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * radius;
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x + Math.cos(a) * d, at.y + 0.15,
                    at.z + Math.sin(a) * d, Math.cos(a) * 2, 3, Math.sin(a) * 2);
        }
    }

    // ---------------------------------------------------------------- ticking

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            EFFECTS.clear();
            MOTES.clear();
            flash = flashBefore = shake = shakeBefore = 0;
            return;
        }
        if (mc.isPaused())
            return;
        EFFECTS.removeIf(fx -> ++fx.age >= fx.life);
        MOTES.removeIf(m -> {
            m.prev = m.pos;
            m.pos = m.pos.add(m.vel);
            m.vel = m.vel.scale(m.keep).add(0, m.rise, 0);
            return ++m.age >= m.life;
        });
        flashBefore = flash;
        flash = flash < 0.02f ? 0 : flash * 0.72f;
        shakeBefore = shake;
        shake = shake < 0.02f ? 0 : shake * 0.78f;
    }

    // ---------------------------------------------------------------- drawing

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES)
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null)
            return;
        Camera camera = event.getCamera();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        List<NuclearCore> cores = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof NuclearCore core && (core.kind() == NuclearCore.Kind.ORB || core.kind() == NuclearCore.Kind.CORE))
                cores.add(core);
        if (EFFECTS.isEmpty() && MOTES.isEmpty() && cores.isEmpty())
            return;
        Vec3 cam = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Brush b = new Brush(pose.last().pose(), buffers.getBuffer(RenderType.lightning()), camera);
        for (Fx fx : EFFECTS)
            draw(b, fx, fx.age + partial);
        for (Mote m : MOTES)
            b.orb(m.prev.lerp(m.pos, partial), m.size, m.rgb, 1f - (m.age + partial) / (m.life + 1));
        for (NuclearCore core : cores)
            core(b, core, core.getPosition(partial), core.tickCount + partial);
        buffers.endBatch(RenderType.lightning());
        pose.popPose();
    }

    /** A live charge: a glow that beats faster as the fuse runs, and for a planted core, lines drawn in toward it. */
    private static void core(Brush b, NuclearCore core, Vec3 at, float age) {
        Vec3 heart = at.add(0, 0.2, 0);
        float grown = Math.min(1f, age / 60f);
        float beat = 0.5f + 0.5f * Mth.sin(age * (0.4f + grown * 1.4f));
        b.orb(heart, 0.3f + 0.3f * grown + 0.12f * beat, GREEN, 0.45f + 0.35f * beat);
        if (core.kind() != NuclearCore.Kind.CORE)
            return;
        RandomSource r = RandomSource.create(core.getId() * 31L);
        for (int i = 0; i < 18; i++) {
            Vec3 dir = gauss(r, 1).normalize();
            float k = 1f - ((age * (0.04f + 0.05f * grown) + r.nextFloat()) % 1f);
            double far = 0.4 + k * 3.2;
            b.line(heart.add(dir.scale(far)), heart.add(dir.scale(far + 0.5)), 0.012f, GREEN, (1 - k) * (0.4f + 0.5f * grown));
        }
        b.ring(heart, new Vec3(0, 1, 0), 0.7f + 0.2f * beat, 0.02f, GREEN, 0.5f * grown);
    }

    private static void draw(Brush b, Fx fx, float age) {
        float t = Mth.clamp(age / fx.life, 0, 1), fade = 1 - t;
        Vec3 from = fx.from, to = fx.to, way = to.subtract(from), up = new Vec3(0, 1, 0);
        double length = way.length();
        Vec3 dir = length < 1e-4 ? up : way.scale(1 / length);
        RandomSource r = RandomSource.create(fx.seed + (int) age * 7919L);
        switch (fx.look) {
            case DART -> {
                float k = Math.min(1f, age / 3f);
                Vec3 head = from.add(way.scale(k)), tail = from.add(way.scale(Math.max(0, k - 2.5 / Math.max(length, 2.5))));
                if (k < 1) {
                    b.fading(head, tail, 0.05f, AMBER, 1f);
                    b.fading(head, tail, 0.018f, WHITE, 1f);
                    b.orb(head, 0.13f, AMBER, 0.9f);
                } else
                    b.star(to, 0.55f * (0.4f + t), AMBER, fade, r);
            }
            case SPRAY -> {
                RandomSource fixed = RandomSource.create(fx.seed);
                for (int i = 0; i < 28; i++) {
                    Vec3 d = dir.add(gauss(fixed, 0.24)).normalize();
                    double far = 0.5 + age * (0.6 + fixed.nextDouble() * 0.5);
                    if (far < fx.size)
                        b.fading(from.add(d.scale(far)).add(0, -0.2, 0), from.add(d.scale(Math.max(0.5, far - 0.9))).add(0, -0.2, 0), 0.014f,
                                i % 3 == 0 ? WHITE : BLUE, fade);
                }
            }
            case LANCE, BEAM -> {
                boolean lance = fx.look == SpellLook.LANCE;
                // From a hand's breadth under the eye, so its caster looks along it rather than into it.
                Vec3 start = from.add(0, -0.25, 0).add(dir.scale(0.8));
                float a = fade * (lance ? 1f : 0.55f), swell = lance ? 1 + 0.6f * Mth.sin(Mth.PI * Math.min(1, age / 4f)) : 1;
                b.line(start, to, 0.16f * swell * fade, GREEN, a * 0.22f);
                b.line(start, to, 0.07f * swell * fade, GREEN, a * 0.55f);
                b.line(start, to, 0.022f * swell, WHITE, a);
                if (lance) {
                    b.helix(start, to, dir, 0.24f * (0.5f + t), age * 0.9f, GREEN, a * 0.8f);
                    b.helix(start, to, dir, 0.24f * (0.5f + t), age * 0.9f + Mth.PI, GREEN, a * 0.8f);
                    b.orb(start, 0.18f * swell, GREEN, a * 0.7f);
                    b.orb(to, 0.4f * swell, GREEN, a);
                    b.ring(to.subtract(dir.scale(0.05)), dir, 0.2f + t * 1.1f, 0.03f, GREEN, fade);
                }
            }
            case NEUTRON -> {
                float k = Math.min(1f, age / 4f);
                Vec3 start = from.add(0, -0.2, 0), head = start.add(to.subtract(start).scale(k));
                b.line(start, head, 0.07f * fade, PALE, fade * 0.45f);
                b.line(start, head, 0.016f, WHITE, fade);
                for (int i = 1; i <= 5; i++)
                    if (k >= i / 5f)
                        b.ring(start.add(to.subtract(start).scale(i / 5.0)), dir, 0.08f + t * 0.55f, 0.015f, PALE, fade * 0.8f);
                if (k < 1)
                    b.orb(head, 0.22f, PALE, 1f);
                else
                    b.star(to, 0.8f * t + 0.2f, PALE, fade, r);
            }
            case FLASH -> {
                float grow = 1 - fade * fade * fade;
                b.orb(from, 0.8f + fx.size * 0.45f * grow, BLUE, fade * 0.8f);
                b.orb(from, 0.5f + fx.size * 0.2f * grow, WHITE, fade * fade);
                b.sphere(from, fx.size * grow, 0.07f * fade + 0.01f, BLUE, fade);
                b.ring(from.add(0, -0.8, 0), up, fx.size * 1.15f * grow, 0.1f * fade, WHITE, fade * 0.8f);
                RandomSource fixed = RandomSource.create(fx.seed);
                for (int i = 0; i < 14; i++) {
                    Vec3 d = gauss(fixed, 1).normalize();
                    b.fading(from, from.add(d.scale(fx.size * (0.5 + fixed.nextDouble()) * grow)), 0.035f * fade, BLUE, fade);
                }
            }
            case CLOUD -> b.ring(to.add(0, 0.1, 0), up, fx.size, 0.025f, GREEN, 0.35f * Mth.sin(Mth.PI * t));
            case TRAIL -> b.orb(to.add(0, 0.2, 0), 0.45f, BLUE, 0.25f * Mth.sin(Mth.PI * t));
            case TAINT -> {
                b.ring(to.add(0, 0.05, 0), up, fx.size, 0.03f, GREEN, 0.4f * Mth.sin(Mth.PI * t));
                b.ring(to.add(0, 0.05, 0), up, fx.size * t, 0.015f, GREEN, 0.3f * fade);
            }
            case HOT -> {
                b.disc(to.add(0, 0.04, 0), fx.size * 0.7f, GREEN, 0.18f * Mth.sin(Mth.PI * t));
                b.ring(to.add(0, 0.06, 0), up, fx.size, 0.045f, GREEN, 0.6f * Mth.sin(Mth.PI * t));
            }
            case CHAIN -> {
                List<Vec3> path = GunFx.bolt(from, to, dir, length, 0.35, r);
                for (int i = 0; i + 1 < path.size(); i++) {
                    b.line(path.get(i), path.get(i + 1), 0.07f, GREEN, fade * 0.5f);
                    b.line(path.get(i), path.get(i + 1), 0.02f, WHITE, fade);
                }
                b.orb(to, 0.5f * (0.5f + t), GREEN, fade);
                b.sphere(to, 0.3f + t * 0.9f, 0.015f, GREEN, fade * 0.7f);
            }
            case MELT -> {
                Vec3 start = from.add(0, -0.35, 0).add(dir.scale(0.8));
                List<Vec3> path = GunFx.bolt(start, to, dir, length, 0.12, r);
                for (int i = 0; i + 1 < path.size(); i++) {
                    b.line(path.get(i), path.get(i + 1), 0.09f, ORANGE, 0.25f);
                    b.line(path.get(i), path.get(i + 1), 0.03f, AMBER, 0.5f);
                }
                b.disc(to.add(0, 0.05, 0), fx.size * 0.8f, ORANGE, 0.22f);
                b.ring(to.add(0, 0.08, 0), up, fx.size * (0.4f + 0.6f * t), 0.05f, AMBER, 0.6f * fade);
                b.orb(to.add(0, 0.35, 0), 0.7f + 0.2f * r.nextFloat(), ORANGE, 0.55f);
            }
            case BLAST -> {
                float grow = 1 - fade * fade * fade;
                Vec3 heart = to.add(0, 1, 0);
                b.orb(heart, 1f + fx.size * 0.55f * grow, GREEN, fade * 0.85f);
                b.orb(heart, 0.8f + fx.size * 0.3f * grow, AMBER, fade * fade);
                b.orb(heart, 0.6f + fx.size * 0.15f * grow, WHITE, fade * fade * fade);
                b.sphere(heart, fx.size * 1.1f * grow, 0.09f * fade + 0.01f, GREEN, fade * fade);
                b.ring(to.add(0, 0.15, 0), up, fx.size * 1.7f * grow, 0.22f * fade, WHITE, fade);
                b.ring(to.add(0, 0.12, 0), up, fx.size * 1.35f * grow, 0.3f * fade, GREEN, fade * 0.8f);
                Vec3 top = to.add(0, 3 + fx.size * 1.4f * grow, 0);
                b.fading(to, top, 0.55f * fade, GREEN, fade * 0.5f);
                b.fading(to, top, 0.18f * fade, WHITE, fade * fade);
                b.ring(to.add(0, 2.5 + 4 * grow, 0), up, 0.6f + 2.4f * grow, 0.18f * fade, GREEN, fade * 0.7f);
            }
            case WARD -> {
                for (int i = 0; i < 3; i++) {
                    float k = (t * 1.8f + i / 3f) % 1f;
                    b.ring(to.add(0, k * 2.1, 0), up, 0.75f, 0.03f, BLUE, fade * Mth.sin(Mth.PI * k));
                }
                b.sphere(to.add(0, 1, 0), 1.05f, 0.01f, BLUE, 0.5f * fade);
            }
            case HALF_LIFE -> {
                float close = Math.max(0, 1 - t * 2);
                b.line(from.add(0, -0.25, 0), to, 0.02f, GREEN, close);
                b.ring(to, up, 0.2f + 1.6f * close, 0.035f, GREEN, fade);
                b.ring(to, dir, 0.2f + 1.6f * close, 0.035f, GREEN, fade);
                if (t > 0.5f) {
                    b.ring(to.add(0, (t - 0.5) * 1.5, 0), up, 0.4f, 0.02f, WHITE, fade);
                    b.ring(to.add(0, -(t - 0.5) * 1.5, 0), up, 0.4f, 0.02f, GREEN, fade);
                }
            }
            case TRANSFUSE -> {
                // A bowed thread from the caster's eye into the body, beads running down it.
                Vec3 start = to.add(0, -0.3, 0), end = from;
                Vec3 mid = start.lerp(end, 0.5).add(0, 0.9, 0);
                Vec3 last = start;
                for (int i = 1; i <= 16; i++) {
                    float k = i / 16f;
                    Vec3 next = start.lerp(mid, k).lerp(mid.lerp(end, k), k);
                    b.line(last, next, 0.018f, GREEN, fade * 0.7f);
                    last = next;
                }
                for (int i = 0; i < 4; i++) {
                    float k = (age * 0.09f + i / 4f) % 1f;
                    b.orb(start.lerp(mid, k).lerp(mid.lerp(end, k), k), 0.16f, GREEN, fade);
                }
            }
            case VENT -> {
                float grow = 1 - fade * fade;
                b.sphere(to, fx.size * grow, 0.08f * fade + 0.01f, GREEN, fade);
                b.ring(to.add(0, -0.8, 0), up, fx.size * 1.1f * grow, 0.14f * fade, GREEN, fade);
                b.orb(to, 0.6f + fx.size * 0.3f * grow, GREEN, fade * 0.6f);
            }
            case STEP -> {
                for (double h : new double[]{0.35, 1.0, 1.6}) {
                    b.fading(to.add(0, h, 0), from.add(0, h, 0), 0.09f * fade, BLUE, fade * 0.7f);
                    b.fading(to.add(0, h, 0), from.add(0, h, 0), 0.02f, WHITE, fade);
                }
                b.ring(from.add(0, 1, 0), dir, 0.4f + t, 0.03f, BLUE, fade);
                b.ring(to.add(0, 1, 0), dir, 1.4f * fade, 0.03f, BLUE, fade);
            }
            case RISE -> {
                b.ring(to.add(0, 0.08, 0), up, fx.size * (0.4f + t), 0.06f, GREEN, fade);
                b.fading(to, to.add(0, 3.5 * Math.min(1, t * 3), 0), fx.size * 0.45f * fade, GREEN, fade * 0.35f);
                b.orb(to.add(0, 0.3, 0), fx.size * 0.8f, GREEN, fade * 0.6f);
            }
            case SIGHT -> b.sphere(from, 0.5f + 11f * t, 0.03f, GREEN, fade * fade * 0.8f);
            case SLAM -> b.ring(to.add(0, 0.12, 0), up, 0.4f + fx.size * 1.6f * t, 0.12f * fade, 0xB8A890, fade * 0.7f);
            case THUD -> {
            }
        }
    }

    /** Additive shapes, all out of the gun streaks' quads. */
    private static final class Brush {

        private final Matrix4f m;
        private final VertexConsumer vc;
        private final Vec3 right, up;

        Brush(Matrix4f m, VertexConsumer vc, Camera camera) {
            this.m = m;
            this.vc = vc;
            Vector3f l = camera.getLeftVector(), u = camera.getUpVector();
            this.right = new Vec3(-l.x, -l.y, -l.z);
            this.up = new Vec3(u.x, u.y, u.z);
        }

        private static float r(int rgb) {
            return (rgb >> 16 & 255) / 255f;
        }

        private static float g(int rgb) {
            return (rgb >> 8 & 255) / 255f;
        }

        private static float bl(int rgb) {
            return (rgb & 255) / 255f;
        }

        void line(Vec3 from, Vec3 to, float width, int rgb, float a) {
            if (a > 0.004f && width > 0.001f)
                GunFx.tube(m, vc, from, to, width, r(rgb), g(rgb), bl(rgb), Math.min(1, a));
        }

        /** Solid at {@code head}, gone at {@code tail}. */
        void fading(Vec3 head, Vec3 tail, float width, int rgb, float a) {
            Vec3 axis = head.subtract(tail);
            if (a > 0.004f && width > 0.001f && axis.lengthSqr() > 1e-8)
                GunFx.beam(m, vc, head, tail, axis.normalize(), width, r(rgb), g(rgb), bl(rgb), Math.min(1, a), 0f);
        }

        /** A round soft glow facing the camera: bright at the heart, clear at the rim. */
        void orb(Vec3 at, float radius, int rgb, float a) {
            if (a <= 0.004f || radius <= 0.001f)
                return;
            a = Math.min(1, a);
            for (int i = 0; i < 10; i++) {
                double p = i / 10.0 * Math.PI * 2, q = (i + 1) / 10.0 * Math.PI * 2;
                Vec3 first = at.add(right.scale(Math.cos(p) * radius)).add(up.scale(Math.sin(p) * radius));
                Vec3 second = at.add(right.scale(Math.cos(q) * radius)).add(up.scale(Math.sin(q) * radius));
                GunFx.quadV(m, vc, at, r(rgb), g(rgb), bl(rgb), a);
                GunFx.quadV(m, vc, first, r(rgb), g(rgb), bl(rgb), 0);
                GunFx.quadV(m, vc, second, r(rgb), g(rgb), bl(rgb), 0);
                GunFx.quadV(m, vc, at, r(rgb), g(rgb), bl(rgb), a);
            }
        }

        void ring(Vec3 at, Vec3 normal, float radius, float width, int rgb, float a) {
            Vec3 u = Math.abs(normal.y) > 0.95 ? new Vec3(1, 0, 0) : normal.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 v = normal.cross(u).normalize();
            int n = Mth.clamp((int) (radius * 10), 14, 48);
            Vec3 last = at.add(u.scale(radius));
            for (int i = 1; i <= n; i++) {
                double p = i / (double) n * Math.PI * 2;
                Vec3 next = at.add(u.scale(Math.cos(p) * radius)).add(v.scale(Math.sin(p) * radius));
                line(last, next, width, rgb, a);
                last = next;
            }
        }

        void sphere(Vec3 at, float radius, float width, int rgb, float a) {
            ring(at, new Vec3(0, 1, 0), radius, width, rgb, a);
            ring(at, new Vec3(1, 0, 0), radius, width, rgb, a);
            ring(at, new Vec3(0, 0, 1), radius, width, rgb, a);
        }

        /** A flat glow on the ground. */
        void disc(Vec3 at, float radius, int rgb, float a) {
            for (int i = 0; i < 20; i++) {
                double p = i / 20.0 * Math.PI * 2, q = (i + 1) / 20.0 * Math.PI * 2;
                GunFx.quadV(m, vc, at, r(rgb), g(rgb), bl(rgb), a);
                GunFx.quadV(m, vc, at.add(Math.cos(q) * radius, 0, Math.sin(q) * radius), r(rgb), g(rgb), bl(rgb), 0);
                GunFx.quadV(m, vc, at.add(Math.cos(p) * radius, 0, Math.sin(p) * radius), r(rgb), g(rgb), bl(rgb), 0);
                GunFx.quadV(m, vc, at, r(rgb), g(rgb), bl(rgb), a);
            }
        }

        void helix(Vec3 from, Vec3 to, Vec3 dir, float radius, float phase, int rgb, float a) {
            Vec3 u = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : dir.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 v = dir.cross(u).normalize();
            double length = to.distanceTo(from);
            int n = Mth.clamp((int) (length * 4), 4, 140);
            Vec3 last = null;
            for (int i = 0; i <= n; i++) {
                double d = length * i / n, p = d * 2.6 - phase;
                Vec3 next = from.add(dir.scale(d)).add(u.scale(Math.cos(p) * radius)).add(v.scale(Math.sin(p) * radius));
                if (last != null)
                    line(last, next, 0.014f, rgb, a);
                last = next;
            }
        }

        void star(Vec3 at, float radius, int rgb, float a, RandomSource random) {
            orb(at, radius * 0.6f, rgb, a);
            for (int i = 0; i < 7; i++)
                fading(at, at.add(gauss(random, 1).normalize().scale(radius)), 0.025f, rgb, a);
        }
    }
}
